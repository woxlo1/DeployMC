package io.github.woxlo1.deploymc.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.audit.AuditJson;
import io.github.woxlo1.deploymc.core.console.CommandConfirmationStore;
import io.github.woxlo1.deploymc.core.console.CommandPolicy;
import io.github.woxlo1.deploymc.core.console.CommandRateLimiter;
import io.github.woxlo1.deploymc.core.console.ConsoleCommandService;
import io.github.woxlo1.deploymc.core.console.LogRingBuffer;
import io.github.woxlo1.deploymc.core.log.CapturedLogRecord;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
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

  @Test
  void consoleCommandRunsThroughTheServiceAndReturnsAResult() {
    ConsoleEventPublisher publisher = publisher(RbacTestSupport.permitAll());
    final List<String> dispatched = new ArrayList<String>();
    ConsoleWebSocketListener listener =
        new ConsoleWebSocketListener(
            publisher, commandService(dispatched), RbacTestSupport.permitAll());
    TestWebSocketSession session = new TestWebSocketSession();

    listener.onText(
        session, commandFrame("say hi", null));

    assertEquals(Collections.singletonList("say hi"), dispatched);
    assertEquals(1, session.sent().size());
    assertTrue(session.sent().get(0).contains("\"type\":\"console.command.result\""));
    assertTrue(session.sent().get(0).contains("\"requestId\":\"cmd-00000001\""));
    assertTrue(session.sent().get(0).contains("\"status\":\"EXECUTED\""));
  }

  @Test
  void consoleCommandIsDeniedWithoutTheCommandPermission() {
    ConsoleEventPublisher publisher = publisher(RbacTestSupport.permitAll());
    final List<String> dispatched = new ArrayList<String>();
    ConsoleWebSocketListener listener =
        new ConsoleWebSocketListener(
            publisher, commandService(dispatched), RbacTestSupport.denyAll());
    TestWebSocketSession session = new TestWebSocketSession();

    listener.onText(session, commandFrame("say hi", null));

    assertTrue(dispatched.isEmpty());
    assertEquals(1, session.sent().size());
    assertTrue(session.sent().get(0).contains("\"status\":\"DENIED\""));
  }

  @Test
  void consoleCommandConfirmationTokenIsRoundTripped() throws Exception {
    ConsoleEventPublisher publisher = publisher(RbacTestSupport.permitAll());
    final List<String> dispatched = new ArrayList<String>();
    ConsoleCommandService commands =
        new ConsoleCommandService(
            CommandPolicy.of(
                Collections.singletonList("*"),
                null,
                Collections.singletonList("whitelist *")),
            new CommandRateLimiter(100, 10, CLOCK),
            new CommandConfirmationStore(CLOCK, new java.security.SecureRandom()),
            command -> {
              dispatched.add(command);
              return ConsoleCommandService.CommandDispatch.EXECUTED;
            },
            (identity, command, outcome) -> {});
    ConsoleWebSocketListener listener =
        new ConsoleWebSocketListener(publisher, commands, RbacTestSupport.permitAll());
    TestWebSocketSession session = new TestWebSocketSession();

    listener.onText(session, commandFrame("whitelist add Steve", null));
    Map<String, Object> required = AuditJson.parseObject(session.sent().get(0));
    Map<String, Object> requiredPayload = payload(required);
    assertEquals("CONFIRMATION_REQUIRED", requiredPayload.get("status"));
    String token = (String) requiredPayload.get("confirmationToken");
    assertNotNull(token);

    listener.onText(session, commandFrame("whitelist add Steve", token));
    assertEquals(
        "EXECUTED", payload(AuditJson.parseObject(session.sent().get(1))).get("status"));
    assertEquals(Collections.singletonList("whitelist add Steve"), dispatched);
  }

  private static ConsoleCommandService commandService(final List<String> dispatched) {
    return new ConsoleCommandService(
        CommandPolicy.of(Collections.singletonList("*"), null, null),
        new CommandRateLimiter(100, 10, CLOCK),
        new CommandConfirmationStore(CLOCK, new java.security.SecureRandom()),
        command -> {
          dispatched.add(command);
          return ConsoleCommandService.CommandDispatch.EXECUTED;
        },
        (identity, command, outcome) -> {});
  }

  private static String commandFrame(String command, String confirmation) {
    return "{\"type\":\"console.command\",\"id\":\"cmd-00000001\",\"command\":\""
        + command.replace("\"", "\\\"")
        + "\""
        + (confirmation == null ? "" : ",\"confirmation\":\"" + confirmation + "\"")
        + "}";
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> payload(Map<String, Object> envelope) {
    return (Map<String, Object>) envelope.get("payload");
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
