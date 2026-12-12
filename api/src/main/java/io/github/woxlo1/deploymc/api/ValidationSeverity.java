package io.github.woxlo1.deploymc.api;

/**
 * Severity of one {@link ValidationFinding}.
 *
 * @since 1.0.0
 */
public enum ValidationSeverity {
  ERROR,
  WARNING,
  INFO;

  /**
   * Returns whether this severity blocks a deployment.
   *
   * @return {@code true} only for {@link #ERROR}
   */
  public boolean blocksDeployment() {
    return this == ERROR;
  }
}
