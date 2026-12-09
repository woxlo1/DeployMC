package io.github.woxlo1.deploymc.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class CompositeWebSocketListenerTest {

  @Test
  void fansOutAndKeepsTheConnectionWhenAnyListenerDoes() {
    final List<String> calls = new ArrayList<String>();
    WebSocketListener first = recording("first", true, calls);
    WebSocketListener failing =
        new WebSocketListener() {
          @Override
          public void onOpen(WebSocketSession session) {
            throw new IllegalStateException("broken channel");
          }

          @Override
          public void onText(WebSocketSession session, String text) {
            throw new IllegalStateException("broken channel");
          }

          @Override
          public void onClose(WebSocketSession session) {
            throw new IllegalStateException("broken channel");
          }

          @Override
          public boolean onPermissionRevoked(WebSocketSession session) {
            throw new IllegalStateException("broken channel");
          }
        };
    WebSocketListener second = recording("second", false, calls);
    CompositeWebSocketListener composite = new CompositeWebSocketListener(first, failing, second);
    TestWebSocketSession session = new TestWebSocketSession();

    composite.onOpen(session);
    composite.onText(session, "text");
    assertTrue(composite.onPermissionRevoked(session));
    composite.onClose(session);

    assertEquals(
        Arrays.asList(
            "first:open",
            "second:open",
            "first:text",
            "second:text",
            "first:revoked",
            "second:revoked",
            "first:close",
            "second:close"),
        calls);
  }

  @Test
  void returnsFalseWhenNoListenerKeepsTheConnection() {
    CompositeWebSocketListener composite =
        new CompositeWebSocketListener(
            recording("first", false, new ArrayList<String>()),
            recording("second", false, new ArrayList<String>()));
    assertFalse(composite.onPermissionRevoked(new TestWebSocketSession()));
  }

  private static WebSocketListener recording(
      final String name, final boolean keep, final List<String> calls) {
    return new WebSocketListener() {
      @Override
      public void onOpen(WebSocketSession session) {
        calls.add(name + ":open");
      }

      @Override
      public void onText(WebSocketSession session, String text) {
        calls.add(name + ":text");
      }

      @Override
      public void onClose(WebSocketSession session) {
        calls.add(name + ":close");
      }

      @Override
      public boolean onPermissionRevoked(WebSocketSession session) {
        calls.add(name + ":revoked");
        return keep;
      }
    };
  }
}
