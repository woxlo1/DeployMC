package io.github.woxlo1.deploymc.core.deploy;

import java.security.SecureRandom;

/** Host-generated deployment identifiers. Raw request input never selects a file path. */
public final class DeploymentIds {

  private static final SecureRandom RANDOM = new SecureRandom();

  private DeploymentIds() {}

  public static String generate() {
    byte[] bytes = new byte[16];
    RANDOM.nextBytes(bytes);
    return "dep-" + DeploymentHash.sha256Hex(bytes).substring(0, 32);
  }

  public static String requireValid(String id) throws DeploymentException {
    if (id == null || !id.matches("dep-[0-9a-f]{32}")) {
      throw new DeploymentException(
          DeploymentException.Reason.INVALID_REQUEST, "deployment id is invalid");
    }
    return id;
  }
}
