package io.github.woxlo1.deploymc.core.rollback;

import io.github.woxlo1.deploymc.core.verification.VerificationResult;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Immutable closed rollback result. No raw output, host path, secret, or exception is retained. */
public final class RollbackResult {

  public static final int MAX_ATTEMPTS = 10;
  public static final int MAX_LIST_SIZE = 1000;
  public static final int MAX_KEY_LENGTH = 128;
  public static final int MAX_DEPLOYMENT_ID_LENGTH = 128;

  private final String deploymentId;
  private final RollbackStatus status;
  private final String messageKey;
  private final String code;
  private final int attempt;
  private final int restartAttempt;
  private final List<String> snapshotIds;
  private final List<String> failedStateSnapshotIds;
  private final List<VerificationResult> verification;

  private RollbackResult(
      String deploymentId,
      RollbackStatus status,
      String messageKey,
      String code,
      int attempt,
      int restartAttempt,
      List<String> snapshotIds,
      List<String> failedStateSnapshotIds,
      List<VerificationResult> verification) {
    this.deploymentId = requireDeploymentId(deploymentId);
    this.status = Objects.requireNonNull(status, "status");
    this.messageKey = requireKey(messageKey, "messageKey");
    this.code = requireKey(code, "code");
    requireAttempt(attempt, "attempt");
    requireAttempt(restartAttempt, "restartAttempt");
    this.attempt = attempt;
    this.restartAttempt = restartAttempt;
    this.snapshotIds = immutableStrings(snapshotIds, "snapshotIds");
    this.failedStateSnapshotIds =
        immutableStrings(failedStateSnapshotIds, "failedStateSnapshotIds");
    this.verification = immutableVerification(verification);
    if (this.status == RollbackStatus.ROLLED_BACK) {
      requireRolledBackEvidence();
    }
  }

  private void requireRolledBackEvidence() {
    if (snapshotIds.isEmpty() || failedStateSnapshotIds.isEmpty() || verification.isEmpty()) {
      throw new IllegalArgumentException("rolled back evidence");
    }
    for (VerificationResult result : verification) {
      if (!result.success()) {
        throw new IllegalArgumentException("rolled back verification");
      }
    }
  }

  public static RollbackResult of(
      String deploymentId,
      RollbackStatus status,
      String messageKey,
      String code,
      int attempt,
      int restartAttempt,
      List<String> snapshotIds,
      List<String> failedStateSnapshotIds,
      List<VerificationResult> verification) {
    return new RollbackResult(
        deploymentId,
        status,
        messageKey,
        code,
        attempt,
        restartAttempt,
        snapshotIds,
        failedStateSnapshotIds,
        verification);
  }

  public static RollbackResult unknown(String deploymentId) {
    return new RollbackResult(
        deploymentId,
        RollbackStatus.UNKNOWN,
        "rollback.unknown",
        "UNKNOWN",
        0,
        0,
        emptyStrings(),
        emptyStrings(),
        emptyVerification());
  }

  public static RollbackResult rollbackFailed(String deploymentId, String code) {
    return new RollbackResult(
        deploymentId,
        RollbackStatus.ROLLBACK_FAILED,
        "rollback.failed",
        code,
        0,
        0,
        emptyStrings(),
        emptyStrings(),
        emptyVerification());
  }

  public static RollbackResult safeState(String deploymentId, String code) {
    return new RollbackResult(
        deploymentId,
        RollbackStatus.SAFE_STATE,
        "safe-state.entered",
        code,
        0,
        0,
        emptyStrings(),
        emptyStrings(),
        emptyVerification());
  }

  public String deploymentId() {
    return deploymentId;
  }

  public RollbackStatus status() {
    return status;
  }

  public String messageKey() {
    return messageKey;
  }

  public String code() {
    return code;
  }

  public int attempt() {
    return attempt;
  }

  public int restartAttempt() {
    return restartAttempt;
  }

  public List<String> snapshotIds() {
    return snapshotIds;
  }

  public List<String> failedStateSnapshotIds() {
    return failedStateSnapshotIds;
  }

  public List<VerificationResult> verification() {
    return verification;
  }

  public boolean success() {
    return status.success();
  }

  private static List<String> emptyStrings() {
    return Collections.emptyList();
  }

  private static List<VerificationResult> emptyVerification() {
    return Collections.emptyList();
  }

  private static List<String> immutableStrings(List<String> values, String field) {
    List<String> result = new ArrayList<String>();
    if (values != null) {
      if (values.size() > MAX_LIST_SIZE) {
        throw new IllegalArgumentException(field);
      }
      for (String value : values) {
        result.add(requireKey(value, field));
      }
    }
    return Collections.unmodifiableList(result);
  }

  private static List<VerificationResult> immutableVerification(List<VerificationResult> values) {
    List<VerificationResult> result = new ArrayList<VerificationResult>();
    if (values != null) {
      if (values.size() > MAX_LIST_SIZE) {
        throw new IllegalArgumentException("verification");
      }
      for (VerificationResult value : values) {
        result.add(Objects.requireNonNull(value, "verification"));
      }
    }
    return Collections.unmodifiableList(result);
  }

  private static void requireAttempt(int value, String field) {
    if (value < 0 || value > MAX_ATTEMPTS) {
      throw new IllegalArgumentException(field);
    }
  }

  private static String requireDeploymentId(String value) {
    if (value == null || value.isEmpty() || value.length() > MAX_DEPLOYMENT_ID_LENGTH) {
      throw new IllegalArgumentException("deploymentId");
    }
    return value;
  }

  private static String requireKey(String value, String field) {
    if (value == null || value.isEmpty() || value.length() > MAX_KEY_LENGTH) {
      throw new IllegalArgumentException(field);
    }
    return value;
  }
}
