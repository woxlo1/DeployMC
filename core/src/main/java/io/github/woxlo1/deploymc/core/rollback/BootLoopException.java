package io.github.woxlo1.deploymc.core.rollback;

/** Boot-loop persistence/state failure. Fail closed; no restart. */
public final class BootLoopException extends Exception {
  private static final long serialVersionUID = 1L;

  public BootLoopException(String message) {
    super(message);
  }

  public BootLoopException(String message, Throwable cause) {
    super(message, cause);
  }
}
