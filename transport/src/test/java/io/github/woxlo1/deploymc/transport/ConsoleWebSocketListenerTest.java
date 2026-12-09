package io.github.woxlo1.deploymc.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.console.LogRingBuffer;
import io.github.woxlo1.deploymc.core.log.CapturedLogRecord;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class ConsoleWebSocketListenerTest {

  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-09T00:00:00Z"), ZoneOffset.UTC);

  @Test
  void subscribeWithFilterDeliversOnlyMatchingLines() throws Exception {
    ConsoleEventPublisher publisher = publisher(RbacTestSupport.permitAll());
    ConsoleWebSocketListener listener = new ConsoleWebSocketListener(publisher);
    TestWebSocketSession session = new TestWebSocketSession();

    listener.onText(session, subscribe("level>=WARN"));
    publisher.accept(record("INFO", "ignored"));
    publisher.accept(record("ERROR", "kept"));

    assertEquals(1, session.sent().size());
    assertTrue(session.sent().get(0).contains("\"type\":\"console.line\""));
    assertTrue(session.sent().get(0).contains("\"message\":\"kept\""));
    assertTrue(session.sent().get(0).contains("\"sequence\":0"));

    listener.onText(
        session,
        "{\"type\":\"unsubscribe\",\"id\":\"01J00000000000000000000002\",\"channels\":[\"console\"]}");
    publisher.accept(record("ERROR", "after"));
    assertEquals(1, session.sent().size());
  }

  @Test
  void subscribeBackfillsBufferedMatchingLinesFirst() throws Exception {
    ConsoleEventPublisher publisher = publisher(RbacTestSupport.permitAll());
    ConsoleWebSocketListener listener = new ConsoleWebSocketListener(publisher);
    publisher.accept(record("WARN", "buffered"));
    TestWebSocketSession session = new TestWebSocketSession();

    listener.onText(session, subscribe("level>=WARN"));

    assertEquals(1, session.sent().size());
    assertTrue(session.sent().get(0).contains("\"message\":\"buffered\""));
    assertTrue(session.sent().get(0).contains("\"sequence\":0"));
  }

  @Test
  void pingAnswersOnlyForSubscribedSessions() throws Exception {
    ConsoleEventPublisher publisher = publisher(RbacTestSupport.permitAll());
    ConsoleWebSocketListener listener = new ConsoleWebSocketListener(publisher);
    TestWebSocketSession session = new TestWebSocketSession();

    listener.onText(session, "{\"type\":\"ping\"}");
    assertEquals(0, session.sent().size());

    listener.onText(session, subscribe(null));
    listener.onText(session, "{\"type\":\"ping\"}");
    assertEquals(1, session.sent().size());
    assertTrue(session.sent().get(0).contains("\"type\":\"server.notice\""));
    assertTrue(session.sent().get(0).contains("\"notice\":\"pong\""));
  }

  @Test
  void malformedFramesAndInvalidFiltersNeverSubscribe() throws Exception {
    ConsoleEventPublisher publisher = publisher(RbacTestSupport.permitAll());
    ConsoleWebSocketListener listener = new ConsoleWebSocketListener(publisher);
    TestWebSocketSession session = new TestWebSocketSession();

    listener.onText(session, "not-json");
    listener.onText(session, "{\"type\":\"subscribe\",\"channels\":\"console\"}");
    listener.onText(session, subscribe("owner:admin"));
    listener.onText(
        session, "{\"type\":\"subscribe\",\"channels\":[\"console\"],\"filters\":\"level>=WARN\"}");
    publisher.accept(record("ERROR", "never"));

    assertEquals(0, session.sent().size());
  }

  @Test
  void rbacDeniedSubscriptionClosesTheSession() throws Exception {
    ConsoleEventPublisher publisher = publisher(RbacTestSupport.denyAll());
    ConsoleWebSocketListener listener = new ConsoleWebSocketListener(publisher);
    TestWebSocketSession session = new TestWebSocketSession();

    listener.onText(session, subscribe(null));

    assertTrue(session.closed());
    assertEquals(0, session.sent().size());
  }

  @Test
  void sharedSequenceIsUsedAcrossChannels() {
    WebSocketSessionSequences sequences = new WebSocketSessionSequences();
    ConsoleEventPublisher console =
        new ConsoleEventPublisher(
            RbacTestSupport.permitAll(), new LogRingBuffer(), sequences, CLOCK);
    DeploymentEventPublisher deployments =
        new DeploymentEventPublisher(RbacTestSupport.permitAll(), sequences);
    TestWebSocketSession session = new TestWebSocketSession();
    assertTrue(console.subscribe(session, null));
    assertTrue(deployments.subscribe(session));

    deployments.publish(
        new DeploymentEvent(
            "dep-1", "CREATED", "UPLOADING", "deploy.start-upload", CLOCK.instant()));
    console.accept(record("ERROR", "boom"));

    assertEquals(2, session.sent().size());
    assertTrue(session.sent().get(0).contains("\"sequence\":0"));
    assertTrue(session.sent().get(1).contains("\"sequence\":1"));

    deployments.unsubscribe(session);
    console.accept(record("ERROR", "again"));
    assertTrue(session.sent().get(2).contains("\"sequence\":2"));
  }

  private static ConsoleEventPublisher publisher(
      io.github.woxlo1.deploymc.core.rbac.RbacEvaluator rbac) {
    return new ConsoleEventPublisher(
        rbac, new LogRingBuffer(), new WebSocketSessionSequences(), CLOCK);
  }

  private static String subscribe(String expression) {
    String filters =
        expression == null
            ? ""
            : ",\"filters\":{\"expression\":\"" + expression.replace("\"", "\\\"") + "\"}";
    return "{\"type\":\"subscribe\",\"id\":\"01J00000000000000000000001\",\"channels\":[\"console\"]"
        + filters
        + "}";
  }

  private static CapturedLogRecord record(String level, String message) {
    return CapturedLogRecord.of(
        1000L, level, "logger", "thread", message, "", Collections.emptyList());
  }
}
