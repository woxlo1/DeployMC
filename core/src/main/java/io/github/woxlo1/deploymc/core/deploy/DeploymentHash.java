package io.github.woxlo1.deploymc.core.deploy;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Bounded SHA-256 helpers for host-generated deployment identifiers and keys. */
public final class DeploymentHash {

  private static final char[] HEX = "0123456789abcdef".toCharArray();

  private DeploymentHash() {}

  public static String sha256Hex(byte[] bytes) {
    MessageDigest digest;
    try {
      digest = MessageDigest.getInstance("SHA-256");
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException("SHA-256 is unavailable", impossible);
    }
    return toHex(digest.digest(bytes));
  }

  public static String sha256Hex(String value) {
    return sha256Hex(value.getBytes(StandardCharsets.UTF_8));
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

  private static String toHex(byte[] bytes) {
    StringBuilder result = new StringBuilder(bytes.length * 2);
    for (byte value : bytes) {
      int unsigned = value & 0xff;
      result.append(HEX[unsigned >>> 4]);
      result.append(HEX[unsigned & 0x0f]);
    }
    return result.toString();
  }
}
