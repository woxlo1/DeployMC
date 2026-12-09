package io.github.woxlo1.deploymc.transport;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Fans one transport WebSocket connection out to several channel listeners. Each listener sees
 * every frame and ignores channels it does not own; a failing listener never breaks the others.
 */
public final class CompositeWebSocketListener implements WebSocketListener {

  private final List<WebSocketListener> listeners;

  public CompositeWebSocketListener(WebSocketListener... listeners) {
    this(Arrays.asList(listeners));
  }

  public CompositeWebSocketListener(List<WebSocketListener> listeners) {
    List<WebSocketListener> copy = new ArrayList<WebSocketListener>();
    if (listeners != null) {
      for (WebSocketListener listener : listeners) {
        if (listener != null) {
          copy.add(listener);
        }
      }
    }
    this.listeners = Collections.unmodifiableList(copy);
  }

  @Override
  public void onOpen(WebSocketSession session) {
    for (WebSocketListener listener : listeners) {
      try {
        listener.onOpen(session);
      } catch (RuntimeException ignored) {
        // One channel must not break the others.
      }
    }
  }

  @Override
  public void onText(WebSocketSession session, String text) {
    for (WebSocketListener listener : listeners) {
      try {
        listener.onText(session, text);
      } catch (RuntimeException ignored) {
        // One channel must not break the others.
      }
    }
  }

  @Override
  public void onClose(WebSocketSession session) {
    for (WebSocketListener listener : listeners) {
      try {
        listener.onClose(session);
      } catch (RuntimeException ignored) {
        // One channel must not break the others.
      }
    }
  }

  @Override
  public boolean onPermissionRevoked(WebSocketSession session) {
    boolean keep = false;
    for (WebSocketListener listener : listeners) {
      try {
        keep = listener.onPermissionRevoked(session) || keep;
      } catch (RuntimeException ignored) {
        // One channel must not break the others.
      }
    }
    return keep;
  }
}
