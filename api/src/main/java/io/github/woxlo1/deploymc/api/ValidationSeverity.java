package io.github.woxlo1.deploymc.api;

/**
 * Severity of one {@link ValidationFinding}.
 *
 * @since 1.0.0
 */
public enum ValidationSeverity {
  /** A finding that blocks the deployment. */
  ERROR,
  /** A finding that is reported but does not block the deployment. */
  WARNING,
  /** Informational context that never blocks the deployment. */
  INFO;

  /**
   * Returns whether this severity blocks a deployment.
   *
   * @return {@code true} only for {@link #ERROR}
   * @since 1.0.0
   */
  public boolean blocksDeployment() {
    return this == ERROR;
  }
}
