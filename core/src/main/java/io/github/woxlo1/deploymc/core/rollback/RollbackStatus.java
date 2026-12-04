package io.github.woxlo1.deploymc.core.rollback;

/** Closed WP-5.7 rollback outcome. Only `ROLLED_BACK` is rollback success. */
public enum RollbackStatus {
  RESTORING,
  RESTORED,
  RESTARTING,
  RESTART_PENDING,
  VERIFYING,
  ROLLED_BACK,
  ROLLBACK_FAILED,
  SAFE_STATE,
  UNKNOWN;

  public boolean success() {
    return this == ROLLED_BACK;
  }

  public boolean terminal() {
    return this == ROLLED_BACK || this == SAFE_STATE;
  }

  public static RollbackStatus parse(String value) {
    if (value != null) {
      for (RollbackStatus status : values()) {
        if (status.name().equals(value)) {
          return status;
        }
      }
    }
    return null;
  }
}
