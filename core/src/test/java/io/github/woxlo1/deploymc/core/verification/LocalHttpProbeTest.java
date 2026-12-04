package io.github.woxlo1.deploymc.core.verification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class LocalHttpProbeTest {

  @Test
  void loopbackOnlyHttpNoCredentialsNoRedirectsBoundedBodyAndTimeouts() throws Exception {
    AtomicInteger requests = new AtomicInteger();
    HttpServer server =
        HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    server.createContext("/ok", exchange -> respond(exchange, 200, "ok"));
    server.createContext(
        "/large",
        exchange ->
            respond(exchange, 200, new byte[VerificationLimits.MAX_HTTP_RESPONSE_LENGTH + 1]));
    server.createContext(
        "/redirect",
        exchange -> {
          requests.incrementAndGet();
          exchange.getResponseHeaders().add("Location", "/ok");
          exchange.sendResponseHeaders(302, -1);
          exchange.close();
        });
    server.start();
    try {
      String base = "http://127.0.0.1:" + server.getAddress().getPort();
      LocalHttpProbe probe = new LocalHttpProbe();
      HttpProbeResult ok = probe.probe(base + "/ok", 1000L);
      assertEquals(200, ok.status());
      assertEquals("ok", ok.body());
      assertTrue(ok.responseComplete());
      assertFalse(ok.truncated());

      HttpProbeResult large = probe.probe(base + "/large", 1000L);
      assertTrue(large.truncated());
      assertFalse(large.responseComplete());
      assertTrue(
          large.body().getBytes(StandardCharsets.UTF_8).length
              <= VerificationLimits.MAX_HTTP_RESPONSE_LENGTH);

      HttpProbeResult redirected = probe.probe(base + "/redirect", 1000L);
      assertEquals(302, redirected.status());
      assertEquals(1, requests.get());
    } finally {
      server.stop(0);
    }

    assertThrows(
        VerificationException.class, () -> LocalHttpProbe.requireSafeUrl("http://example.com/"));
    assertThrows(
        VerificationException.class, () -> LocalHttpProbe.requireSafeUrl("https://127.0.0.1/"));
    assertThrows(
        VerificationException.class,
        () -> LocalHttpProbe.requireSafeUrl("http://127.0.0.1@example.com/"));
    assertThrows(
        VerificationException.class,
        () -> LocalHttpProbe.requireSafeUrl("http://user:pass@127.0.0.1/"));
    assertThrows(
        VerificationException.class, () -> LocalHttpProbe.requireSafeUrl("http://0.0.0.0/"));
    assertThrows(
        VerificationException.class, () -> LocalHttpProbe.requireSafeUrl("http://192.168.1.1/"));
    assertThrows(
        VerificationException.class,
        () -> LocalHttpProbe.requireSafeUrl("http://[::ffff:127.0.0.1]/"));
    assertThrows(
        VerificationException.class,
        () -> LocalHttpProbe.requireSafeUrl("http://127.0.0.1/?token=x"));
    assertThrows(VerificationException.class, () -> LocalHttpProbe.requireSafeUrl("file:///tmp/x"));
    assertEquals("127.0.0.1", LocalHttpProbe.requireSafeUrl("http://127.0.0.1/").getHost());
    assertEquals("localhost", LocalHttpProbe.requireSafeUrl("http://localhost/").getHost());
    assertEquals("127.0.0.2", LocalHttpProbe.requireSafeUrl("http://127.0.0.2/").getHost());
    assertEquals(
        "::1",
        LocalHttpProbe.requireSafeUrl("http://[::1]/").getHost().replace("[", "").replace("]", ""));
  }

  private static void respond(HttpExchange exchange, int status, String body) {
    respond(exchange, status, body.getBytes(StandardCharsets.UTF_8));
  }

  private static void respond(HttpExchange exchange, int status, byte[] body) {
    try {
      exchange.sendResponseHeaders(status, body.length);
      exchange.getResponseBody().write(body);
    } catch (Exception ignored) {
      // Test server cleanup; probe failure is asserted by the caller.
    } finally {
      exchange.close();
    }
  }
}
