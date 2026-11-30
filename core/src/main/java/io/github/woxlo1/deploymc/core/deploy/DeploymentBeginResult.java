package io.github.woxlo1.deploymc.core.deploy;

/** Result of a begin request: either a new record or an idempotent reuse. */
public final class DeploymentBeginResult {

  private final DeploymentRecord record;
  private final boolean reused;

  DeploymentBeginResult(DeploymentRecord record, boolean reused) {
    if (record == null) {
      throw new IllegalArgumentException("deployment record is null");
    }
    this.record = record;
    this.reused = reused;
  }

  public DeploymentRecord record() {
    return record;
  }

  public boolean reused() {
    return reused;
  }
}
