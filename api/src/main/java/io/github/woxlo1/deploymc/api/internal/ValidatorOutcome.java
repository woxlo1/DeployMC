package io.github.woxlo1.deploymc.api.internal;

/**
 * Closed outcome of one pre-deployment validator invocation.
 *
 * <p>This type is an implementation detail and is excluded from the public API surface.
 */
public enum ValidatorOutcome {
  /** The validator returned a bounded result without error findings. */
  PASSED,

  /** The validator returned a result containing at least one error finding. */
  FAILED,

  /** The validator returned {@code null} or threw an exception. */
  THREW,

  /** The validator did not return within the configured timeout. */
  TIMED_OUT;

  /**
   * Returns whether the validator is treated as successful.
   *
   * @return {@code true} only for {@link #PASSED}
   */
  public boolean isSuccess() {
    return this == PASSED;
  }
}
