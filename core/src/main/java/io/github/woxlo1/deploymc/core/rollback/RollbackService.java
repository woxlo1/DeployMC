package io.github.woxlo1.deploymc.core.rollback;

import io.github.woxlo1.deploymc.core.deploy.DeploymentCoordinator;
import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentState;
import io.github.woxlo1.deploymc.core.files.FileRevision;
import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxPath;
import io.github.woxlo1.deploymc.core.sandbox.SandboxRejectionException;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import io.github.woxlo1.deploymc.core.snapshot.RestoreResult;
import io.github.woxlo1.deploymc.core.snapshot.SnapshotRecord;
import io.github.woxlo1.deploymc.core.snapshot.SnapshotStore;
import io.github.woxlo1.deploymc.core.snapshot.SnapshotStoreException;
import io.github.woxlo1.deploymc.core.snapshot.VerifyReport;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** WP-5.7 restoration boundary. Stops at `RESTORED`; no rollback verification or restart claim. */
public final class RollbackService {

  public static final String SYSTEM_ACTOR = "system";
  public static final String RESTORED_MESSAGE_KEY = "rollback.restored";
  public static final String RESTORED_CODE = "RESTORED";

  private final DeploymentCoordinator coordinator;
  private final SnapshotStore snapshots;
  private final SandboxResolver resolver;

  public RollbackService(
      DeploymentCoordinator coordinator, SnapshotStore snapshots, SandboxResolver resolver) {
    this.coordinator = Objects.requireNonNull(coordinator, "coordinator");
    this.snapshots = Objects.requireNonNull(snapshots, "snapshots");
    this.resolver = Objects.requireNonNull(resolver, "resolver");
  }

  /**
   * Restores exact pre-deployment snapshots in reverse `operationIndex` order. Requires persisted
   * `ROLLING_BACK`, active deployment, known current revision, known snapshot, atomic restore, and
   * clean `SnapshotStore.verify`. Returns `RESTORED`, never `ROLLED_BACK`.
   */
  public RollbackResult restore(RollbackPlan plan)
      throws DeploymentException, SnapshotStoreException, SandboxRejectionException, IOException {
    Objects.requireNonNull(plan, "plan");
    requireRollingBack(plan.deploymentId());
    snapshots.registerDeployment(plan.deploymentId());

    List<RollbackOperation> ordered = reverseOperationOrder(plan.operations());
    for (RollbackOperation operation : ordered) {
      if (plan.progress().completed(operation.operationIndex())) {
        continue;
      }
      restoreOne(plan.deploymentId(), operation);
    }

    VerifyReport verification = snapshots.verify();
    if (verification.hasIssues()) {
      throw new IOException("snapshot verification failed");
    }
    verifyRestoredState(plan);

    return RollbackResult.of(
        plan.deploymentId(),
        RollbackStatus.RESTORED,
        RESTORED_MESSAGE_KEY,
        RESTORED_CODE,
        plan.attempt(),
        plan.restartAttempt(),
        plan.preDeploymentSnapshotIds(),
        plan.failedStateSnapshotIds(),
        Collections.emptyList());
  }

  /**
   * Full WP-5.7 rollback. `ROLLED_BACK` only after restoration + optional restart + every check
   * PASSED.
   */
  public RollbackResult rollback(
      RollbackPlan plan,
      RollbackRestart restart,
      io.github.woxlo1.deploymc.core.verification.VerificationEngine verificationEngine,
      long verificationTimeoutSeconds)
      throws Exception {
    RollbackResult restored = restore(plan);
    if (restored.status() != RollbackStatus.RESTORED) {
      throw new IOException("restored verification failed");
    }

    int restartAttempt = plan.restartAttempt();
    if (plan.restartRequired()) {
      if (plan.originalRestartMode() == io.github.woxlo1.deploymc.core.restart.RestartMode.NONE) {
        throw new IOException("unknown restart");
      }
      if (restartAttempt >= plan.maxRestartAttempts()) {
        throw new IOException("restart attempt limit");
      }
      restartAttempt++;
      RollbackRestartResult restarted =
          restart.restart(
              new RollbackRequest(
                  plan.deploymentId(), plan.originalRestartMode(), true, restartAttempt));
      if (restarted == null || restarted.status() == RollbackRestartResult.Status.NOT_IMPLEMENTED) {
        throw new IOException("rollback restart not implemented");
      }
      if (restarted.status() == RollbackRestartResult.Status.UNKNOWN
          || restarted.status() == RollbackRestartResult.Status.FAILED) {
        throw new IOException("rollback restart failed");
      }
    }

    io.github.woxlo1.deploymc.core.verification.VerificationSummary verification =
        verificationEngine.verify(
            io.github.woxlo1.deploymc.core.verification.VerificationRequest.of(
                plan.verification(), verificationTimeoutSeconds));
    if (!verification.checksPassed()) {
      throw new IOException("rollback verification failed");
    }

    return RollbackResult.of(
        plan.deploymentId(),
        RollbackStatus.ROLLED_BACK,
        "rollback.restored-verified",
        "RESTORED_VERIFIED",
        plan.attempt(),
        restartAttempt,
        plan.preDeploymentSnapshotIds(),
        plan.failedStateSnapshotIds(),
        verification.results());
  }

