package io.github.woxlo1.deploymc.core.rollback;

/**
 * Closed boot-loop status. Unknown/corrupt persisted state must map to `SAFE_STATE`, not restart.
 */
public enum BootLoopStatus {
  STABLE,
  RESTARTING,
  FAILED,
  SAFE_STATE,
  UNKNOWN;

  public boolean success() {
    return false;
  }
}
