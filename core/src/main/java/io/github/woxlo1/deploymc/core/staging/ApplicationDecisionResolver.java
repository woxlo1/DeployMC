package io.github.woxlo1.deploymc.core.staging;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;

/**
 * Applies the closed WP-5.3 decision table. Unknown capabilities and an unknown load state always
 * fail closed; platform identity alone never enables a strategy.
 */
public final class ApplicationDecisionResolver {

  private ApplicationDecisionResolver() {}

  public static ApplicationStrategy decide(ApplicationObservation observation)
      throws DeploymentException {
    if (observation == null) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, "application observation");
    }
    if (observation.updateFolder().available()) {
      return ApplicationStrategy.UPDATE_FOLDER;
    }
    if (observation.restartTimeSwap().available()) {
      return ApplicationStrategy.RESTART_TIME_SWAP;
    }
    if (observation.loaded() == TargetLoadState.UNLOADED
        && observation.directReplace().available()) {
      return ApplicationStrategy.DIRECT_UNLOADED;
    }
    return ApplicationStrategy.REFUSE;
  }
}
