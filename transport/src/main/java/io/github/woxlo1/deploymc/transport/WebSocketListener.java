package io.github.woxlo1.deploymc.transport;

/** Application callback for WebSocket lifecycle and text frames. */
public interface WebSocketListener {

  void onOpen(WebSocketSession session);

  void onText(WebSocketSession session, String text);

  void onClose(WebSocketSession session);

  /**
   * Called when the transport re-authorization fails for this session. The listener removes the
   * affected subscriptions and returns true only when another authorized subscription still needs
   * the connection. The default closes the connection.
   */
  default boolean onPermissionRevoked(WebSocketSession session) {
    return false;
  }
}
