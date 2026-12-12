package io.github.woxlo1.deploymc.api.internal;

/**
 * Closed outcome of one post-deployment hook invocation.
 *
 * <p>This type is an implementation detail and is excluded from the public API surface.
 */
public enum HookOutcome {
  /** The hook returned normally. */
  COMPLETED,

  /** The hook threw an exception. */
  FAILED,

  /** The hook did not return within the configured timeout. */
  TIMED_OUT;

  /**
   * Returns whether the hook is treated as successful.
   *
   * @return {@code true} only for {@link #COMPLETED}
   */
  public boolean isSuccess() {
    return this == COMPLETED;
  }
}
