package io.github.woxlo1.deploymc.core.rollback;

import io.github.woxlo1.deploymc.core.verification.VerificationLimits;

/** Closed WP-5.7 rollback policy. No automatic=false bypass exists. */
public final class RollbackPolicy {

  public static final int MAX_ROLLBACK_ATTEMPTS = 10;
  public static final int MAX_RESTART_ATTEMPTS = 10;
  public static final int DEFAULT_ROLLBACK_ATTEMPTS = 2;
  public static final int DEFAULT_RESTART_ATTEMPTS = 2;

  private final int maxRollbackAttempts;
  private final int maxRestartAttempts;
  private final boolean restartWhenOriginalRestarted;
  private final long verificationTimeoutSeconds;
  private final boolean snapshotFailureIsSafeState;

  private RollbackPolicy(
      int maxRollbackAttempts,
      int maxRestartAttempts,
      boolean restartWhenOriginalRestarted,
      long verificationTimeoutSeconds,
      boolean snapshotFailureIsSafeState) {
    requireRange(maxRollbackAttempts, 0, MAX_ROLLBACK_ATTEMPTS, "maxRollbackAttempts");
    requireRange(maxRestartAttempts, 0, MAX_RESTART_ATTEMPTS, "maxRestartAttempts");
    if (verificationTimeoutSeconds < 1L
        || verificationTimeoutSeconds > VerificationLimits.MAX_TIMEOUT_SECONDS) {
      throw new IllegalArgumentException("verificationTimeoutSeconds");
    }
    if (!snapshotFailureIsSafeState) {
      throw new IllegalArgumentException("snapshotFailureIsSafeState");
    }
    this.maxRollbackAttempts = maxRollbackAttempts;
    this.maxRestartAttempts = maxRestartAttempts;
    this.restartWhenOriginalRestarted = restartWhenOriginalRestarted;
    this.verificationTimeoutSeconds = verificationTimeoutSeconds;
    this.snapshotFailureIsSafeState = true;
  }

  public static RollbackPolicy defaultPolicy(long verificationTimeoutSeconds) {
    return new RollbackPolicy(
        DEFAULT_ROLLBACK_ATTEMPTS,
        DEFAULT_RESTART_ATTEMPTS,
        true,
        verificationTimeoutSeconds,
        true);
  }

  public static RollbackPolicy of(
      int maxRollbackAttempts,
      int maxRestartAttempts,
      boolean restartWhenOriginalRestarted,
      long verificationTimeoutSeconds,
      boolean snapshotFailureIsSafeState) {
    return new RollbackPolicy(
        maxRollbackAttempts,
        maxRestartAttempts,
        restartWhenOriginalRestarted,
        verificationTimeoutSeconds,
        snapshotFailureIsSafeState);
  }

  public int maxRollbackAttempts() {
    return maxRollbackAttempts;
  }

  public int maxRestartAttempts() {
    return maxRestartAttempts;
  }

  public boolean restartWhenOriginalRestarted() {
    return restartWhenOriginalRestarted;
  }

  public long verificationTimeoutSeconds() {
    return verificationTimeoutSeconds;
  }

  public boolean snapshotFailureIsSafeState() {
    return snapshotFailureIsSafeState;
  }

  private static void requireRange(int value, int minimum, int maximum, String field) {
    if (value < minimum || value > maximum) {
      throw new IllegalArgumentException(field);
    }
  }
}
