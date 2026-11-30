package io.github.woxlo1.deploymc.core.deploy;

/** Persisted deployment states from the WP-5.2 normative transition data. */
public enum DeploymentState {
  CREATED("initial", false, TargetWrites.NO),
  UPLOADING("active", false, TargetWrites.NO),
  VALIDATING("active", false, TargetWrites.NO),
  REJECTED("terminal", true, TargetWrites.NO),
  STAGED("active", false, TargetWrites.NO),
  AWAITING_APPROVAL("waiting", false, TargetWrites.NO),
  APPROVED("transient", false, TargetWrites.NO),
  SNAPSHOTTING("active", false, TargetWrites.NO),
  APPLYING("active", false, TargetWrites.YES),
  RESTART_PENDING("active", false, TargetWrites.NO),
  RESTARTING("across-process", false, TargetWrites.NO),
  VERIFYING("active", false, TargetWrites.NO),
  SUCCEEDED("terminal", true, TargetWrites.NO),
  FAILED("failure", false, TargetWrites.NO),
  ROLLING_BACK("active", false, TargetWrites.YES),
  ROLLED_BACK("terminal", true, TargetWrites.NO),
  ROLLBACK_FAILED("failure", false, TargetWrites.NO),
  CANCELLED("terminal", true, TargetWrites.NO),
  SAFE_STATE("safe", true, TargetWrites.UNKNOWN);

  /** Target-file write policy; data-directory writes are allowed in every state. */
  public enum TargetWrites {
    NO,
    YES,
    UNKNOWN
  }

  private final String stateClass;
  private final boolean terminal;
  private final TargetWrites targetWrites;

  DeploymentState(String stateClass, boolean terminal, TargetWrites targetWrites) {
    this.stateClass = stateClass;
    this.terminal = terminal;
    this.targetWrites = targetWrites;
  }

  public String stateClass() {
    return stateClass;
  }

  public boolean terminal() {
    return terminal;
  }

  public TargetWrites targetWrites() {
    return targetWrites;
  }

  public static DeploymentState parse(String value) {
    if (value != null) {
      for (DeploymentState state : values()) {
        if (state.name().equals(value)) {
          return state;
        }
      }
    }
    return null;
  }
}
