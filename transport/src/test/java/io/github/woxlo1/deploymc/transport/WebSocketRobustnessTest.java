package io.github.woxlo1.deploymc.transport;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.auth.AuthenticationFailure;
import io.github.woxlo1.deploymc.core.auth.AuthenticationResult;
import io.github.woxlo1.deploymc.core.auth.Authenticator;
import io.github.woxlo1.deploymc.core.auth.Identity;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Locale;
import org.junit.jupiter.api.Test;

/**
 * WP-6.6 WebSocket robustness: malformed frames never kill the transport and a reconnect storm
 * releases its per-identity connection slots. Embedded sockets only; no running server.
 */
class WebSocketRobustnessTest {

  private static final String TOKEN = "dmc_robustness_test_token_0123456789";
  private static final String WS_KEY = "dGhlIHNhbXBsZSBub25jZQ==";
  private static final long TIMEOUT_MILLIS = 5_000L;

  @Test
  void malformedFramesAreRejectedWithoutKillingTheServer() throws Exception {
    NettyTransportServer server = newServer(TransportConfig.builder(bind()).build());
    try {
      server.start();
      for (byte[] frame : malformedFrames()) {
        try (Socket socket = openUpgrade(server.port())) {
          socket.getOutputStream().write(frame);
          socket.getOutputStream().flush();
          socket.setSoTimeout(1_000);
          try {
            while (socket.getInputStream().read() != -1) {
              // Drain any close frame; a protocol error may also just close the socket.
            }
          } catch (SocketTimeoutException tolerated) {
            // The server is allowed to keep the connection open after an ignored frame.
          }
        }
        assertTrue(
            health(server.port()).startsWith("HTTP/1.1 200"),
            "the transport must stay alive after a malformed frame");
      }
      try (Socket socket = openUpgrade(server.port())) {
        assertTrue(socket.isConnected());
      }
    } finally {
      server.stop();
    }
  }

  @Test
  void reconnectStormReleasesPerIdentitySlots() throws Exception {
    NettyTransportServer server =
        newServer(
            TransportConfig.builder(bind())
                .maxWebSocketConnections(10)
                .maxWebSocketConnectionsPerIdentity(1)
                .build());
    try {
      server.start();
      for (int cycle = 0; cycle < 30; cycle++) {
        try (Socket socket = openUpgradeEventually(server.port())) {
          assertTrue(socket.isConnected());
        }
      }
    } finally {
      server.stop();
    }
  }

  private static java.util.List<byte[]> malformedFrames() {
    java.util.List<byte[]> frames = new java.util.ArrayList<byte[]>();
    frames.add(new byte[] {(byte) 0x81, 0x02, 'h', 'i'}); // unmasked client text frame
    frames.add(masked(0x82, "binary".getBytes(StandardCharsets.UTF_8))); // binary frame
    frames.add(masked(0x81, new byte[] {(byte) 0xC3, 0x28})); // invalid UTF-8 text
    frames.add(masked(0x83, new byte[] {'x'})); // reserved opcode
    frames.add(new byte[] {(byte) 0x81, (byte) (0x80 | 127), 0, 0, 0, 1, 0, 0, 0, 0}); // huge
    frames.add(new byte[] {0x00, 0x11, 0x22, 0x33}); // random bytes
    return frames;
  }

  private static byte[] masked(int firstByte, byte[] payload) {
    byte[] mask = {0x12, 0x34, 0x56, 0x78};
    ByteArrayOutputStream frame = new ByteArrayOutputStream();
    frame.write(firstByte);
    frame.write(0x80 | payload.length);
    frame.write(mask, 0, mask.length);
    for (int index = 0; index < payload.length; index++) {
      frame.write(payload[index] ^ mask[index % mask.length]);
    }
    return frame.toByteArray();
  }