  private void restoreOne(String deploymentId, RollbackOperation operation)
      throws SnapshotStoreException, SandboxRejectionException, IOException {
    SandboxPath target = resolver.resolve(operation.targetPath(), SandboxAccessMode.WRITE);
    requireKnownSnapshot(deploymentId, operation, target);
    String expectedRevision = currentRevision(target);
    RestoreResult result =
        snapshots.restoreForDeployment(
            deploymentId,
            operation.preDeploymentSnapshotId(),
            target.relativePath(),
            expectedRevision,
            SYSTEM_ACTOR);
    if (result == null
        || !operation.preDeploymentSnapshotId().equals(result.restoredSnapshotId())
        || result.preRestoreSnapshotId() == null
        || result.preRestoreSnapshotId().isEmpty()) {
      throw new IOException("restore result unknown");
    }
  }

  private void verifyRestoredState(RollbackPlan plan)
      throws SnapshotStoreException, SandboxRejectionException, IOException {
    for (RollbackOperation operation : plan.operations()) {
      SandboxPath target = resolver.resolve(operation.targetPath(), SandboxAccessMode.READ);
      SnapshotRecord expected = snapshots.read(operation.preDeploymentSnapshotId());
      if (expected == null || !target.relativePath().equals(expected.path())) {
        throw new IOException("restored snapshot unknown");
      }
      switch (operation.kind()) {
        case FILE:
        case JAR:
          requireContentTarget(target, expected);
          break;
        case DELETED:
          if (Files.exists(target.absolutePath(), LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("deleted target still exists");
          }
          break;
        case DIRECTORY:
          if (!Files.isDirectory(target.absolutePath(), LinkOption.NOFOLLOW_LINKS)
              || Files.isSymbolicLink(target.absolutePath())) {
            throw new IOException("directory target not restored");
          }
          break;
        default:
          throw new IOException("unknown snapshot kind");
      }
    }
  }

  private void requireContentTarget(SandboxPath target, SnapshotRecord expected)
      throws SnapshotStoreException, IOException {
    Path absolute = target.absolutePath();
    if (!Files.isRegularFile(absolute, LinkOption.NOFOLLOW_LINKS)
        || Files.isSymbolicLink(absolute)
        || !expected.hash().equals(FileRevision.of(absolute))
        || Files.size(absolute) != expected.size()) {
      throw new IOException("content target not restored");
    }
    byte[] expectedBytes = snapshots.readContent(expected.id());
    byte[] actualBytes = Files.readAllBytes(absolute);
    if (!java.util.Arrays.equals(expectedBytes, actualBytes)) {
      throw new IOException("content target not restored");
    }
  }

  private void requireKnownSnapshot(
      String deploymentId, RollbackOperation operation, SandboxPath target)
      throws SnapshotStoreException, IOException {
    SnapshotRecord record = snapshots.read(operation.preDeploymentSnapshotId());
    if (record == null
        || !operation.targetPath().equals(record.path())
        || !target.relativePath().equals(record.path())
        || operation.kind() != record.kind()
        || record.kind() == null
        || !deploymentId.equals(record.deploymentId())) {
      throw new IOExceptionUnknownSnapshot();
    }
  }

  private static String currentRevision(SandboxPath target) throws IOException {
    Path absolute = target.absolutePath();
    if (!Files.exists(absolute, LinkOption.NOFOLLOW_LINKS)) {
      return SnapshotStore.ABSENT_REVISION;
    }
    if (Files.isSymbolicLink(absolute)) {
      throw new IOException("symbolic link target");
    }
    if (Files.isDirectory(absolute, LinkOption.NOFOLLOW_LINKS)) {
      return SnapshotStore.ABSENT_REVISION;
    }
    if (!Files.isRegularFile(absolute, LinkOption.NOFOLLOW_LINKS)) {
      throw new IOException("unsupported target type");
    }
    return FileRevision.of(absolute);
  }

  private void requireRollingBack(String deploymentId) throws DeploymentException {
    if (coordinator.read(deploymentId).state() != DeploymentState.ROLLING_BACK) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE, deploymentId);
    }
  }

  private static List<RollbackOperation> reverseOperationOrder(List<RollbackOperation> operations) {
    List<RollbackOperation> result = new ArrayList<RollbackOperation>(operations);
    result.sort((left, right) -> Integer.compare(right.operationIndex(), left.operationIndex()));
    return Collections.unmodifiableList(result);
  }

  private static final class IOExceptionUnknownSnapshot extends IOException {
    private static final long serialVersionUID = 1L;

    IOExceptionUnknownSnapshot() {
      super("unknown snapshot");
    }
  }
}
