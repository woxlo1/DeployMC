package io.github.woxlo1.deploymc.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.audit.AuditJson;
import io.github.woxlo1.deploymc.core.log.CapturedLogRecord;
import java.time.Instant;
import java.util.Collections;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ConsoleEventTest {

  private static final Instant AT = Instant.parse("2026-12-09T00:00:00Z");

  @Test
  void lineIsBoundedToTheAsyncApiPayloadLimit() {
    StringBuilder huge = new StringBuilder();
    for (int index = 0; index < ConsoleEvent.MAX_MESSAGE_CHARS + 100; index++) {
      huge.append('m');
    }
    ConsoleEvent event =
        ConsoleEvent.line(
            CapturedLogRecord.of(
                1000L, "INFO", "logger", "thread", huge.toString(), "", Collections.emptyList()));
    assertTrue(event.truncated());
    assertEquals(ConsoleEvent.MAX_MESSAGE_CHARS, event.message().length());

    Map<String, Object> envelope =
        AuditJson.parseObject(event.toEnvelopeJson("evt-00000001", 3, AT));
    assertEquals("console.line", envelope.get("type"));
    assertEquals(Long.valueOf(3L), envelope.get("sequence"));
    assertEquals("1", envelope.get("protocolVersion"));
    assertEquals("2026-12-09T00:00:00Z", envelope.get("timestamp"));
    Map<String, Object> payload = object(envelope.get("payload"));
    assertEquals(Boolean.TRUE, payload.get("truncated"));
    assertEquals("INFO", payload.get("level"));
    assertEquals("logger", payload.get("loggerName"));
    assertEquals("thread", payload.get("threadName"));
  }

  @Test
  void lineIncludesTheThrowableTextInTheBoundedMessage() {
    ConsoleEvent event =
        ConsoleEvent.line(
            CapturedLogRecord.of(
                1000L,
                "ERROR",
                "logger",
                "thread",
                "boom",
                "java.lang.IllegalStateException: bad\n\tat Example.run(Example.java:1)",
                Collections.emptyList()));
    Map<String, Object> payload =
        object(AuditJson.parseObject(event.toEnvelopeJson("evt-00000001", 0, AT)).get("payload"));
    String message = (String) payload.get("message");
    assertTrue(message.contains("boom"));
    assertTrue(message.contains("java.lang.IllegalStateException: bad"));
    assertTrue(message.contains("Example.run"));
  }

  @Test
  void shortLineIsNotMarkedTruncated() {
    ConsoleEvent event =
        ConsoleEvent.line(
            CapturedLogRecord.of(
                1000L, "WARN", "logger", "thread", "short", "", Collections.emptyList()));
    Map<String, Object> payload =
        object(AuditJson.parseObject(event.toEnvelopeJson("evt-00000001", 0, AT)).get("payload"));
    assertEquals(Boolean.FALSE, payload.get("truncated"));
    assertEquals("short", payload.get("message"));
  }

  @Test
  void gapCarriesOnlyCountsAndSequenceNumbers() {
    assertThrows(IllegalArgumentException.class, () -> ConsoleEvent.gap(0, null));
    assertThrows(IllegalArgumentException.class, () -> ConsoleEvent.gap(2, -1));
    ConsoleEvent event = ConsoleEvent.gap(4, 7);
    Map<String, Object> payload =
        object(AuditJson.parseObject(event.toEnvelopeJson("evt-00000002", 1, AT)).get("payload"));
    assertEquals(Long.valueOf(4L), payload.get("dropped"));
    assertEquals(Long.valueOf(7L), payload.get("lastDeliveredSequence"));
  }

  @Test
  void pongIsAServerNotice() {
    ConsoleEvent event = ConsoleEvent.pong();
    Map<String, Object> envelope =
        AuditJson.parseObject(event.toEnvelopeJson("evt-00000003", 2, AT));
    assertEquals("server.notice", envelope.get("type"));
    assertEquals("pong", object(envelope.get("payload")).get("notice"));
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> object(Object value) {
    return (Map<String, Object>) value;
  }
}
