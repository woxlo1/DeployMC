package io.github.woxlo1.deploymc.sdk;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * HMAC-SHA256 verification for DeployMC webhook deliveries.
 *
 * <p>The canonical scheme lives in {@code core} ({@code WebhookSignature}): the signed input is the
 * decimal Unix timestamp, a dot, and the exact request body bytes, and the header is {@code
 * X-DeployMC-Signature: t=<unix-seconds>,v1=<lowercase hex>}. Verification uses a constant-time
 * comparison and rejects timestamps outside a bounded replay window.
 *
 * <p>This sample uses only the JDK.
 */
public final class WebhookSignatureVerifier {

  public static final String HEADER = "X-DeployMC-Signature";
  public static final int MIN_SECRET_BYTES = 32;
  public static final long DEFAULT_TOLERANCE_SECONDS = 300L;
  private static final int MAX_HEADER_LENGTH = 256;
  private static final String ALGORITHM = "HmacSHA256";

  private WebhookSignatureVerifier() {}

  /** Returns the signature header for {@code body} at {@code timestampSeconds}. */
  public static String sign(byte[] secret, long timestampSeconds, byte[] body) {
    requireSecret(secret);
    if (body == null) {
      throw new IllegalArgumentException("body");
    }
    return "t=" + timestampSeconds + ",v1=" + hex(hmac(secret, timestampSeconds, body));
  }

  /** Verifies {@code header} against {@code body} using the default replay window. */
  public static boolean verify(byte[] secret, String header, byte[] body, long nowSeconds) {
    return verify(secret, header, body, nowSeconds, DEFAULT_TOLERANCE_SECONDS);
  }

  /**
   * Verifies {@code header} against {@code body}.
   *
   * <p>Returns {@code false} for a short secret, a malformed or oversized header, a timestamp
   * outside the replay window, or a signature mismatch. The comparison is constant time.
   */
  public static boolean verify(
      byte[] secret, String header, byte[] body, long nowSeconds, long toleranceSeconds) {
    if (secret == null
        || secret.length < MIN_SECRET_BYTES
        || header == null
        || header.length() > MAX_HEADER_LENGTH
        || body == null
        || toleranceSeconds < 0L) {
      return false;
    }
    Long timestamp = null;
    String signature = null;
    for (String part : header.split(",")) {
      int equals = part.indexOf('=');
      if (equals <= 0) {
        return false;
      }
      String key = part.substring(0, equals);
      String value = part.substring(equals + 1);
      if ("t".equals(key)) {
        if (timestamp != null) {
          return false;
        }
        try {
          timestamp = Long.valueOf(value);
        } catch (NumberFormatException invalid) {
          return false;
        }
      } else if ("v1".equals(key)) {
        if (signature != null) {
          return false;
        }
        signature = value;
      } else {
        return false;
      }
    }
    if (timestamp == null || signature == null) {
      return false;
    }
    long delta = nowSeconds - timestamp.longValue();
    if (delta > toleranceSeconds || delta < -toleranceSeconds) {
      return false;
    }
    String expected = hex(hmac(secret, timestamp.longValue(), body));
    return MessageDigest.isEqual(
        expected.getBytes(StandardCharsets.US_ASCII),
        signature.getBytes(StandardCharsets.US_ASCII));
  }

  private static byte[] hmac(byte[] secret, long timestampSeconds, byte[] body) {
    try {
      Mac mac = Mac.getInstance(ALGORITHM);
      mac.init(new SecretKeySpec(secret, ALGORITHM));
      mac.update(Long.toString(timestampSeconds).getBytes(StandardCharsets.US_ASCII));
      mac.update((byte) '.');
      mac.update(body);
      return mac.doFinal();
    } catch (GeneralSecurityException unavailable) {
      throw new IllegalStateException("HmacSHA256 is unavailable", unavailable);
    }
  }

  private static void requireSecret(byte[] secret) {
    if (secret == null || secret.length < MIN_SECRET_BYTES) {
      throw new IllegalArgumentException("secret must be at least 32 bytes");
    }
  }

  private static String hex(byte[] bytes) {
    StringBuilder hex = new StringBuilder(bytes.length * 2);
    for (byte value : bytes) {
      hex.append(Character.forDigit((value >> 4) & 0x0f, 16));
      hex.append(Character.forDigit(value & 0x0f, 16));
    }
    return hex.toString();
  }
}
