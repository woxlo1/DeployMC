package io.github.woxlo1.deploymc.transport;

import io.github.woxlo1.deploymc.core.deploy.DeploymentRecord;
import io.github.woxlo1.deploymc.core.rollback.RollbackPlan;

/**
 * Minimal seam supplying a valid {@link RollbackPlan} for a deployment. Returns null when no valid
 * plan can be built (for example, no pre-deployment snapshots); callers fail closed with
 * NOT_IMPLEMENTED. No raw host path, command, secret, or target write crosses this boundary.
 */
@FunctionalInterface
public interface RollbackPlanSource {

  /** Builds a valid rollback plan, or null if one cannot be constructed. */
  RollbackPlan plan(DeploymentRecord current);
}
