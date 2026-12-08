package io.github.woxlo1.deploymc.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.auth.AuthContext;
import io.github.woxlo1.deploymc.core.auth.Identity;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** Server-free regression tests for the envelope-wrapped deployment state publisher. */
class DeploymentWebSocketListenerTest {

  private final DeploymentEventPublisher publisher =
      new DeploymentEventPublisher(RbacTestSupport.permitAll());
  private final DeploymentWebSocketListener listener = new DeploymentWebSocketListener(publisher);
  private final FakeSession session = new FakeSession();

  @Test
  void publishesEnvelopeWrappedEventsWithPerSessionSequence() {
    listener.onOpen(session);

    int accepted =
        publisher.publish(
            new DeploymentEvent(
                "dep-1",
                "CREATED",
                "UPLOADING",
                "start-upload",
                Instant.parse("2026-12-07T10:00:00Z")));
    assertEquals(1, accepted);
    assertEquals(1, session.sent().size());
    String first = session.sent().get(0);
    assertTrue(first.contains("\"id\":\"evt-00000001\""), first);
    assertTrue(first.contains("\"type\":\"deployment.state\""), first);
    assertTrue(first.contains("\"sequence\":0"), first);
    assertTrue(first.contains("\"protocolVersion\":\"1\""), first);
    assertTrue(
        first.contains("\"payload\":{\"deploymentId\":\"dep-1\",\"from\":\"CREATED\""), first);

    int second =
        publisher.publish(
            new DeploymentEvent(
                "dep-1",
                "UPLOADING",
                "VALIDATING",
                "artifacts-committed",
                Instant.parse("2026-12-07T10:00:05Z")));
    assertEquals(1, second);
    assertEquals(2, session.sent().size());
    assertTrue(session.sent().get(1).contains("\"sequence\":1"), session.sent().get(1));
  }

  @Test
  void sequencesRestartForEachSession() {
    listener.onOpen(session);
    publisher.publish(
        new DeploymentEvent(
            "dep-2",
            "CREATED",
            "UPLOADING",
            "start-upload",
            Instant.parse("2026-12-07T10:01:00Z")));
    assertTrue(session.sent().get(0).contains("\"sequence\":0"));

    DeploymentWebSocketListener otherListener = new DeploymentWebSocketListener(publisher);
    FakeSession otherSession = new FakeSession();
    otherListener.onOpen(otherSession);
    publisher.publish(
        new DeploymentEvent(
            "dep-2",
            "UPLOADING",
            "VALIDATING",
            "artifacts-committed",
            Instant.parse("2026-12-07T10:01:05Z")));
    assertTrue(otherSession.sent().get(0).contains("\"sequence\":0"), otherSession.sent().get(0));
  }

  @Test
  void closeUnsubscribesAndStopsDelivery() {
    listener.onOpen(session);
    publisher.publish(
        new DeploymentEvent(
            "dep-3",
            "CREATED",
            "UPLOADING",
            "start-upload",
            Instant.parse("2026-12-07T10:02:00Z")));
    assertEquals(1, session.sent().size());
    listener.onClose(session);
    int accepted =
        publisher.publish(
            new DeploymentEvent(
                "dep-3",
                "UPLOADING",
                "VALIDATING",
                "artifacts-committed",
                Instant.parse("2026-12-07T10:02:05Z")));
    assertEquals(0, accepted);
    assertEquals(1, session.sent().size());
  }

  @Test
  void subscribeControlDeliversDeploymentEvents() {
    listener.onOpen(session);
    listener.onText(
        session,
        "{\"type\":\"subscribe\",\"id\":\"01J00000000000000000000001\",\"channels\":[\"deployments\"]}");
    int accepted =
        publisher.publish(
            new DeploymentEvent(
                "dep-4",
                "CREATED",
                "UPLOADING",
                "start-upload",
                Instant.parse("2026-12-07T10:03:00Z")));
    assertEquals(1, accepted);
    assertTrue(session.sent().get(0).contains("\"sequence\":0"));

    listener.onText(
        session,
        "{\"type\":\"unsubscribe\",\"id\":\"01J00000000000000000000002\",\"channels\":[\"deployments\"]}");
    int afterUnsubscribe =
        publisher.publish(
            new DeploymentEvent(
                "dep-4",
                "UPLOADING",
                "VALIDATING",
                "artifacts-committed",
                Instant.parse("2026-12-07T10:03:05Z")));
    assertEquals(0, afterUnsubscribe);
  }

  @Test
  void malformedControlFramesAreIgnored() {
    listener.onOpen(session);
    listener.onText(session, "not-json");
    int accepted =
        publisher.publish(
            new DeploymentEvent(
                "dep-5",
                "CREATED",
                "UPLOADING",
                "start-upload",
                Instant.parse("2026-12-07T10:04:00Z")));
    assertEquals(1, accepted);
  }

  private static final class FakeSession implements WebSocketSession {
    private static final AtomicInteger COUNTER = new AtomicInteger();
    private final String id = "ws-fake-" + COUNTER.incrementAndGet();
    private final AuthContext context =
        AuthContext.authenticated(
            "req_websocket_01",
            new Identity("identity-1", "Owner", "token", false, Collections.<String>emptyList()));
    private boolean closed;
    private final List<String> sent = new CopyOnWriteArrayList<String>();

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
      this.closed = true;
    }

    List<String> sent() {
      return sent;
    }
  }
}
