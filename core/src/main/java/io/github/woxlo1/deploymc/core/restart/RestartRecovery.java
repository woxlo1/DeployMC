package io.github.woxlo1.deploymc.core.restart;

import io.github.woxlo1.deploymc.core.deploy.DeploymentCoordinator;
import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentRecord;
import io.github.woxlo1.deploymc.core.deploy.DeploymentState;
import java.util.ArrayList;
import java.util.List;

/** Startup recovery for restart-spanning deployment records. Verification remains WP-5.6. */
public final class RestartRecovery {

  private RestartRecovery() {}

  /** Maps every persisted `RESTARTING` record to `VERIFYING`, without claiming checks passed. */
  public static List<DeploymentRecord> recoverRestarting(DeploymentCoordinator coordinator)
      throws DeploymentException {
    return recoverRestarting(coordinator, RestartDeployment.SYSTEM_ACTOR);
  }

  public static List<DeploymentRecord> recoverRestarting(
      DeploymentCoordinator coordinator, String actor) throws DeploymentException {
    if (coordinator == null) {
      throw new IllegalArgumentException("coordinator");
    }
    List<DeploymentRecord> recovered = new ArrayList<DeploymentRecord>();
    for (DeploymentRecord record : coordinator.list()) {
      if (record.state() == DeploymentState.RESTARTING) {
        recovered.add(new RestartDeployment(coordinator, record.id(), actor).startupRecovery());
      }
    }
    return recovered;
  }
}
