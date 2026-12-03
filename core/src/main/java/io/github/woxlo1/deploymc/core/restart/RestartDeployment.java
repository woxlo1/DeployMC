package io.github.woxlo1.deploymc.core.restart;

import io.github.woxlo1.deploymc.core.deploy.DeploymentCoordinator;
import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentRecord;
import io.github.woxlo1.deploymc.core.deploy.DeploymentState;

/** Applies WP-5.5 restart transitions to one persisted deployment record. */
public final class RestartDeployment {

  public static final String SYSTEM_ACTOR = "system";

  private final DeploymentCoordinator coordinator;
  private final String deploymentId;
  private final String actor;

  public RestartDeployment(DeploymentCoordinator coordinator, String deploymentId) {
    this(coordinator, deploymentId, SYSTEM_ACTOR);
  }

  public RestartDeployment(DeploymentCoordinator coordinator, String deploymentId, String actor) {
    if (coordinator == null) {
      throw new IllegalArgumentException("coordinator");
    }
    if (deploymentId == null || deploymentId.isEmpty() || deploymentId.length() > 128) {
      throw new IllegalArgumentException("deploymentId");
    }
    if (actor == null || actor.isEmpty() || actor.length() > 256) {
      throw new IllegalArgumentException("actor");
    }
    this.coordinator = coordinator;
    this.deploymentId = deploymentId;
    this.actor = actor;
  }

  /** `RESTART_PENDING -> RESTARTING`; guard: countdown finished and save-all succeeded. */
  public DeploymentRecord shutdownAccepted() throws DeploymentException {
    requireState(DeploymentState.RESTART_PENDING);
    return coordinator.transition(deploymentId, "shutdown-accepted", actor, 0L, null);
  }

  /** `RESTART_PENDING -> FAILED`; no `RESTARTING` transition is made. */
  public DeploymentRecord restartRejected() throws DeploymentException {
    requireState(DeploymentState.RESTART_PENDING);
    return coordinator.transition(deploymentId, "restart-rejected", actor, 0L, null);
  }

  /** `RESTARTING -> VERIFYING` on a new process; no verification success is claimed. */
  public DeploymentRecord startupRecovery() throws DeploymentException {
    requireState(DeploymentState.RESTARTING);
    return coordinator.transition(deploymentId, "startup-recovery", actor, 0L, null);
  }

  public DeploymentRecord read() throws DeploymentException {
    return coordinator.read(deploymentId);
  }

  public String deploymentId() {
    return deploymentId;
  }

  private void requireState(DeploymentState expected) throws DeploymentException {
    DeploymentRecord current = read();
    if (current.state() != expected) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE, deploymentId);
    }
  }
}
