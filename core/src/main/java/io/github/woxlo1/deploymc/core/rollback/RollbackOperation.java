package io.github.woxlo1.deploymc.core.rollback;

import io.github.woxlo1.deploymc.core.sandbox.SandboxPath;
import io.github.woxlo1.deploymc.core.snapshot.SnapshotKind;
import java.util.Objects;

/**
 * One closed rollback operation. Target is canonical sandbox-relative, minted by `SandboxResolver`.
 */
public final class RollbackOperation {

  public static final int MAX_OPERATIONS = 1000;
  public static final int MAX_PATH_LENGTH = 4096;
  public static final int MAX_SNAPSHOT_ID_LENGTH = 128;

  private final String targetPath;
  private final int operationIndex;
  private final String preDeploymentSnapshotId;
  private final SnapshotKind kind;
  private final int order;

  private RollbackOperation(
      String targetPath,
      int operationIndex,
      String preDeploymentSnapshotId,
      SnapshotKind kind,
      int order) {
    this.targetPath = requireCanonicalTarget(targetPath);
    requireNonNegative(operationIndex, "operationIndex");
    requireNonNegative(order, "order");
    this.operationIndex = operationIndex;
    this.preDeploymentSnapshotId = requireSnapshotId(preDeploymentSnapshotId);
    this.kind = Objects.requireNonNull(kind, "kind");
    this.order = order;
  }

  public static RollbackOperation of(
      SandboxPath targetPath,
      int operationIndex,
      String preDeploymentSnapshotId,
      SnapshotKind kind,
      int order) {
    Objects.requireNonNull(targetPath, "targetPath");
    return new RollbackOperation(
        targetPath.relativePath(), operationIndex, preDeploymentSnapshotId, kind, order);
  }

  public String targetPath() {
    return targetPath;
  }

  public int operationIndex() {
    return operationIndex;
  }

  public String preDeploymentSnapshotId() {
    return preDeploymentSnapshotId;
  }

  public SnapshotKind kind() {
    return kind;
  }

  public int order() {
    return order;
  }

  private static String requireCanonicalTarget(String value) {
    if (value == null
        || value.isEmpty()
        || value.length() > MAX_PATH_LENGTH
        || ".".equals(value)
        || "..".equals(value)
        || value.startsWith("/")
        || value.startsWith("\\")
        || value.indexOf('\0') >= 0
        || value.indexOf(':') >= 0) {
      throw new IllegalArgumentException("targetPath");
    }
    return value;
  }

  private static String requireSnapshotId(String value) {
    if (value == null || value.isEmpty() || value.length() > MAX_SNAPSHOT_ID_LENGTH) {
      throw new IllegalArgumentException("preDeploymentSnapshotId");
    }
    return value;
  }

  private static void requireNonNegative(int value, String field) {
    if (value < 0) {
      throw new IllegalArgumentException(field);
    }
  }
}
