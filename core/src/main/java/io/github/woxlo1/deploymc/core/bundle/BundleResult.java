package io.github.woxlo1.deploymc.core.bundle;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentRecord;
import io.github.woxlo1.deploymc.core.deploy.DeploymentState;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Result of one bundle deployment attempt.
 *
 * <p>Precondition failures are thrown before a transaction exists. Once a transaction is created,
 * every operational failure is persisted in the deployment record and also reported here, so the
 * caller can inspect the exact terminal, restart-pending, or safe-state outcome without guessing.
 */
public final class BundleResult {

  /** Closed outcome vocabulary for a bundle attempt. */
  public enum Outcome {
    REUSED,
    FAILED,
    ROLLED_BACK,
    RESTART_PENDING,
    SUCCEEDED,
    SAFE_STATE
  }

  private final DeploymentRecord record;
  private final BundlePlan plan;
  private final List<BundleObservation> observations;
  private final List<BundleHealthCheckResult> healthChecks;
  private final DeploymentException failure;
  private final boolean reused;

  private BundleResult(
      DeploymentRecord record,
      BundlePlan plan,
      List<BundleObservation> observations,
      List<BundleHealthCheckResult> healthChecks,
      DeploymentException failure,
      boolean reused) {
    this.record = record;
    this.plan = plan;
    this.observations =
        Collections.unmodifiableList(new ArrayList<BundleObservation>(observations));
    this.healthChecks =
        Collections.unmodifiableList(new ArrayList<BundleHealthCheckResult>(healthChecks));
    this.failure = failure;
    this.reused = reused;
  }

  static BundleResult reused(DeploymentRecord record, BundlePlan plan) {
    return new BundleResult(
        record, plan, Collections.<BundleObservation>emptyList(), healthChecks(plan), null, true);
  }

  static BundleResult succeeded(
      DeploymentRecord record,
      BundlePlan plan,
      List<BundleObservation> observations,
      List<BundleHealthCheckResult> healthChecks) {
    return new BundleResult(record, plan, observations, healthChecks, null, false);
  }

  static BundleResult restartPending(
      DeploymentRecord record,
      BundlePlan plan,
      List<BundleObservation> observations,
      List<BundleHealthCheckResult> healthChecks) {
    return new BundleResult(record, plan, observations, healthChecks, null, false);
  }

  static BundleResult rolledBack(
      DeploymentRecord record,
      BundlePlan plan,
      List<BundleObservation> observations,
      List<BundleHealthCheckResult> healthChecks,
      DeploymentException failure) {
    return new BundleResult(record, plan, observations, healthChecks, failure, false);
  }

  static BundleResult failed(
      DeploymentRecord record,
      BundlePlan plan,
      List<BundleObservation> observations,
      List<BundleHealthCheckResult> healthChecks,
      DeploymentException failure) {
    return new BundleResult(record, plan, observations, healthChecks, failure, false);
  }

  static List<BundleHealthCheckResult> healthChecks(BundlePlan plan) {
    List<BundleHealthCheckResult> result = new ArrayList<BundleHealthCheckResult>();
    if (plan == null) {
      return Collections.unmodifiableList(result);
    }
    for (BundleHealthCheck check : plan.manifest().healthChecks()) {
      result.add(BundleHealthCheckResult.notRun(check.kind()));
    }
    return Collections.unmodifiableList(result);
  }

  public DeploymentRecord record() {
    return record;
  }

  public BundlePlan plan() {
    return plan;
  }

  public List<BundleObservation> observations() {
    return observations;
  }

  public List<BundleHealthCheckResult> healthChecks() {
    return healthChecks;
  }

  public DeploymentException failure() {
    return failure;
  }

  public boolean reused() {
    return reused;
  }

  public Outcome outcome() {
    if (reused) {
      return Outcome.REUSED;
    }
    DeploymentState state = record.state();
    if (state == DeploymentState.SUCCEEDED) {
      return Outcome.SUCCEEDED;
    }
    if (state == DeploymentState.RESTART_PENDING || state == DeploymentState.RESTARTING) {
      return Outcome.RESTART_PENDING;
    }
    if (state == DeploymentState.ROLLED_BACK) {
      return Outcome.ROLLED_BACK;
    }
    if (state == DeploymentState.SAFE_STATE || state == DeploymentState.ROLLBACK_FAILED) {
      return Outcome.SAFE_STATE;
    }
    return Outcome.FAILED;
  }
}
