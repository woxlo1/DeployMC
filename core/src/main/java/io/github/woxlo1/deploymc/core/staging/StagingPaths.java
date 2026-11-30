package io.github.woxlo1.deploymc.core.staging;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;

/** Builds sandbox-relative staging paths from bounded identifiers. */
public final class StagingPaths {

  private StagingPaths() {}

  public static String transaction(String deploymentId) throws DeploymentException {
    return "deployments/" + StagingLimits.validateDeploymentId(deploymentId);
  }

  public static String manifest(String deploymentId) throws DeploymentException {
    return transaction(deploymentId) + "/manifest.json";
  }

  public static String manifestPart(String deploymentId) throws DeploymentException {
    return manifest(deploymentId) + ".part";
  }

  public static String artifact(String deploymentId, int index, String safeTargetName)
      throws DeploymentException {
    return transaction(deploymentId)
        + "/artifacts/"
        + validateIndex(index)
        + "-"
        + StagingLimits.normalizeTargetName(safeTargetName);
  }

  public static String artifactPart(String deploymentId, int index, String safeTargetName)
      throws DeploymentException {
    return artifact(deploymentId, index, safeTargetName) + ".part";
  }

  public static String parent(String relativePath) {
    int separator = relativePath.lastIndexOf('/');
    if (separator <= 0) {
      return "";
    }
    return relativePath.substring(0, separator);
  }

  public static String terminal(String relativePath) {
    int separator = relativePath.lastIndexOf('/');
    if (separator < 0) {
      return relativePath;
    }
    return relativePath.substring(separator + 1);
  }

  private static int validateIndex(int index) throws DeploymentException {
    if (index < 0 || index >= StagingLimits.MAX_ARTIFACTS) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, "artifact index " + index);
    }
    return index;
  }
}
