package io.github.woxlo1.deploymc.core.webhook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class WebhookSecurityTest {

  private static final byte[] SECRET =
      "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.US_ASCII);
  private static final byte[] BODY =
      "{\"event\":\"deployment.state\"}".getBytes(StandardCharsets.UTF_8);
  private static final long NOW = 1_800_000_000L;

  @Test
  void targetParsingRejectsUnsafeUrls() {
    assertThrows(
        WebhookTargetException.class, () -> WebhookTarget.parse("ftp://hooks.example.invalid/x"));
    assertThrows(
        WebhookTargetException.class,
        () -> WebhookTarget.parse("https://user:pass@hooks.example.invalid/x"));
    assertThrows(WebhookTargetException.class, () -> WebhookTarget.parse("https:///missing-host"));
    assertThrows(WebhookTargetException.class, () -> WebhookTarget.parse(""));
    assertThrows(WebhookTargetException.class, () -> WebhookTarget.parse(null));
  }

  @Test
  void targetParsingAcceptsHttpAndHttps() throws Exception {
    WebhookTarget target = WebhookTarget.parse("https://hooks.example.invalid/path?x=1");
    assertEquals("hooks.example.invalid", target.host());
    assertEquals("https", target.uri().getScheme());
    assertEquals("http", WebhookTarget.parse("http://127.0.0.1:8080/hook").uri().getScheme());
  }

  @Test
  void blockedAddressesCoverLoopbackPrivateLinkLocalAndUniqueLocal() throws Exception {
    String[] blocked = {
      "127.0.0.1",
      "::1",
      "10.1.2.3",
      "172.16.0.1",
      "192.168.1.1",
      "169.254.10.10",
      "0.0.0.0",
      "100.64.0.1",
      "198.18.0.1",
      "224.0.0.1",
      "fc00::1",
      "fe80::1",
      "::ffff:127.0.0.1",
      "2001:db8::1"
    };
    for (String value : blocked) {
      assertTrue(
          WebhookTarget.isBlocked(InetAddress.getByName(value)), "expected blocked: " + value);
    }
    String[] allowed = {"8.8.8.8", "1.1.1.1", "2606:4700:4700::1111"};
    for (String value : allowed) {
      assertFalse(
          WebhookTarget.isBlocked(InetAddress.getByName(value)), "expected allowed: " + value);
    }
  }

  @Test
  void resolutionRejectsBlockedTargetsUnlessExplicitlyAllowed() throws Exception {
    WebhookTarget loopback = WebhookTarget.parse("http://localhost:8080/hook");
    WebhookTargetException failure =
        assertThrows(WebhookTargetException.class, () -> loopback.resolveAndValidate(false));
    assertEquals(WebhookTargetException.SSRF_BLOCKED, failure.code());

    List<InetAddress> allowed = loopback.resolveAndValidate(true);
    assertFalse(allowed.isEmpty());

    WebhookTarget unresolved = WebhookTarget.parse("https://does-not-exist.invalid/hook");
    assertEquals(
        WebhookTargetException.INVALID_TARGET,
        assertThrows(WebhookTargetException.class, () -> unresolved.resolveAndValidate(false))
            .code());
  }

  @Test
  void signatureRoundTripsAndIsDeterministic() {
    String header = WebhookSignature.sign(SECRET, NOW, BODY);
    assertTrue(header.startsWith("t=" + NOW + ",v1="));
    assertEquals(header, WebhookSignature.sign(SECRET, NOW, BODY));
    assertEquals(64, header.substring(header.indexOf("v1=") + 3).length(), "lowercase hex SHA-256");
    assertTrue(WebhookSignature.verify(SECRET, header, BODY, NOW, 300L));
  }

  @Test
  void signatureVerificationFailsClosed() {
    String header = WebhookSignature.sign(SECRET, NOW, BODY);
    assertFalse(
        WebhookSignature.verify(
            SECRET, header, "tampered".getBytes(StandardCharsets.UTF_8), NOW, 300L));
    assertFalse(
        WebhookSignature.verify(
            "ffffffffffffffffffffffffffffffff".getBytes(StandardCharsets.US_ASCII),
            header,
            BODY,
            NOW,
            300L));
    assertFalse(WebhookSignature.verify(SECRET, header, BODY, NOW + 301L, 300L));
    assertFalse(WebhookSignature.verify(SECRET, header, BODY, NOW - 301L, 300L));
    assertFalse(WebhookSignature.verify(SECRET, "v1=abc", BODY, NOW, 300L));
    assertFalse(WebhookSignature.verify(SECRET, "t=not-a-number,v1=abc", BODY, NOW, 300L));
    assertFalse(WebhookSignature.verify(SECRET, header + ",extra=1", BODY, NOW, 300L));
    assertFalse(WebhookSignature.verify(SECRET, null, BODY, NOW, 300L));
    assertFalse(
        WebhookSignature.verify(
            "short".getBytes(StandardCharsets.US_ASCII), header, BODY, NOW, 300L));
  }

  @Test
  void signingRequiresAStrongSecret() {
    assertThrows(
        IllegalArgumentException.class,
        () -> WebhookSignature.sign("short".getBytes(StandardCharsets.US_ASCII), NOW, BODY));
    assertThrows(IllegalArgumentException.class, () -> WebhookSignature.sign(SECRET, NOW, null));
  }
}
