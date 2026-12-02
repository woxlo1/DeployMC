package io.github.woxlo1.deploymc.core.bundle;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.regex.Pattern;

/** Closed WP-5.4 bounds. Request data can never raise them. */
public final class BundleLimits {

  public static final int MAX_OPERATIONS = 64;
  public static final long MAX_ARTIFACT_BYTES = 268435456L;
  public static final int MAX_MANIFEST_BYTES = 1048576;
  public static final int MAX_MANIFEST_DEPTH = 32;
  public static final int MAX_HEALTH_CHECKS = 16;
  public static final long MAX_HEALTH_CHECK_TIMEOUT_SECONDS = 600L;
  public static final int MAX_RELATIVE_PATH_BYTES = 4096;
  public static final int MAX_DEPLOYMENT_ID_BYTES = 128;

  private static final Pattern DEPLOYMENT_ID = Pattern.compile("[A-Za-z0-9_-]{1,128}");

  private BundleLimits() {}

  public static void validateManifestSize(int size) throws DeploymentException {
    if (size < 1 || size > MAX_MANIFEST_BYTES) {
      throw invalid("manifest byte count " + size);
    }
  }

  public static String validateDeploymentId(String deploymentId) throws DeploymentException {
    if (deploymentId == null
        || byteLength(deploymentId) > MAX_DEPLOYMENT_ID_BYTES
        || !DEPLOYMENT_ID.matcher(deploymentId).matches()) {
      throw invalid("deployment id");
    }
    return deploymentId;
  }

  public static String validateRelativePath(String relativePath) throws DeploymentException {
    if (relativePath == null
        || relativePath.isEmpty()
        || byteLength(relativePath) > MAX_RELATIVE_PATH_BYTES
        || relativePath.charAt(0) == '/'
        || relativePath.charAt(relativePath.length() - 1) == '/'
        || relativePath.indexOf('\\') >= 0
        || relativePath.contains("//")
        || !Normalizer.isNormalized(relativePath, Normalizer.Form.NFC)) {
      throw invalid("bundle target path");
    }
    for (int index = 0; index < relativePath.length(); index++) {
      char character = relativePath.charAt(index);
      if (character <= 0x20 || character == 0x7f) {
        throw invalid("bundle target path");
      }
    }
    for (String segment : relativePath.split("/")) {
      if (segment.isEmpty() || ".".equals(segment) || "..".equals(segment)) {
        throw invalid("bundle target path");
      }
    }
    return relativePath;
  }

  public static int byteLength(String value) {
    return value.getBytes(StandardCharsets.UTF_8).length;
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

  public static DeploymentException invalid(String detail) {
    return new DeploymentException(DeploymentException.Reason.BUNDLE_INVALID, detail);
  }

  public static DeploymentException conflict(String detail) {
    return new DeploymentException(DeploymentException.Reason.BUNDLE_CONFLICT, detail);
  }

  public static DeploymentException notAtomic(String detail) {
    return new DeploymentException(DeploymentException.Reason.BUNDLE_NOT_ATOMIC, detail);
  }
}
