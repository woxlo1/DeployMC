package io.github.woxlo1.deploymc.core.staging;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.regex.Pattern;

/** Bounds from the WP-5.3 staging contract. Callers cannot raise them. */
public final class StagingLimits {

  public static final long MAX_ARTIFACT_BYTES = 268435456L;
  public static final int MAX_ARTIFACTS = 64;
  public static final int MAX_MANIFEST_BYTES = 1048576;
  public static final int MAX_RELATIVE_PATH_BYTES = 4096;
  public static final int MAX_DEPLOYMENT_ID_BYTES = 128;
  public static final int MAX_TARGET_NAME_BYTES = 255;

  private static final Pattern DEPLOYMENT_ID = Pattern.compile("[A-Za-z0-9_-]{1,128}");
  private static final Pattern TARGET_NAME = Pattern.compile("[A-Za-z0-9._-]{1,255}");

  private StagingLimits() {}

  public static void validateArtifactSize(long size) throws DeploymentException {
    if (size < 0 || size > MAX_ARTIFACT_BYTES) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, "artifact byte count " + size);
    }
  }

  public static void validateArtifactCount(int count) throws DeploymentException {
    if (count < 0 || count > MAX_ARTIFACTS) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, "artifact count " + count);
    }
  }

  public static void validateManifestSize(int size) throws DeploymentException {
    if (size < 0 || size > MAX_MANIFEST_BYTES) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, "manifest byte count " + size);
    }
  }

  public static String validateDeploymentId(String deploymentId) throws DeploymentException {
    if (deploymentId == null
        || byteLength(deploymentId) > MAX_DEPLOYMENT_ID_BYTES
        || !DEPLOYMENT_ID.matcher(deploymentId).matches()) {
      throw new DeploymentException(DeploymentException.Reason.STAGING_INVALID, "deployment id");
    }
    return deploymentId;
  }

  public static String normalizeTargetName(String name) throws DeploymentException {
    if (name == null) {
      throw new DeploymentException(DeploymentException.Reason.STAGING_INVALID, "target name");
    }
    String normalized = Normalizer.normalize(name, Normalizer.Form.NFC);
    if (byteLength(normalized) > MAX_TARGET_NAME_BYTES
        || ".".equals(normalized)
        || "..".equals(normalized)
        || !TARGET_NAME.matcher(normalized).matches()) {
      throw new DeploymentException(DeploymentException.Reason.STAGING_INVALID, "target name");
    }
    return normalized;
  }

  public static String validateRelativePath(String relativePath) throws DeploymentException {
    if (relativePath == null
        || relativePath.isEmpty()
        || byteLength(relativePath) > MAX_RELATIVE_PATH_BYTES
        || relativePath.indexOf('\0') >= 0
        || relativePath.indexOf('\\') >= 0
        || relativePath.startsWith("/")
        || relativePath.contains("//")
        || relativePath.endsWith("/")) {
      throw new DeploymentException(DeploymentException.Reason.STAGING_INVALID, "relative path");
    }
    for (String segment : relativePath.split("/")) {
      if (segment.isEmpty() || ".".equals(segment) || "..".equals(segment)) {
        throw new DeploymentException(DeploymentException.Reason.STAGING_INVALID, "relative path");
      }
    }
    return relativePath;
  }

  public static boolean isLowerHex64(String value) {
    if (value == null || value.length() != 64) {
      return false;
    }
    for (int index = 0; index < value.length(); index++) {
      char character = value.charAt(index);
      if (!((character >= '0' && character <= '9') || (character >= 'a' && character <= 'f'))) {
        return false;
      }
    }
    return true;
  }

  public static int byteLength(String value) {
    return value.getBytes(StandardCharsets.UTF_8).length;
  }
}
