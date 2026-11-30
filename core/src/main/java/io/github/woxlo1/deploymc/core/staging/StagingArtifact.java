package io.github.woxlo1.deploymc.core.staging;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** One bounded artifact entry in the staging manifest. */
public final class StagingArtifact {

  private final int index;
  private final String target;
  private final String declaredSha256;
  private final String stagedSha256;
  private final long byteCount;

  private StagingArtifact(
      int index, String target, String declaredSha256, String stagedSha256, long byteCount) {
    this.index = index;
    this.target = target;
    this.declaredSha256 = declaredSha256;
    this.stagedSha256 = stagedSha256;
    this.byteCount = byteCount;
  }

  public static StagingArtifact of(
      int index, String target, String declaredSha256, String stagedSha256, long byteCount)
      throws DeploymentException {
    if (index < 0 || index >= StagingLimits.MAX_ARTIFACTS) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, "artifact index " + index);
    }
    StagingLimits.validateRelativePath(target);
    StagingLimits.validateArtifactSize(byteCount);
    if (!StagingLimits.isLowerHex64(declaredSha256) || !StagingLimits.isLowerHex64(stagedSha256)) {
      throw new DeploymentException(DeploymentException.Reason.STAGING_INVALID, "artifact digest");
    }
    return new StagingArtifact(index, target, declaredSha256, stagedSha256, byteCount);
  }

  public int index() {
    return index;
  }

  public String target() {
    return target;
  }

  public String declaredSha256() {
    return declaredSha256;
  }

  public String stagedSha256() {
    return stagedSha256;
  }

  public long byteCount() {
    return byteCount;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof StagingArtifact)) {
      return false;
    }
    StagingArtifact that = (StagingArtifact) other;
    return index == that.index
        && byteCount == that.byteCount
        && target.equals(that.target)
        && declaredSha256.equals(that.declaredSha256)
        && stagedSha256.equals(that.stagedSha256);
  }

  @Override
  public int hashCode() {
    return Objects.hash(
        Integer.valueOf(index), target, declaredSha256, stagedSha256, Long.valueOf(byteCount));
  }

  Map<String, Object> values() {
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    values.put("byteCount", Long.valueOf(byteCount));
    values.put("declaredSha256", declaredSha256);
    values.put("index", Long.valueOf(index));
    values.put("stagedSha256", stagedSha256);
    values.put("target", target);
    return values;
  }
}
