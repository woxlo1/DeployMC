package io.github.woxlo1.deploymc.core.restart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.deploy.DeploymentBeginRequest;
import io.github.woxlo1.deploymc.core.deploy.DeploymentCoordinator;
import io.github.woxlo1.deploymc.core.deploy.DeploymentOperation;
import io.github.woxlo1.deploymc.core.deploy.DeploymentSource;
import io.github.woxlo1.deploymc.core.deploy.DeploymentState;
import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RestartDeploymentTest {

  private static final Instant NOW = Instant.parse("2026-12-03T00:00:00Z");
  private static final String FINGERPRINT =
      "1111111111111111111111111111111111111111111111111111111111111111";

  @TempDir Path tempDir;

  @Test
  void shutdownAcceptedMovesRestartPendingToRestartingAndStartupRecoveryMovesToVerifying()
      throws Exception {
    try (DeploymentCoordinator coordinator = open("restart")) {
      String id = deploymentInRestartPending(coordinator, "key-restart");
      RestartDeployment deployment = new RestartDeployment(coordinator, id);

      assertEquals(DeploymentState.RESTART_PENDING, deployment.read().state());
      assertEquals(DeploymentState.RESTARTING, deployment.shutdownAccepted().state());
      assertEquals("deploy.shutdown-accepted", lastReason(coordinator.read(id)));

      List<io.github.woxlo1.deploymc.core.deploy.DeploymentRecord> recovered =
          RestartRecovery.recoverRestarting(coordinator);
      assertEquals(1, recovered.size());
      assertEquals(DeploymentState.VERIFYING, recovered.get(0).state());
      assertEquals(DeploymentState.VERIFYING, coordinator.read(id).state());
      assertEquals("deploy.startup-recovery", lastReason(coordinator.read(id)));
      assertFalse(coordinator.read(id).state() == DeploymentState.SUCCEEDED);
    }
  }

  @Test
  void restartRejectedMovesRestartPendingToFailedWithoutRestarting() throws Exception {
    try (DeploymentCoordinator coordinator = open("reject")) {
      String id = deploymentInRestartPending(coordinator, "key-reject");
      RestartDeployment deployment = new RestartDeployment(coordinator, id);

      assertEquals(DeploymentState.FAILED, deployment.restartRejected().state());
      assertEquals("deploy.restart-rejected", lastReason(coordinator.read(id)));
      assertFalse(coordinator.read(id).state() == DeploymentState.RESTARTING);
      assertTrue(RestartRecovery.recoverRestarting(coordinator).isEmpty());
    }
  }

  @Test
  void orchestratorAppliesShutdownAcceptedAndRestartRejectedToPersistedRecord() throws Exception {
    try (DeploymentCoordinator coordinator = open("orchestrator")) {
      String acceptedId = deploymentInRestartPending(coordinator, "key-orchestrator-accepted");
      RestartOrchestrator accepted =
          new RestartOrchestrator(
              new NoopController(),
              () -> true,
              RestartNotifier.NOOP,
              RestartEventSink.NOOP,
              new RestartDeployment(coordinator, acceptedId));
      assertEquals(
          RestartResult.Status.SHUTDOWN_ACCEPTED, accepted.restart(shutdownOnly()).status());
      assertEquals(DeploymentState.RESTARTING, coordinator.read(acceptedId).state());
      assertEquals(
          DeploymentState.VERIFYING, RestartRecovery.recoverRestarting(coordinator).get(0).state());
    }

    try (DeploymentCoordinator coordinator = open("orchestrator-reject")) {
      String rejectedId = deploymentInRestartPending(coordinator, "key-orchestrator-rejected");
      RestartOrchestrator rejected =
          new RestartOrchestrator(
              new NoopController(),
              () -> false,
              RestartNotifier.NOOP,
              RestartEventSink.NOOP,
              new RestartDeployment(coordinator, rejectedId));
      assertEquals(RestartResult.Status.SAVE_ALL_FAILED, rejected.restart(shutdownOnly()).status());
      assertEquals(DeploymentState.FAILED, coordinator.read(rejectedId).state());
      assertEquals("deploy.restart-rejected", lastReason(coordinator.read(rejectedId)));
      assertFalse(coordinator.read(rejectedId).state() == DeploymentState.RESTARTING);
    }
  }

  @Test
  void modeNoneDoesNotTransitionRestartPending() throws Exception {
    try (DeploymentCoordinator coordinator = open("none")) {
      String id = deploymentInRestartPending(coordinator, "key-none");
      RestartDeployment deployment = new RestartDeployment(coordinator, id);
      RestartOrchestrator orchestrator =
          new RestartOrchestrator(
              new NoopController(),
              () -> true,
              RestartNotifier.NOOP,
              RestartEventSink.NOOP,
              deployment);

      RestartResult result =
          orchestrator.restart(
              new RestartRequest(
                  RestartMode.NONE,
                  0,
                  1,
                  300,
                  Collections.<PreRestartCheck>emptySet(),
                  true,
                  0L,
                  "test"));

      assertEquals(RestartResult.Status.REFUSED, result.status());
      assertEquals(DeploymentState.RESTART_PENDING, coordinator.read(id).state());
      assertEquals(DeploymentState.RESTARTING, deployment.shutdownAccepted().state());
    }
  }

  private static RestartRequest shutdownOnly() {
    return new RestartRequest(
        RestartMode.SHUTDOWN_ONLY,
        0,
        1,
        300,
        Collections.<PreRestartCheck>emptySet(),
        true,
        0L,
        "test");
  }

  private DeploymentCoordinator open(String name) throws Exception {
    return DeploymentCoordinator.open(tempDir.resolve(name), Clock.fixed(NOW, ZoneOffset.UTC), 2);
  }

  private String deploymentInRestartPending(DeploymentCoordinator coordinator, String key)
      throws Exception {
    SandboxResolver resolver = new SandboxResolver(tempDir);
    DeploymentOperation operation =
        DeploymentOperation.of(
            resolver.resolve("example.jar", SandboxAccessMode.WRITE),
            resolver.rootIdentity(),
            "plugin-jar",
            "artifact-1",
            FINGERPRINT,
            true);
    DeploymentBeginRequest request =
        DeploymentBeginRequest.builder()
            .idempotencyKey(key)
            .idempotencyFingerprint(FINGERPRINT)
            .requester("alice")
            .source(DeploymentSource.API)
            .manifest(Arrays.asList(operation))
            .build();
    String id = coordinator.begin(request).record().id();
    coordinator.transition(id, "start-upload", "alice", 0L, null);
    coordinator.transition(id, "artifacts-committed", "system", 0L, null);
    coordinator.withValidationReport(id, "validation-report");
    coordinator.transition(id, "validation-passed", "system", 0L, null);
    coordinator.transition(id, "approval-not-required", "system", 0L, null);
    coordinator.withSnapshots(id, Collections.singletonMap("example.jar", "absent"));
    coordinator.transition(id, "snapshots-committed", "system", 0L, null);
    coordinator.transition(id, "manifest-applied-restart-needed", "system", 0L, null);
    return id;
  }

  private static String lastReason(io.github.woxlo1.deploymc.core.deploy.DeploymentRecord record) {
    List<Map<String, Object>> history = record.history();
    return (String) history.get(history.size() - 1).get("reasonCode");
  }

  private static final class NoopController implements RestartController {
    @Override
    public boolean restartSupported(RestartMode mode) {
      return false;
    }

    @Override
    public boolean shutdown(String reason) {
      return true;
    }

    @Override
    public boolean invokeSpigotRestartScript(String reason) {
      return false;
    }
  }
}
