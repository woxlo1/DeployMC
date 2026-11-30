package io.github.woxlo1.deploymc.core.deploy;

/** Closed plan values returned by the pure startup recovery planner. */
public enum RecoveryPlan {
  KEEP,
  REPORT,
  FAIL,
  VERIFY_SNAPSHOTS,
  VERIFY_OPERATIONS,
  RESUME_FORWARD,
  RESUME_COUNTDOWN,
  VERIFY,
  ROLLBACK,
  RESUME_ROLLBACK,
  SAFE;

  public static RecoveryPlan parse(String value) {
    if (value != null) {
      for (RecoveryPlan plan : values()) {
        if (plan.name().equals(value)) {
          return plan;
        }
      }
    }
    return null;
  }
}
