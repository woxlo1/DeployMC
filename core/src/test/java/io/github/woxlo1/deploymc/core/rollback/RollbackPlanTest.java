package io.github.woxlo1.deploymc.core.rollback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.deploy.DeploymentState;
import io.github.woxlo1.deploymc.core.restart.RestartMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxPath;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import io.github.woxlo1.deploymc.core.snapshot.SnapshotKind;
import io.github.woxlo1.deploymc.core.verification.VerificationCheck;
import io.github.woxlo1.deploymc.core.verification.VerificationLimits;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class RollbackPlanTest {

  @TempDir Path tempDir;

  @Test
  void rollbackPolicyIsClosedAndBounded() {
    RollbackPolicy policy = RollbackPolicy.defaultPolicy(180L);
    assertEquals(2, policy.maxRollbackAttempts());
    assertEquals(2, policy.maxRestartAttempts());
    assertTrue(policy.restartWhenOriginalRestarted());
    assertTrue(policy.snapshotFailureIsSafeState());
    assertEquals(180L, policy.verificationTimeoutSeconds());

    assertEquals(0, RollbackPolicy.of(0, 0, false, 1L, true).maxRollbackAttempts());
    assertEquals(
        10,
        RollbackPolicy.of(10, 10, true, VerificationLimits.MAX_TIMEOUT_SECONDS, true)
            .maxRestartAttempts());
    assertThrows(IllegalArgumentException.class, () -> RollbackPolicy.of(-1, 2, true, 180L, true));
    assertThrows(IllegalArgumentException.class, () -> RollbackPolicy.of(11, 2, true, 180L, true));
    assertThrows(IllegalArgumentException.class, () -> RollbackPolicy.of(2, -1, true, 180L, true));
    assertThrows(IllegalArgumentException.class, () -> RollbackPolicy.of(2, 11, true, 180L, true));
    assertThrows(IllegalArgumentException.class, () -> RollbackPolicy.of(2, 2, true, 0L, true));
    assertThrows(
        IllegalArgumentException.class,
        () -> RollbackPolicy.of(2, 2, true, VerificationLimits.MAX_TIMEOUT_SECONDS + 1L, true));
    assertThrows(IllegalArgumentException.class, () -> RollbackPolicy.of(2, 2, true, 180L, false));
  }

  @Test
  void rollbackOperationRequiresSandboxPathSnapshotAndClosedKind() throws Exception {
    SandboxResolver resolver = new SandboxResolver(tempDir);
    SandboxPath target = resolver.resolve("plugins/example.jar", SandboxAccessMode.WRITE);

    RollbackOperation operation =
        RollbackOperation.of(target, 3, "snapshot-1", SnapshotKind.JAR, 0);
    assertEquals("plugins/example.jar", operation.targetPath());
    assertEquals(3, operation.operationIndex());
    assertEquals("snapshot-1", operation.preDeploymentSnapshotId());
    assertEquals(SnapshotKind.JAR, operation.kind());
    assertEquals(0, operation.order());

    assertThrows(
        NullPointerException.class,
        () -> RollbackOperation.of(null, 0, "snapshot-1", SnapshotKind.FILE, 0));
    assertThrows(
        IllegalArgumentException.class,
        () -> RollbackOperation.of(target, -1, "snapshot-1", SnapshotKind.FILE, 0));
    assertThrows(
        IllegalArgumentException.class,
        () -> RollbackOperation.of(target, 0, null, SnapshotKind.FILE, 0));
    assertThrows(
        IllegalArgumentException.class,
        () -> RollbackOperation.of(target, 0, "", SnapshotKind.FILE, 0));
    assertThrows(
        NullPointerException.class, () -> RollbackOperation.of(target, 0, "snapshot-1", null, 0));
    assertThrows(
        IllegalArgumentException.class,
        () -> RollbackOperation.of(target, 0, "snapshot-1", SnapshotKind.FILE, -1));
  }

  @Test
  void rollbackPlanIsImmutableSortedAndExact() throws Exception {
    SandboxResolver resolver = new SandboxResolver(tempDir);
    SandboxPath first = resolver.resolve("plugins/first.jar", SandboxAccessMode.WRITE);
    SandboxPath second = resolver.resolve("plugins/second.jar", SandboxAccessMode.WRITE);
    RollbackOperation secondOperation =
        RollbackOperation.of(second, 1, "snapshot-2", SnapshotKind.FILE, 1);
    RollbackOperation firstOperation =
        RollbackOperation.of(first, 0, "snapshot-1", SnapshotKind.DELETED, 0);
    List<RollbackOperation> operations = Arrays.asList(secondOperation, firstOperation);
    List<String> preDeploymentSnapshotIds = Arrays.asList("snapshot-2", "snapshot-1");
    List<VerificationCheck> verification =
        Collections.singletonList(VerificationCheck.serverReady("ready"));
    RollbackPlan plan =
        new RollbackPlan(
            "deploy-1",
            DeploymentState.FAILED,
            RestartMode.SHUTDOWN_ONLY,
            true,
            operations,
            preDeploymentSnapshotIds,
            Collections.emptyList(),
            verification,
            2,
            2,
            0,
            0,
            RollbackProgress.empty());

    assertEquals(DeploymentState.FAILED, plan.originalState());
    assertEquals(RestartMode.SHUTDOWN_ONLY, plan.originalRestartMode());
    assertTrue(plan.restartRequired());
    assertEquals(firstOperation, plan.operations().get(0));
    assertEquals(secondOperation, plan.operations().get(1));
    assertEquals(Arrays.asList("snapshot-2", "snapshot-1"), plan.preDeploymentSnapshotIds());
    assertEquals(verification, plan.verification());
    assertEquals(
        RollbackProgress.empty().completedOperationIndices(),
        plan.progress().completedOperationIndices());
    assertThrows(UnsupportedOperationException.class, () -> plan.operations().clear());
    assertThrows(
        UnsupportedOperationException.class, () -> plan.preDeploymentSnapshotIds().clear());
    assertThrows(UnsupportedOperationException.class, () -> plan.verification().clear());

    assertThrows(
        IllegalArgumentException.class,
        () ->
            new RollbackPlan(
                "deploy-1",
                DeploymentState.FAILED,
                RestartMode.NONE,
                true,
                operations,
                preDeploymentSnapshotIds,
                Collections.emptyList(),
                verification,
                2,
                2,
                0,
                0,
                RollbackProgress.empty()));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new RollbackPlan(
                    "deploy-1",
                    DeploymentState.FAILED,
                    RestartMode.NONE,
                    false,
                    Arrays.asList(firstOperation, secondOperation),
                    preDeploymentSnapshotIds,
                    Collections.emptyList(),
                    verification,
                    2,
                    2,
                    0,
                    0,
                    RollbackProgress.empty())
                .withFailedStateSnapshotIds(Arrays.asList("failed-1", "failed-1")));
  }

  @Test
  void rollbackProgressIsImmutableAndFailClosed() {
    RollbackProgress progress = RollbackProgress.empty().withCompleted(1, "snapshot-1");
    assertTrue(progress.completed(1));
    assertFalse(progress.completed(0));
    assertEquals(
        Collections.singletonList(Integer.valueOf(1)), progress.completedOperationIndices());
    assertEquals(Collections.singletonList("snapshot-1"), progress.restoredSnapshotIds());
    assertThrows(
        UnsupportedOperationException.class,
        () -> progress.restoredSnapshotIds().add("snapshot-2"));
    assertThrows(IllegalArgumentException.class, () -> progress.withCompleted(1, "snapshot-2"));
    assertThrows(IllegalArgumentException.class, () -> progress.withCompleted(-1, "snapshot-2"));
    assertThrows(IllegalArgumentException.class, () -> progress.withCompleted(2, null));
  }
}
