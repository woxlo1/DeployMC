package io.github.woxlo1.deploymc.transport;

import io.github.woxlo1.deploymc.core.rbac.RbacEvaluator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Bounded in-memory `deployment.state` publisher. Server remains authoritative; unknown not
 * replayed.
 *
 * <p>Every accepted send uses the AsyncAPI event envelope and a per-connection sequence number that
 * increases by one. Failed sends are dropped, never converted to success.
 */
public final class DeploymentEventPublisher {

  public static final String PERMISSION_DEPLOYMENTS_READ = "deployments.read";
  public static final int MAX_SESSIONS = 1000;

  private final List<WebSocketSession> sessions = new ArrayList<WebSocketSession>();
  private final RbacEvaluator rbac;
  private final ConcurrentMap<String, Integer> sequences = new ConcurrentHashMap<String, Integer>();
  private final AtomicLong messageCounter = new AtomicLong(0L);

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
      sequences.remove(session.id());
    }
  }

  /** Returns number of accepted sends. Failed sends are dropped, not converted to success. */
  public synchronized int publish(DeploymentEvent event) {
    Objects.requireNonNull(event, "event");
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
      String messageId =
          String.format(Locale.ROOT, "evt-%08d", Long.valueOf(messageCounter.incrementAndGet()));
      if (session.sendText(
          event.toEnvelopeJson(messageId, nextSequence(session.id()), event.at()))) {
        accepted++;
      }
    }
    return accepted;
  }

  private int nextSequence(String sessionId) {
    Integer previous = sequences.get(sessionId);
    int next = previous == null ? 0 : previous.intValue();
    sequences.put(sessionId, Integer.valueOf(next + 1));
    return next;
  }
}
