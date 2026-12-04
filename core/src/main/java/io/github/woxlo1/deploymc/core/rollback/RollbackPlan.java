package io.github.woxlo1.deploymc.core.rollback;

import io.github.woxlo1.deploymc.core.deploy.DeploymentState;
import io.github.woxlo1.deploymc.core.restart.RestartMode;
import io.github.woxlo1.deploymc.core.verification.VerificationCheck;
import io.github.woxlo1.deploymc.core.verification.VerificationLimits;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Immutable closed rollback plan. No raw host path, command, secret, or extra field exists. */
public final class RollbackPlan {

  public static final int MAX_DEPLOYMENT_ID_LENGTH = 128;
  public static final int MAX_SNAPSHOT_ID_LENGTH = 128;
  public static final int MAX_SNAPSHOT_IDS = 1000;

  private final String deploymentId;
  private final DeploymentState originalState;
  private final RestartMode originalRestartMode;
  private final boolean restartRequired;
  private final List<RollbackOperation> operations;
  private final List<String> preDeploymentSnapshotIds;
  private final List<String> failedStateSnapshotIds;
  private final List<VerificationCheck> verification;
  private final int maxRollbackAttempts;
  private final int maxRestartAttempts;
  private final int attempt;
  private final int restartAttempt;
  private final RollbackProgress progress;

  public RollbackPlan(
      String deploymentId,
      DeploymentState originalState,
      RestartMode originalRestartMode,
      boolean restartRequired,
      List<RollbackOperation> operations,
      List<String> preDeploymentSnapshotIds,
      List<String> failedStateSnapshotIds,
      List<VerificationCheck> verification,
      int maxRollbackAttempts,
      int maxRestartAttempts,
      int attempt,
      int restartAttempt,
      RollbackProgress progress) {
    this.deploymentId = requireDeploymentId(deploymentId);
    this.originalState = Objects.requireNonNull(originalState, "originalState");
    this.originalRestartMode = Objects.requireNonNull(originalRestartMode, "originalRestartMode");
    if (this.originalRestartMode == RestartMode.NONE && restartRequired) {
      throw new IllegalArgumentException("restartRequired");
    }
    this.restartRequired = restartRequired;
    this.operations = immutableOperations(operations);
    this.preDeploymentSnapshotIds =
        immutableSnapshotIds(preDeploymentSnapshotIds, "preDeploymentSnapshotIds");
    this.failedStateSnapshotIds =
        immutableSnapshotIds(failedStateSnapshotIds, "failedStateSnapshotIds");
    requireExactPreDeploymentSnapshots(this.operations, this.preDeploymentSnapshotIds);
    this.verification = immutableVerification(verification);
    requireRange(
        maxRollbackAttempts, 0, RollbackPolicy.MAX_ROLLBACK_ATTEMPTS, "maxRollbackAttempts");
    requireRange(maxRestartAttempts, 0, RollbackPolicy.MAX_RESTART_ATTEMPTS, "maxRestartAttempts");
    requireRange(attempt, 0, maxRollbackAttempts, "attempt");
    requireRange(restartAttempt, 0, maxRestartAttempts, "restartAttempt");
    this.maxRollbackAttempts = maxRollbackAttempts;
    this.maxRestartAttempts = maxRestartAttempts;
    this.attempt = attempt;
    this.restartAttempt = restartAttempt;
    this.progress = Objects.requireNonNull(progress, "progress");
  }

  public String deploymentId() {
    return deploymentId;
  }

  public DeploymentState originalState() {
    return originalState;
  }

  public RestartMode originalRestartMode() {
    return originalRestartMode;
  }

  public boolean restartRequired() {
    return restartRequired;
  }

  public List<RollbackOperation> operations() {
    return operations;
  }

  public List<String> preDeploymentSnapshotIds() {
    return preDeploymentSnapshotIds;
  }

  public List<String> failedStateSnapshotIds() {
    return failedStateSnapshotIds;
  }

  public List<VerificationCheck> verification() {
    return verification;
  }

  public int maxRollbackAttempts() {
    return maxRollbackAttempts;
  }

  public int maxRestartAttempts() {
    return maxRestartAttempts;
  }

  public int attempt() {
    return attempt;
  }

