package io.github.woxlo1.deploymc.core.rollback;

import io.github.woxlo1.deploymc.core.deploy.DeploymentCoordinator;
import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentRecord;
import io.github.woxlo1.deploymc.core.deploy.DeploymentState;
import java.util.Objects;

/** WP-5.7 automatic rollback boundary. No target write means no rollback. */
public final class AutomaticRollback {

  public static final String SYSTEM_ACTOR = "system";
  public static final String TARGET_MODIFIED = "target-modified";

  private final DeploymentCoordinator coordinator;
  private final RollbackService rollbackService;

  public AutomaticRollback(DeploymentCoordinator coordinator, RollbackService rollbackService) {
    this.coordinator = Objects.requireNonNull(coordinator, "coordinator");
    this.rollbackService = Objects.requireNonNull(rollbackService, "rollbackService");
  }

  public boolean shouldRollback(DeploymentRecord record) {
    return record != null
        && record.state() == DeploymentState.FAILED
        && record.targetWritesOccurred();
  }

  /**
   * `FAILED -> ROLLING_BACK target-modified`, persisted before restoration. `maxRollbackAttempts`
   * limits additional attempts but never disables mandatory restoration. `SAFE_STATE` no auto.
   */
  public void start(DeploymentRecord record, RollbackPlan plan, long attempts)
      throws DeploymentException {
    if (!shouldRollback(record)) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE, "no-target-writes");
    }
    if (attempts < 0 || attempts > plan.maxRollbackAttempts()) {
      throw new DeploymentException(DeploymentException.Reason.ROLLBACK_FAILED, "attempt-limit");
    }
    DeploymentRecord current =
        coordinator.transition(record.id(), TARGET_MODIFIED, SYSTEM_ACTOR, attempts, null);
    if (current.state() != DeploymentState.ROLLING_BACK) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE, current.id());
    }
  }

  public RollbackResult restore(RollbackPlan plan) throws Exception {
    return rollbackService.restore(plan);
  }
}
