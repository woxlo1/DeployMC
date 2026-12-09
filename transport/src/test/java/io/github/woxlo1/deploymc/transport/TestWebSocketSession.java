package io.github.woxlo1.deploymc.transport;

import io.github.woxlo1.deploymc.core.auth.AuthContext;
import io.github.woxlo1.deploymc.core.auth.Identity;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/** Server-free WebSocket session double shared by console channel tests. */
final class TestWebSocketSession implements WebSocketSession {

  private static final AtomicInteger COUNTER = new AtomicInteger();

  private final String id = "ws-test-" + COUNTER.incrementAndGet();
  private final AuthContext context;
  private final List<String> sent = new CopyOnWriteArrayList<String>();
  private volatile boolean closed;

  TestWebSocketSession() {
    this("session");
  }

  TestWebSocketSession(String method) {
    this.context =
        AuthContext.authenticated(
            "req_websocket_01",
            new Identity("identity-1", "Owner", method, false, Collections.<String>emptyList()));
  }

  @Override
  public String id() {
    return id;
  }

  @Override
  public String remoteAddress() {
    return "127.0.0.1";
  }

  @Override
  public AuthContext context() {
    return context;
  }

  @Override
  public boolean sendText(String text) {
    sent.add(text);
    return true;
  }

  @Override
  public void close() {
    closed = true;
  }

  List<String> sent() {
    return sent;
  }

  boolean closed() {
    return closed;
  }
}
