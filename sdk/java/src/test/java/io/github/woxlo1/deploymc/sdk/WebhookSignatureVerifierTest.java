package io.github.woxlo1.deploymc.sdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class WebhookSignatureVerifierTest {

  // Shared fixed vector used by every language sample in this repository.
  private static final byte[] SECRET =
      "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.US_ASCII);
  private static final long TIMESTAMP = 1_800_000_000L;
  private static final byte[] BODY =
      "{\"event\":\"deployment.state\"}".getBytes(StandardCharsets.UTF_8);
  private static final String EXPECTED_HEX =
      "1e838eb79ec22fe86136dadacc6ae8bc6e3d1b82118933dd8460ce71684939f3";
  private static final String EXPECTED_HEADER = "t=" + TIMESTAMP + ",v1=" + EXPECTED_HEX;

  @Test
  void signsTheSharedVector() {
    assertEquals(EXPECTED_HEADER, WebhookSignatureVerifier.sign(SECRET, TIMESTAMP, BODY));
  }

  @Test
  void verifiesTheSharedVector() {
    assertTrue(WebhookSignatureVerifier.verify(SECRET, EXPECTED_HEADER, BODY, TIMESTAMP));
  }

  @Test
  void acceptsTheReplayWindowBoundary() {
    long tolerance = WebhookSignatureVerifier.DEFAULT_TOLERANCE_SECONDS;
    assertTrue(
        WebhookSignatureVerifier.verify(SECRET, EXPECTED_HEADER, BODY, TIMESTAMP - tolerance));
    assertTrue(
        WebhookSignatureVerifier.verify(SECRET, EXPECTED_HEADER, BODY, TIMESTAMP + tolerance));
  }

  @Test
  void rejectsATamperedBody() {
    byte[] tampered = "{\"event\":\"other.state\"}".getBytes(StandardCharsets.UTF_8);
    assertFalse(WebhookSignatureVerifier.verify(SECRET, EXPECTED_HEADER, tampered, TIMESTAMP));
  }

  @Test
  void rejectsAWrongSecret() {
    byte[] other = "fedcba9876543210fedcba9876543210".getBytes(StandardCharsets.US_ASCII);
    assertFalse(WebhookSignatureVerifier.verify(other, EXPECTED_HEADER, BODY, TIMESTAMP));
  }

  @Test
  void rejectsAShortSecret() {
    byte[] shortSecret = "too-short".getBytes(StandardCharsets.US_ASCII);
    assertFalse(WebhookSignatureVerifier.verify(shortSecret, EXPECTED_HEADER, BODY, TIMESTAMP));
  }

  @Test
  void rejectsATimestampOutsideTheWindow() {
    long tolerance = WebhookSignatureVerifier.DEFAULT_TOLERANCE_SECONDS;
    assertFalse(
        WebhookSignatureVerifier.verify(SECRET, EXPECTED_HEADER, BODY, TIMESTAMP - tolerance - 1));
    assertFalse(
        WebhookSignatureVerifier.verify(SECRET, EXPECTED_HEADER, BODY, TIMESTAMP + tolerance + 1));
  }

  @Test
  void rejectsMalformedHeaders() {
    StringBuilder oversized = new StringBuilder("t=");
    for (int i = 0; i < 300; i++) {
      oversized.append('1');
    }
    String longTimestamp = oversized.append(",v1=").append(EXPECTED_HEX).toString();
    String[] malformed = {
      null,
      "",
      EXPECTED_HEX,
      "v1=" + EXPECTED_HEX,
      "t=" + TIMESTAMP,
      "t=" + TIMESTAMP + ",v1=" + EXPECTED_HEX + ",v1=" + EXPECTED_HEX,
      "t=" + TIMESTAMP + ",t=" + TIMESTAMP + ",v1=" + EXPECTED_HEX,
      "t=" + TIMESTAMP + ",v1=" + EXPECTED_HEX + ",v0=deadbeef",
      "t=not-a-number,v1=" + EXPECTED_HEX,
      "t=" + TIMESTAMP + ";v1=" + EXPECTED_HEX,
      "t=" + TIMESTAMP + ",v1=" + EXPECTED_HEX.toUpperCase(java.util.Locale.ROOT),
      longTimestamp,
    };
    for (String header : malformed) {
      assertFalse(
          WebhookSignatureVerifier.verify(SECRET, header, BODY, TIMESTAMP),
          "expected rejection for " + header);
    }
  }

  @Test
  void rejectsANegativeTolerance() {
    assertFalse(WebhookSignatureVerifier.verify(SECRET, EXPECTED_HEADER, BODY, TIMESTAMP, -1L));
  }

  @Test
  void signRejectsAShortSecret() {
    byte[] shortSecret = "too-short".getBytes(StandardCharsets.US_ASCII);
    assertThrows(
        IllegalArgumentException.class,
        () -> WebhookSignatureVerifier.sign(shortSecret, TIMESTAMP, BODY));
  }
}
