package io.github.woxlo1.deploymc.core.rollback;

/** Safe-state acknowledgment failure. `SAFE_STATE` remains unchanged. */
public final class SafeStateException extends Exception {
  private static final long serialVersionUID = 1L;

  public SafeStateException(String message) {
    super(message);
  }

  public SafeStateException(String message, Throwable cause) {
    super(message, cause);
  }
}
