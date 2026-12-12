package io.github.woxlo1.deploymc.api;

/**
 * Closed terminal state of a deployment reported to a {@link PostDeploymentHook}.
 *
 * @since 1.0.0
 */
public enum DeploymentOutcomeState {
  /** The deployment was applied successfully. */
  SUCCEEDED,
  /** The deployment failed before or while being applied. */
  FAILED,
  /** The deployment was reverted to its previous state. */
  ROLLED_BACK,
  /** The deployment was cancelled before completion. */
  CANCELLED;

  /**
   * Returns whether this state is terminal.
   *
   * @return always {@code true}; every outcome state is terminal
   * @since 1.0.0
   */
  public boolean terminal() {
    return true;
  }
}
