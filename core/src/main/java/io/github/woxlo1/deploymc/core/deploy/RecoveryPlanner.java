package io.github.woxlo1.deploymc.core.deploy;

/** Pure startup recovery planner. It neither writes files nor mutates records. */
public final class RecoveryPlanner {

  private RecoveryPlanner() {}

  public static RecoveryPlan plan(DeploymentRecord record, RecoveryContext context) {
    if (record == null || context == null) {
      return RecoveryPlan.SAFE;
    }
    DeploymentState state = record.state();
    if (state == null) {
      return RecoveryPlan.SAFE;
    }
    if (state.terminal()) {
      return RecoveryPlan.REPORT;
    }
    if (!context.snapshotStoreOpen() || !context.advisoryLockAvailable()) {
      return RecoveryPlan.SAFE;
    }

    switch (state) {
      case CREATED:
      case UPLOADING:
      case VALIDATING:
      case STAGED:
      case AWAITING_APPROVAL:
        return RecoveryPlan.KEEP;
      case APPROVED:
      case SNAPSHOTTING:
        return context.snapshotsComplete() ? RecoveryPlan.VERIFY_SNAPSHOTS : RecoveryPlan.FAIL;
      case APPLYING:
        return canResumeForward(context) ? RecoveryPlan.RESUME_FORWARD : RecoveryPlan.FAIL;
      case RESTART_PENDING:
        return context.sameProcess() && !context.restartHappened()
            ? RecoveryPlan.RESUME_COUNTDOWN
            : RecoveryPlan.VERIFY;
      case RESTARTING:
        return RecoveryPlan.VERIFY;
      case VERIFYING:
        return context.verificationRemainingSeconds() > 0 ? RecoveryPlan.VERIFY : RecoveryPlan.FAIL;
      case FAILED:
        return record.targetWritesOccurred() ? RecoveryPlan.ROLLBACK : RecoveryPlan.REPORT;
      case ROLLING_BACK:
        return context.rollbackProgressRecorded()
            ? RecoveryPlan.RESUME_ROLLBACK
            : RecoveryPlan.SAFE;
      case ROLLBACK_FAILED:
        return RecoveryPlan.SAFE;
      default:
        return RecoveryPlan.SAFE;
    }
  }

  private static boolean canResumeForward(RecoveryContext context) {
    return context.operationsVerified()
        && context.remainingOperationsIdempotent()
        && context.observedHashesMatch();
  }
}
