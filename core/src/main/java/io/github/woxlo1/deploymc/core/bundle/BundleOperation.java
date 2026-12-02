package io.github.woxlo1.deploymc.core.bundle;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;

/** One canonical bundle operation before host path resolution. */
public final class BundleOperation {

  private final int index;
  private final BundleOperationKind kind;
  private final String target;
  private final String declaredSha256;
  private final Long byteCount;
  private final String expectedRevision;

  private BundleOperation(
      int index,
      BundleOperationKind kind,
      String target,
      String declaredSha256,
      Long byteCount,
      String expectedRevision) {
    this.index = index;
    this.kind = kind;
    this.target = target;
    this.declaredSha256 = declaredSha256;
    this.byteCount = byteCount;
    this.expectedRevision = expectedRevision;
  }

  public static BundleOperation of(
      int index,
      BundleOperationKind kind,
      String target,
      String declaredSha256,
      Long byteCount,
      String expectedRevision)
      throws DeploymentException {
    if (index < 0 || index >= BundleLimits.MAX_OPERATIONS || kind == null) {
      throw BundleLimits.invalid("operation index or kind");
    }
    String validatedTarget = BundleLimits.validateRelativePath(target);
    if (kind.requiresStaging()) {
      if (!BundleLimits.isLowerHex64(declaredSha256)
          || byteCount == null
          || byteCount.longValue() < 0L
          || byteCount.longValue() > BundleLimits.MAX_ARTIFACT_BYTES) {
        throw BundleLimits.invalid("operation artifact metadata");
      }
    } else if (declaredSha256 != null || byteCount != null) {
      throw BundleLimits.invalid("delete operation artifact metadata");
    }
    if (expectedRevision != null
        && (kind == BundleOperationKind.CREATE_FILE
            || kind == BundleOperationKind.UPDATE_FOLDER_PLUGIN
            || !expectedRevision.matches("sha256:[0-9a-f]{64}"))) {
      throw BundleLimits.invalid("operation expected revision");
    }
    return new BundleOperation(
        index, kind, validatedTarget, declaredSha256, byteCount, expectedRevision);
  }

  public int index() {
    return index;
  }

  public BundleOperationKind kind() {
    return kind;
  }

  public String target() {
    return target;
  }

  public String declaredSha256() {
    return declaredSha256;
  }

  public Long byteCount() {
    return byteCount;
  }

  public String expectedRevision() {
    return expectedRevision;
  }
}
