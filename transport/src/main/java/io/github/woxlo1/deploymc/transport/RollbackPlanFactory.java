package io.github.woxlo1.deploymc.transport;

import io.github.woxlo1.deploymc.core.deploy.DeploymentOperation;
import io.github.woxlo1.deploymc.core.deploy.DeploymentRecord;
import io.github.woxlo1.deploymc.core.restart.RestartMode;
import io.github.woxlo1.deploymc.core.rollback.RollbackOperation;
import io.github.woxlo1.deploymc.core.rollback.RollbackPlan;
import io.github.woxlo1.deploymc.core.rollback.RollbackPolicy;
import io.github.woxlo1.deploymc.core.rollback.RollbackProgress;
import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxRejectionException;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import io.github.woxlo1.deploymc.core.snapshot.SnapshotKind;
import io.github.woxlo1.deploymc.core.verification.VerificationCheck;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Minimal {@link RollbackPlanSource}. Builds a valid {@link RollbackPlan} from persisted
 * pre-deployment snapshots on a {@code FAILED}/{@code ROLLING_BACK} record. Returns null when any
 * operation has no recorded snapshot id; callers fail closed with NOT_IMPLEMENTED. No raw host
 * path, command, secret, or target write crosses this boundary. No Noop.
 */
public final class RollbackPlanFactory implements RollbackPlanSource {

  private final SandboxResolver resolver;
  private final RestartMode restartMode;
  private final boolean restartRequired;
  private final int maxRollbackAttempts;
  private final int maxRestartAttempts;
  private final List<VerificationCheck> verification;

  public RollbackPlanFactory(
      SandboxResolver resolver,
      RestartMode restartMode,
      boolean restartRequired,
      int maxRollbackAttempts,
      int maxRestartAttempts,
      List<VerificationCheck> verification) {
    this.resolver = Objects.requireNonNull(resolver, "resolver");
    this.restartMode = restartMode == null ? RestartMode.NONE : restartMode;
    if (this.restartMode == RestartMode.NONE && restartRequired) {
      throw new IllegalArgumentException("restartRequired");
    }
    if (maxRollbackAttempts < 0 || maxRollbackAttempts > RollbackPolicy.MAX_ROLLBACK_ATTEMPTS) {
      throw new IllegalArgumentException("maxRollbackAttempts");
    }
    if (maxRestartAttempts < 0 || maxRestartAttempts > RollbackPolicy.MAX_RESTART_ATTEMPTS) {
      throw new IllegalArgumentException("maxRestartAttempts");
    }
    this.restartRequired = restartRequired;
    this.maxRollbackAttempts = maxRollbackAttempts;
    this.maxRestartAttempts = maxRestartAttempts;
    this.verification =
        verification == null
            ? Collections.<VerificationCheck>emptyList()
            : Collections.unmodifiableList(new ArrayList<VerificationCheck>(verification));
  }

  @Override
  public RollbackPlan plan(DeploymentRecord current) {
    return plan(current, restartMode, restartRequired);
  }

  public RollbackPlan plan(
      DeploymentRecord current, RestartMode restartMode, boolean restartRequired) {
    if (current == null || current.state() == null) {
      return null;
    }
    List<DeploymentOperation> manifest = current.manifest();
    if (manifest == null || manifest.isEmpty()) {
      return null;
    }
    Map<String, Object> snapshots = current.snapshots();
    List<RollbackOperation> operations = new ArrayList<RollbackOperation>();
    List<String> preDeploymentSnapshotIds = new ArrayList<String>();
    for (int index = 0; index < manifest.size(); index++) {
      DeploymentOperation operation = manifest.get(index);
      Object snapshot = snapshots == null ? null : snapshots.get(operation.path());
      String snapshotId = snapshotId(snapshot);
      if (snapshotId == null) {
        return null;
      }
      SandboxResolver opResolver = resolver;
      try {
        operations.add(
            RollbackOperation.of(
                opResolver.resolve(operation.path(), SandboxAccessMode.WRITE),
                index,
                snapshotId,
                snapshotKind(operation.kind()),
                index));
      } catch (SandboxRejectionException invalid) {
        return null;
      } catch (RuntimeException invalid) {
        return null;
      }
      preDeploymentSnapshotIds.add(snapshotId);
    }
    RestartMode mode = restartMode == null ? RestartMode.NONE : restartMode;
    if (mode == RestartMode.NONE && restartRequired) {
      return null;
    }
    try {
      return new RollbackPlan(
          current.id(),
          current.state(),
          mode,
          restartRequired,
          operations,
          preDeploymentSnapshotIds,
          Collections.<String>emptyList(),
          verification,
          maxRollbackAttempts,
          maxRestartAttempts,
          0,
          0,
          RollbackProgress.empty());
    } catch (RuntimeException invalid) {
      return null;
    }
  }

  private static String snapshotId(Object snapshot) {
    if (snapshot == null) {
      return null;
    }
    if (snapshot instanceof String) {
      String id = (String) snapshot;
      return id.isEmpty() ? null : id;
    }
    return null;
  }

  private static SnapshotKind snapshotKind(String kind) {
    if (kind == null) {
      return SnapshotKind.FILE;
    }
    if ("jar".equals(kind)) {
      return SnapshotKind.JAR;
    }
    if ("directory".equals(kind)) {
      return SnapshotKind.DIRECTORY;
    }
    if ("deleted".equals(kind)) {
      return SnapshotKind.DELETED;
    }
    return SnapshotKind.FILE;
  }
}
