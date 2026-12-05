package io.github.woxlo1.deploymc.core.rollback;

import java.time.Instant;
import java.util.Objects;

/** Immutable persisted boot-loop state. Counters are non-negative signed-int64. */
public final class BootLoopState {

  public static final int MAX_DEPLOYMENT_ID_LENGTH = 128;
  public static final int MAX_LAST_FAILURE_CODE_LENGTH = 128;
  public static final int MAX_ACKNOWLEDGED_BY_LENGTH = 256;

  private final String deploymentId;
  private final long restartGeneration;
  private final long consecutiveFailures;
  private final long attempts;
  private final int maxRestartAttempts;
  private final Instant windowStartedAt;
  private final Instant lastRestartAt;
  private final Instant lastStableAt;
  private final Instant lastFailureAt;
  private final String lastFailureCode;
  private final Instant acknowledgedAt;
  private final String acknowledgedBy;
  private final Instant updatedAt;
  private final BootLoopStatus state;

  public BootLoopState(
      String deploymentId,
      long restartGeneration,
      long consecutiveFailures,
      long attempts,
      int maxRestartAttempts,
      Instant windowStartedAt,
      Instant lastRestartAt,
      Instant lastStableAt,
      Instant lastFailureAt,
      String lastFailureCode,
      Instant acknowledgedAt,
      String acknowledgedBy,
      Instant updatedAt,
      BootLoopStatus state) {
    this.deploymentId = requireDeploymentId(deploymentId);
    requireNonNegative(restartGeneration, "restartGeneration");
    requireNonNegative(consecutiveFailures, "consecutiveFailures");
    requireNonNegative(attempts, "attempts");
    if (maxRestartAttempts < 0 || maxRestartAttempts > 10) {
      throw new IllegalArgumentException("maxRestartAttempts");
    }
    this.restartGeneration = restartGeneration;
    this.consecutiveFailures = consecutiveFailures;
    this.attempts = attempts;
    this.maxRestartAttempts = maxRestartAttempts;
    this.windowStartedAt = Objects.requireNonNull(windowStartedAt, "windowStartedAt");
    this.lastRestartAt = lastRestartAt;
    this.lastStableAt = lastStableAt;
    this.lastFailureAt = lastFailureAt;
    this.lastFailureCode =
        requireNullableBounded(lastFailureCode, "lastFailureCode", MAX_LAST_FAILURE_CODE_LENGTH);
    this.acknowledgedAt = acknowledgedAt;
    this.acknowledgedBy =
        requireNullableBounded(acknowledgedBy, "acknowledgedBy", MAX_ACKNOWLEDGED_BY_LENGTH);
    this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    this.state = Objects.requireNonNull(state, "state");
  }

  public static BootLoopState stable(String deploymentId, int maxRestartAttempts, Instant at) {
    return new BootLoopState(
        deploymentId,
        0L,
        0L,
        0L,
        maxRestartAttempts,
        at,
        null,
        null,
        null,
        null,
        null,
        null,
        at,
        BootLoopStatus.STABLE);
  }

  public String deploymentId() {
    return deploymentId;
  }

  public long restartGeneration() {
    return restartGeneration;
  }

  public long consecutiveFailures() {
    return consecutiveFailures;
  }

  public long attempts() {
    return attempts;
  }

  public int maxRestartAttempts() {
    return maxRestartAttempts;
  }

  public Instant windowStartedAt() {
    return windowStartedAt;
  }

  public Instant lastRestartAt() {
    return lastRestartAt;
  }

  public Instant lastStableAt() {
    return lastStableAt;
  }

  public Instant lastFailureAt() {
    return lastFailureAt;
  }

  public String lastFailureCode() {
    return lastFailureCode;
  }

  public Instant acknowledgedAt() {
    return acknowledgedAt;
  }

  public String acknowledgedBy() {
    return acknowledgedBy;
  }

  public Instant updatedAt() {
    return updatedAt;
  }

  public BootLoopStatus state() {
    return state;
  }

  private static String requireDeploymentId(String value) {
    if (value == null || value.isEmpty() || value.length() > MAX_DEPLOYMENT_ID_LENGTH) {
      throw new IllegalArgumentException("deploymentId");
    }
    return value;
  }

  private static String requireNullableBounded(String value, String field, int maximum) {
    if (value == null) {
      return null;
    }
    if (value.isEmpty() || value.length() > maximum) {
      throw new IllegalArgumentException(field);
    }
    return value;
  }

  private static void requireNonNegative(long value, String field) {
    if (value < 0L) {
      throw new IllegalArgumentException(field);
    }
  }
}
