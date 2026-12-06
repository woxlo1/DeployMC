package io.github.woxlo1.deploymc.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.deploy.DeploymentBeginRequest;
import io.github.woxlo1.deploymc.core.deploy.DeploymentCoordinator;
import io.github.woxlo1.deploymc.core.deploy.DeploymentOperation;
import io.github.woxlo1.deploymc.core.deploy.DeploymentRecord;
import io.github.woxlo1.deploymc.core.deploy.DeploymentSource;
import io.github.woxlo1.deploymc.core.restart.RestartMode;
import io.github.woxlo1.deploymc.core.rollback.RollbackPlan;
import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Server-free tests for {@link RollbackPlanFactory}. NOT_IMPLEMENTED, never success, when invalid.
 */
class RollbackPlanFactoryTest {

  private static final String SHA =
      "0000000000000000000000000000000000000000000000000000000000000000";

  @TempDir Path root;

  private DeploymentCoordinator coordinator;
  private SandboxResolver resolver;

  @BeforeEach
  void setUp() throws Exception {
    resolver = new SandboxResolver(root);
    coordinator = DeploymentCoordinator.open(root.resolve("deployments"));
  }

  @AfterEach
  void tearDown() {
    if (coordinator != null) {
      coordinator.close();
    }
  }

  @Test
  void buildsValidPlanFromPersistedSnapshots() throws Exception {
    DeploymentRecord failed = failedWithSnapshot("plugins/example.jar", "snap-1");
    RollbackPlanFactory factory =
        new RollbackPlanFactory(resolver, RestartMode.NONE, false, 2, 2, Collections.emptyList());
    RollbackPlan plan = factory.plan(failed);
    assertNotNull(plan);
    assertEquals(0, plan.attempt());
    assertEquals(0, plan.restartAttempt());
    assertEquals(RestartMode.NONE, plan.originalRestartMode());
    assertEquals(2, plan.maxRollbackAttempts());
    assertEquals(2, plan.maxRestartAttempts());
    assertEquals(1, plan.operations().size());
    assertEquals("snap-1", plan.preDeploymentSnapshotIds().get(0));
    assertTrue(plan.progress().completedOperationIndices().isEmpty());
    assertTrue(plan.verification().isEmpty());
  }

  @Test
  void returnsNullWhenSnapshotMissing() throws Exception {
    DeploymentRecord failed = failedWithSnapshot("plugins/example.jar", null);
    RollbackPlanFactory factory =
        new RollbackPlanFactory(resolver, RestartMode.NONE, false, 2, 2, Collections.emptyList());
    assertNull(factory.plan(failed));
  }

  @Test
  void rejectsOutOfBoundsAttempts() {
    org.junit.jupiter.api.Assertions.assertThrows(
        IllegalArgumentException.class,
        () ->
            new RollbackPlanFactory(
                resolver, RestartMode.NONE, false, 99, 2, Collections.emptyList()));
  }

  private DeploymentRecord failedWithSnapshot(String path, String snapshotId) throws Exception {
    DeploymentOperation operation =
        DeploymentOperation.of(
            resolver.resolve(path, SandboxAccessMode.WRITE),
            resolver.rootIdentity(),
            "jar",
            "example",
            SHA,
            true);
    DeploymentRecord created =
        coordinator
            .begin(
                DeploymentBeginRequest.builder()
                    .idempotencyKey("key-1")
                    .idempotencyFingerprint(SHA)
                    .requester("owner")
                    .source(DeploymentSource.UI)
                    .manifest(Collections.singletonList(operation))
                    .build())
            .record();
    Map<String, Object> snapshots = new LinkedHashMap<String, Object>();
    if (snapshotId != null) {
      snapshots.put(path, snapshotId);
    }
    Map<String, Object> values = new LinkedHashMap<String, Object>(created.values());
    values.put("state", "FAILED");
    values.put("targetWritesOccurred", Boolean.TRUE);
    values.put("snapshots", snapshots);
    return DeploymentRecord.fromValidatedRecord(values);
  }
}
