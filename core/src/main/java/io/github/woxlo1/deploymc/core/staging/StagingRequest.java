package io.github.woxlo1.deploymc.core.staging;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentHash;
import io.github.woxlo1.deploymc.core.sandbox.SandboxPath;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/** Immutable, host-supplied input for one staged artifact. */
public final class StagingRequest {

  private final String deploymentId;
  private final int artifactIndex;
  private final SandboxPath target;
  private final Object resolverIdentity;
  private final List<SandboxPath> dataFolders;
  private final byte[] artifactBytes;
  private final String declaredSha256;
  private final String safeTargetName;
  private final String targetRelativePath;
  private final ApplicationObservation application;

  private StagingRequest(
      String deploymentId,
      int artifactIndex,
      SandboxPath target,
      Object resolverIdentity,
      List<SandboxPath> dataFolders,
      byte[] artifactBytes,
      String declaredSha256,
      String safeTargetName,
      String targetRelativePath,
      ApplicationObservation application) {
    this.deploymentId = deploymentId;
    this.artifactIndex = artifactIndex;
    this.target = target;
    this.resolverIdentity = resolverIdentity;
    this.dataFolders = dataFolders;
    this.artifactBytes = artifactBytes.clone();
    this.declaredSha256 = declaredSha256;
    this.safeTargetName = safeTargetName;
    this.targetRelativePath = targetRelativePath;
    this.application = application;
  }

  public static StagingRequest of(
      String deploymentId,
      int artifactIndex,
      SandboxPath target,
      Object resolverIdentity,
      Collection<SandboxPath> dataFolders,
      byte[] artifactBytes,
      String declaredSha256,
      ApplicationObservation application)
      throws DeploymentException {
    if (target == null || artifactBytes == null || application == null || dataFolders == null) {
      throw new DeploymentException(DeploymentException.Reason.STAGING_INVALID, "staging input");
    }
    String id = StagingLimits.validateDeploymentId(deploymentId);
    if (artifactIndex < 0 || artifactIndex >= StagingLimits.MAX_ARTIFACTS) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, "artifact index " + artifactIndex);
    }
    if (resolverIdentity == null
        || !target.belongsTo(resolverIdentity)
        || target.absolutePath() == null) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, "target resolver identity");
    }
    List<SandboxPath> folders = new ArrayList<SandboxPath>();
    for (SandboxPath folder : dataFolders) {
      if (folder == null || !folder.belongsTo(resolverIdentity)) {
        throw new DeploymentException(
            DeploymentException.Reason.STAGING_INVALID, "data-folder resolver identity");
      }
      folders.add(folder);
    }
    StagingLimits.validateArtifactSize(artifactBytes.length);
    String relativePath = StagingLimits.validateRelativePath(target.relativePath());
    String safeName = StagingLimits.normalizeTargetName(StagingPaths.terminal(relativePath));
    if (!StagingLimits.isLowerHex64(declaredSha256)
        || !declaredSha256.equals(DeploymentHash.sha256Hex(artifactBytes))) {
      throw new DeploymentException(DeploymentException.Reason.HASH_MISMATCH, "upload");
    }
    return new StagingRequest(
        id,
        artifactIndex,
        target,
        resolverIdentity,
        Collections.unmodifiableList(folders),
        artifactBytes,
        declaredSha256,
        safeName,
        relativePath,
        application);
  }

  public String deploymentId() {
    return deploymentId;
  }

  public int artifactIndex() {
    return artifactIndex;
  }

  public SandboxPath target() {
    return target;
  }

  public Object resolverIdentity() {
    return resolverIdentity;
  }

  public List<SandboxPath> dataFolders() {
    return dataFolders;
  }

  public byte[] artifactBytes() {
    return artifactBytes.clone();
  }

  public String declaredSha256() {
    return declaredSha256;
  }

  public String safeTargetName() {
    return safeTargetName;
  }

  public String targetRelativePath() {
    return targetRelativePath;
  }

  public ApplicationObservation application() {
    return application;
  }
}