  public int restartAttempt() {
    return restartAttempt;
  }

  public RollbackProgress progress() {
    return progress;
  }

  public RollbackPlan withFailedStateSnapshotIds(List<String> ids) {
    return new RollbackPlan(
        deploymentId,
        originalState,
        originalRestartMode,
        restartRequired,
        operations,
        preDeploymentSnapshotIds,
        ids,
        verification,
        maxRollbackAttempts,
        maxRestartAttempts,
        attempt,
        restartAttempt,
        progress);
  }

  public RollbackPlan withProgress(RollbackProgress progress) {
    return new RollbackPlan(
        deploymentId,
        originalState,
        originalRestartMode,
        restartRequired,
        operations,
        preDeploymentSnapshotIds,
        failedStateSnapshotIds,
        verification,
        maxRollbackAttempts,
        maxRestartAttempts,
        attempt,
        restartAttempt,
        progress);
  }

  private static List<RollbackOperation> immutableOperations(List<RollbackOperation> values) {
    if (values == null || values.isEmpty() || values.size() > RollbackOperation.MAX_OPERATIONS) {
      throw new IllegalArgumentException("operations");
    }
    List<RollbackOperation> result = new ArrayList<RollbackOperation>(values);
    for (RollbackOperation operation : result) {
      if (operation == null) {
        throw new IllegalArgumentException("operations");
      }
    }
    result.sort((left, right) -> Integer.compare(left.order(), right.order()));
    Set<String> targets = new HashSet<String>();
    Set<Integer> orders = new HashSet<Integer>();
    Set<Integer> indices = new HashSet<Integer>();
    for (RollbackOperation operation : result) {
      if (!targets.add(operation.targetPath())) {
        throw new IllegalArgumentException("duplicate target");
      }
      if (!orders.add(Integer.valueOf(operation.order()))) {
        throw new IllegalArgumentException("duplicate order");
      }
      if (!indices.add(Integer.valueOf(operation.operationIndex()))) {
        throw new IllegalArgumentException("duplicate operationIndex");
      }
    }
    return Collections.unmodifiableList(result);
  }

  private static void requireExactPreDeploymentSnapshots(
      List<RollbackOperation> operations, List<String> preDeploymentSnapshotIds) {
    List<String> expected = new ArrayList<String>();
    for (RollbackOperation operation : operations) {
      expected.add(operation.preDeploymentSnapshotId());
    }
    List<String> actual = new ArrayList<String>(preDeploymentSnapshotIds);
    Collections.sort(actual);
    Collections.sort(expected);
    if (!actual.equals(expected)) {
      throw new IllegalArgumentException("preDeploymentSnapshotIds");
    }
  }

  private static List<String> immutableSnapshotIds(List<String> values, String field) {
    List<String> result = new ArrayList<String>();
    if (values != null) {
      if (values.size() > MAX_SNAPSHOT_IDS) {
        throw new IllegalArgumentException(field);
      }
      Set<String> seen = new HashSet<String>();
      for (String value : values) {
        if (value == null || value.isEmpty() || value.length() > MAX_SNAPSHOT_ID_LENGTH) {
          throw new IllegalArgumentException(field);
        }
        if (!seen.add(value)) {
          throw new IllegalArgumentException(field);
        }
        result.add(value);
      }
    }
    return Collections.unmodifiableList(result);
  }

  private static List<VerificationCheck> immutableVerification(List<VerificationCheck> values) {
    List<VerificationCheck> result = new ArrayList<VerificationCheck>();
    if (values != null) {
      if (values.size() > VerificationLimits.MAX_CHECKS) {
        throw new IllegalArgumentException("verification");
      }
      for (VerificationCheck value : values) {
        result.add(Objects.requireNonNull(value, "verification"));
      }
    }
    return Collections.unmodifiableList(result);
  }

  private static String requireDeploymentId(String value) {
    if (value == null || value.isEmpty() || value.length() > MAX_DEPLOYMENT_ID_LENGTH) {
      throw new IllegalArgumentException("deploymentId");
    }
    return value;
  }

  private static void requireRange(int value, int minimum, int maximum, String field) {
    if (value < minimum || value > maximum) {
      throw new IllegalArgumentException(field);
    }
  }
}
