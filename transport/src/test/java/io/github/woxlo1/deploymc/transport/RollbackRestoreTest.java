package io.github.woxlo1.deploymc.transport;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.github.woxlo1.deploymc.core.deploy.DeploymentBeginRequest;
import io.github.woxlo1.deploymc.core.deploy.DeploymentCoordinator;
import io.github.woxlo1.deploymc.core.deploy.DeploymentOperation;
import io.github.woxlo1.deploymc.core.deploy.DeploymentRecord;
import io.github.woxlo1.deploymc.core.deploy.DeploymentSource;
import io.github.woxlo1.deploymc.core.deploy.DeploymentState;
import io.github.woxlo1.deploymc.core.files.SnapshotEntry;
import io.github.woxlo1.deploymc.core.files.SnapshotRequest;
import io.github.woxlo1.deploymc.core.restart.RestartMode;
import io.github.woxlo1.deploymc.core.rollback.RollbackPlan;
import io.github.woxlo1.deploymc.core.rollback.RollbackResult;
import io.github.woxlo1.deploymc.core.rollback.RollbackService;
import io.github.woxlo1.deploymc.core.rollback.RollbackStatus;
import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import io.github.woxlo1.deploymc.core.snapshot.CaptureResult;
import io.github.woxlo1.deploymc.core.snapshot.SnapshotStore;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Server-free proof that {@link RollbackService} restores exact pre-deployment bytes through a real
 * {@link SnapshotStore} on disk. The store uses a temporary data directory, so this is not evidence
 * from a running server's data folder.
 */
class RollbackRestoreTest {

  private static final String SHA =
      "0000000000000000000000000000000000000000000000000000000000000000";
  private static final String PATH = "plugins/example.jar";

  @TempDir Path root;

  @Test
  void restoresExactPreDeploymentBytesThroughTheRealSnapshotStore() throws Exception {
    Path sandbox = root.resolve("sandbox");
    Path data = root.resolve("data");
    Files.createDirectories(sandbox);
    SandboxResolver resolver = new SandboxResolver(sandbox);
    Path target = sandbox.resolve(PATH);
    Files.createDirectories(target.getParent());
    byte[] original = "original-jar-bytes".getBytes(StandardCharsets.UTF_8);
    Files.write(target, original);

    DeploymentCoordinator coordinator = DeploymentCoordinator.open(data.resolve("deployments"));
    SnapshotStore snapshots = SnapshotStore.open(data.resolve("snapshots"), resolver);
    try {
      DeploymentOperation operation =
          DeploymentOperation.of(
              resolver.resolve(PATH, SandboxAccessMode.WRITE),
              resolver.rootIdentity(),
              "jar",
              "example",
              SHA,
              true);
      DeploymentRecord created =
          coordinator
              .begin(
                  DeploymentBeginRequest.builder()
                      .idempotencyKey("key-restore")
                      .idempotencyFingerprint(SHA)
                      .requester("owner")
                      .source(DeploymentSource.UI)
                      .manifest(Collections.singletonList(operation))
                      .build())
              .record();
      String id = created.id();
      snapshots.registerDeployment(id);
      CaptureResult capture =
          snapshots.captureDetailed(
              new SnapshotRequest(
                  resolver.root().toString(),
                  "deploy",
                  Collections.singletonList(SnapshotEntry.file(PATH, original, null)),
                  "system",
                  id,
                  null));
      String snapshotId = capture.snapshotIds().get(0);

      coordinator.transition(id, "start-upload", "owner", 0L, null);
      coordinator.transition(id, "artifacts-committed", "system", 0L, null);
      coordinator.withValidationReport(id, "validation-report-1");
      coordinator.transition(id, "validation-passed", "system", 0L, null);
      coordinator.transition(id, "approval-not-required", "system", 0L, null);
      Map<String, Object> recordedSnapshots = new LinkedHashMap<String, Object>();
      recordedSnapshots.put(PATH, snapshotId);
      coordinator.withSnapshots(id, recordedSnapshots);
      coordinator.transition(id, "snapshots-committed", "system", 0L, null);
      coordinator.markTargetWrite(id);
      coordinator.transition(id, "operation-error", "system", 0L, null);
      coordinator.transition(id, "target-modified", "system", 0L, null);
      assertEquals(DeploymentState.ROLLING_BACK, coordinator.read(id).state());

      // Simulate the failed deployment having replaced the target file.
      Files.write(target, "deployed-modified-bytes".getBytes(StandardCharsets.UTF_8));

      RollbackPlan plan =
          new RollbackPlanFactory(resolver, RestartMode.NONE, false, 2, 2, Collections.emptyList())
              .plan(coordinator.read(id));
      assertNotNull(plan);

      RollbackResult result = new RollbackService(coordinator, snapshots, resolver).restore(plan);

      assertEquals(RollbackStatus.RESTORED, result.status());
      assertArrayEquals(original, Files.readAllBytes(target));
    } finally {
      snapshots.close();
      coordinator.close();
    }
  }
}