  private static NettyTransportServer newServer(TransportConfig config) {
    Authenticator authenticator =
        request ->
            ("Bearer " + TOKEN).equals(request.header("Authorization"))
                ? AuthenticationResult.authenticated(
                    new Identity(
                        "robustness-actor",
                        "Actor",
                        "cloudflare-access",
                        false,
                        Collections.<String>emptyList()))
                : AuthenticationResult.failed(AuthenticationFailure.INVALID);
    return new NettyTransportServer(
        config,
        request -> HttpResponse.json(200, "{}"),
        new WebSocketListener() {
          @Override
          public void onOpen(WebSocketSession session) {}

          @Override
          public void onText(WebSocketSession session, String text) {}

          @Override
          public void onClose(WebSocketSession session) {}
        },
        new DefaultTransportPolicy(config),
        new NoopLogger(),
        authenticator,
        TransportMessages.of(Locale.ENGLISH),
        RbacTestSupport.permitAll());
  }

  private static io.github.woxlo1.deploymc.transport.HttpBindConfig bind() {
    return HttpBindConfig.of("127.0.0.1", 0, false);
  }

  private static Socket openUpgrade(int port) throws IOException {
    Socket socket = new Socket("127.0.0.1", port);
    socket.setSoTimeout((int) TIMEOUT_MILLIS);
    writeUpgrade(socket, port);
    String headers = readHeaders(socket.getInputStream());
    assertTrue(headers.startsWith("HTTP/1.1 101"), headers);
    return socket;
  }

  private static Socket openUpgradeEventually(int port) throws Exception {
    long deadline = System.nanoTime() + TIMEOUT_MILLIS * 1_000_000L;
    String headers = "";
    while (System.nanoTime() < deadline) {
      Socket socket = new Socket("127.0.0.1", port);
      socket.setSoTimeout((int) TIMEOUT_MILLIS);
      writeUpgrade(socket, port);
      headers = readHeaders(socket.getInputStream());
      if (headers.startsWith("HTTP/1.1 101")) {
        return socket;
      }
      socket.close();
      Thread.sleep(20L);
    }
    throw new AssertionError("WebSocket upgrade did not recover: " + headers);
  }

  private static void writeUpgrade(Socket socket, int port) throws IOException {
    OutputStream output = socket.getOutputStream();
    output.write(
        ("GET /api/v1/ws HTTP/1.1\r\n"
                + "Host: 127.0.0.1\r\n"
                + "Origin: http://127.0.0.1:"
                + port
                + "\r\n"
                + "Upgrade: websocket\r\n"
                + "Connection: Upgrade\r\n"
                + "Sec-WebSocket-Key: "
                + WS_KEY
                + "\r\n"
                + "Sec-WebSocket-Version: 13\r\n"
                + "Authorization: Bearer "
                + TOKEN
                + "\r\n\r\n")
            .getBytes(StandardCharsets.US_ASCII));
    output.flush();
  }

  private static String health(int port) throws IOException {
    try (Socket socket = new Socket("127.0.0.1", port)) {
      socket.setSoTimeout((int) TIMEOUT_MILLIS);
      OutputStream output = socket.getOutputStream();
      output.write(
          ("GET /healthz HTTP/1.1\r\nHost: 127.0.0.1\r\nAuthorization: Bearer "
                  + TOKEN
                  + "\r\n\r\n")
              .getBytes(StandardCharsets.US_ASCII));
      output.flush();
      return readHeaders(socket.getInputStream());
    }
  }

  private static String readHeaders(InputStream input) throws IOException {
    ByteArrayOutputStream collected = new ByteArrayOutputStream();
    while (!collected.toString("ISO-8859-1").contains("\r\n\r\n")) {
      int value = input.read();
      if (value < 0) {
        break;
      }
      collected.write(value);
    }
    return new String(collected.toByteArray(), StandardCharsets.ISO_8859_1);
  }

  private static final class NoopLogger implements RequestLogger {
    @Override
    public void started(String address) {}

    @Override
    public void stopped() {}

    @Override
    public void nonLoopbackWarning(String address) {}

    @Override
    public void log(RequestLogEntry entry) {}

    @Override
    public void rejected(String requestId, String reason) {}

    @Override
    public void websocketRejected(String remoteAddress, String reason) {}

    @Override
    public void websocketOpened(String connectionId, String remoteAddress) {}

    @Override
    public void websocketClosed(String connectionId) {}

    @Override
    public void websocketQueueFull(String connectionId) {}
  }
}
