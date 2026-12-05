package io.github.woxlo1.deploymc.transport;

import io.github.woxlo1.deploymc.core.rbac.RbacEvaluator;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Bounded in-memory `deployment.state` publisher. Server remains authoritative; unknown not
 * replayed.
 */
public final class DeploymentEventPublisher {

  public static final String PERMISSION_DEPLOYMENTS_READ = "deployments.read";
  public static final int MAX_SESSIONS = 1000;

  private final List<WebSocketSession> sessions = new ArrayList<WebSocketSession>();
  private final RbacEvaluator rbac;

  public DeploymentEventPublisher(RbacEvaluator rbac) {
    this.rbac = Objects.requireNonNull(rbac, "rbac");
  }

  public synchronized boolean subscribe(WebSocketSession session) {
    Objects.requireNonNull(session, "session");
    if (session.context() == null || session.context().identity() == null) {
      return false;
    }
    if (!rbac.authorize(session.context().identity(), PERMISSION_DEPLOYMENTS_READ, null)
        .allowed()) {
      return false;
    }
    if (sessions.size() >= MAX_SESSIONS) {
      return false;
    }
    if (!sessions.contains(session)) {
      sessions.add(session);
    }
    return true;
  }

  public synchronized void unsubscribe(WebSocketSession session) {
    if (session != null) {
      sessions.remove(session);
    }
  }

  /** Returns number of accepted sends. Failed sends are dropped, not converted to success. */
  public synchronized int publish(DeploymentEvent event) {
    Objects.requireNonNull(event, "event");
    String json = event.toJson();
    int accepted = 0;
    List<WebSocketSession> snapshot = new ArrayList<WebSocketSession>(sessions);
    for (WebSocketSession session : snapshot) {
      if (session == null || session.context() == null || session.context().identity() == null) {
        continue;
      }
      if (!rbac.authorize(session.context().identity(), PERMISSION_DEPLOYMENTS_READ, null)
          .allowed()) {
        continue;
      }
      if (session.sendText(json)) {
        accepted++;
      }
    }
    return accepted;
  }
}
