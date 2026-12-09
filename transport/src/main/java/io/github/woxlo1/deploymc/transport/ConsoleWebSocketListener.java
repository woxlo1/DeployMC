package io.github.woxlo1.deploymc.transport;

import io.github.woxlo1.deploymc.core.audit.AuditJson;
import io.github.woxlo1.deploymc.core.console.LogFilter;
import io.github.woxlo1.deploymc.core.console.LogFilterException;
import io.github.woxlo1.deploymc.core.console.LogFilterParser;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Transport WebSocket listener for the {@code console} event channel. Subscriptions are explicit,
 * filters use the shared expression language under {@code filters.expression}, and malformed
 * control frames are ignored fail-closed.
 */
public final class ConsoleWebSocketListener implements WebSocketListener {

  private final ConsoleEventPublisher publisher;

  public ConsoleWebSocketListener(ConsoleEventPublisher publisher) {
    this.publisher = Objects.requireNonNull(publisher, "publisher");
  }

  @Override
  public void onOpen(WebSocketSession session) {
    // Console delivery is opt-in; the client must subscribe explicitly.
  }

  @Override
  public void onText(WebSocketSession session, String text) {
    if (session == null || text == null) {
      return;
    }
    Map<String, Object> control;
    try {
      control = AuditJson.parseObject(text);
    } catch (RuntimeException failure) {
      return;
    }
    Object type = control.get("type");
    if ("ping".equals(type)) {
      publisher.pong(session);
      return;
    }
    if (!"subscribe".equals(type) && !"unsubscribe".equals(type)) {
      return;
    }
    Object channelsValue = control.get("channels");
    if (!(channelsValue instanceof List)) {
      return;
    }
    boolean wantsConsole = false;
    for (Object channel : (List<?>) channelsValue) {
      if ("console".equals(channel)) {
        wantsConsole = true;
      }
    }
    if (!wantsConsole) {
      return;
    }
    if ("unsubscribe".equals(type)) {
      publisher.unsubscribe(session);
      return;
    }
    LogFilter filter = null;
    Object filtersValue = control.get("filters");
    if (filtersValue != null) {
      if (!(filtersValue instanceof Map)) {
        return;
      }
      Object expression = ((Map<?, ?>) filtersValue).get("expression");
      if (expression != null) {
        if (!(expression instanceof String)) {
          return;
        }
        try {
          filter = LogFilterParser.parse((String) expression);
        } catch (LogFilterException invalid) {
          // Fail closed: an invalid filter never widens into an unfiltered subscription.
          return;
        }
      }
    }
    if (!publisher.subscribe(session, filter)) {
      session.close();
    }
  }

  @Override
  public void onClose(WebSocketSession session) {
    publisher.unsubscribe(session);
  }

  @Override
  public boolean onPermissionRevoked(WebSocketSession session) {
    publisher.unsubscribe(session);
    return false;
  }
}
