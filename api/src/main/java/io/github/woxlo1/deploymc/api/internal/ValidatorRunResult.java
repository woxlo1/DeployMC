package io.github.woxlo1.deploymc.api.internal;

import io.github.woxlo1.deploymc.api.ValidationFinding;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable result of running every registered pre-deployment validator once.
 *
 * <p>The merged findings are bounded by {@link ValidatorPipeline#MAX_MERGED_FINDINGS}. {@link
 * #blocked()} is computed from each validator's own outcome, not from the merged list, so
 * truncation can never turn a failing deployment into a passing one.
 *
 * <p>This type is an implementation detail and is excluded from the public API surface.
 */
public final class ValidatorRunResult {

  private final List<ValidationFinding> findings;
  private final List<ValidatorExecution> executions;
  private final boolean blocked;
  private final boolean truncated;

  ValidatorRunResult(
      List<ValidationFinding> findings,
      List<ValidatorExecution> executions,
      boolean blocked,
      boolean truncated) {
    this.findings = Collections.unmodifiableList(new ArrayList<ValidationFinding>(findings));
    this.executions = Collections.unmodifiableList(new ArrayList<ValidatorExecution>(executions));
    this.blocked = blocked;
    this.truncated = truncated;
  }

  /**
   * Returns the merged findings in validator registration order.
   *
   * @return an unmodifiable list, never {@code null}
   */
  public List<ValidationFinding> findings() {
    return findings;
  }

  /**
   * Returns one execution record per validator in registration order.
   *
   * @return an unmodifiable list, never {@code null}
   */
  public List<ValidatorExecution> executions() {
    return executions;
  }

  /**
   * Returns whether the deployment must be aborted.
   *
   * <p>True when any validator failed, threw, timed out, or returned an error finding.
   *
   * @return {@code true} when the deployment is blocked
   */
  public boolean blocked() {
    return blocked;
  }

  /**
   * Returns whether merged findings were dropped because the merge bound was reached.
   *
   * @return {@code true} when at least one finding was not merged
   */
  public boolean truncated() {
    return truncated;
  }

  @Override
  public String toString() {
    return "ValidatorRunResult{executions="
        + executions
        + ", findings="
        + findings.size()
        + ", blocked="
        + blocked
        + ", truncated="
        + truncated
        + '}';
  }
}
