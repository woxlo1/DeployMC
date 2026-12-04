package io.github.woxlo1.deploymc.core.verification;

import io.github.woxlo1.deploymc.core.deploy.DeploymentRecord;

/** Immutable persisted verification result. */
public final class VerificationOutcome {
  private final DeploymentRecord verified;
  private final DeploymentRecord completed;
  private final VerificationSummary summary;

  public VerificationOutcome(
      DeploymentRecord verified, DeploymentRecord completed, VerificationSummary summary) {
    this.verified = verified;
    this.completed = completed;
    this.summary = summary;
  }

  public DeploymentRecord verified() {
    return verified;
  }

  public DeploymentRecord completed() {
    return completed;
  }

  public VerificationSummary summary() {
    return summary;
  }
}
