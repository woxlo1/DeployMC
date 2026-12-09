package io.github.woxlo1.deploymc.transport;

import io.github.woxlo1.deploymc.core.audit.AuditJson;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Transport WebSocket listener for the `deployments` event channel. Subscribes a session when the
 * client requests the channel, unsubscribes on close, and ignores malformed or non-control frames
 * so that only authorized deployment state changes are delivered.
 */
public final class DeploymentWebSocketListener implements WebSocketListener {

  private final DeploymentEventPublisher publisher;

  public DeploymentWebSocketListener(DeploymentEventPublisher publisher) {
    this.publisher = Objects.requireNonNull(publisher, "publisher");
  }

  @Override
  public void onOpen(WebSocketSession session) {
    if (session == null) {
      return;
    }
    if (!publisher.subscribe(session)) {
      session.close();
    }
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
      // Fail closed: malformed control frames are ignored, never treated as commands.
      return;
    }
    Object type = control.get("type");
    if (!"subscribe".equals(type) && !"unsubscribe".equals(type)) {
      return;
    }
    Object channelsValue = control.get("channels");
    if (!(channelsValue instanceof List)) {
      return;
    }
    boolean wantsDeployments = false;
    for (Object channel : (List<?>) channelsValue) {
      if ("deployments".equals(channel)) {
        wantsDeployments = true;
      }
    }
    if ("subscribe".equals(type)) {
      if (wantsDeployments) {
        publisher.subscribe(session);
      }
      return;
    }
    if (wantsDeployments) {
      publisher.unsubscribe(session);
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
