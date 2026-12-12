package io.github.woxlo1.deploymc.api;

/**
 * Closed terminal state of a deployment reported to a {@link PostDeploymentHook}.
 *
 * @since 1.0.0
 */
public enum DeploymentOutcomeState {
  SUCCEEDED,
  FAILED,
  ROLLED_BACK,
  CANCELLED;

  /**
   * Returns whether this state is terminal.
   *
   * @return always {@code true}; every outcome state is terminal
   */
  public boolean terminal() {
    return true;
  }
}
