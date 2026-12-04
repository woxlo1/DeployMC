package io.github.woxlo1.deploymc.core.rollback;

import io.github.woxlo1.deploymc.core.restart.RestartMode;

/** Bounded closed request for one rollback restart attempt. */
public final class RollbackRequest {

  public static final int MAX_RESTART_ATTEMPTS = 10;
  public static final int MAX_DEPLOYMENT_ID_LENGTH = 128;

  private final String deploymentId;
  private final RestartMode originalRestartMode;
  private final boolean restartRequired;
  private final int restartAttempt;

  public RollbackRequest(
      String deploymentId,
      RestartMode originalRestartMode,
      boolean restartRequired,
      int restartAttempt) {
    this.deploymentId = requireDeploymentId(deploymentId);
    if (originalRestartMode == null) {
      throw new IllegalArgumentException("originalRestartMode");
    }
    this.originalRestartMode = originalRestartMode;
    this.restartRequired = restartRequired;
    if (restartAttempt < 0 || restartAttempt > MAX_RESTART_ATTEMPTS) {
      throw new IllegalArgumentException("restartAttempt");
    }
    this.restartAttempt = restartAttempt;
  }

  public String deploymentId() {
    return deploymentId;
  }

  public RestartMode originalRestartMode() {
    return originalRestartMode;
  }

  public boolean restartRequired() {
    return restartRequired;
  }

  public int restartAttempt() {
    return restartAttempt;
  }

  private static String requireDeploymentId(String value) {
    if (value == null || value.isEmpty() || value.length() > MAX_DEPLOYMENT_ID_LENGTH) {
      throw new IllegalArgumentException("deploymentId");
    }
    return value;
  }
}
