package io.github.woxlo1.deploymc.core.log;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.spi.LoadedPlugin;
import io.github.woxlo1.deploymc.core.verification.LogAttribution;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class CapturedLogRecordTest {

  private static final LoadedPlugin EXAMPLE =
      new LoadedPlugin("ExamplePlugin", "1.0.0", "com.example.ExamplePlugin", true);

  @Test
  void boundsEveryFieldAndKeepsTheMarkerAtTheEnd() {
    StringBuilder huge = new StringBuilder();
    for (int index = 0; index < CapturedLogRecord.MAX_MESSAGE_CHARS + 100; index++) {
      huge.append('m');
    }
    StringBuilder hugeLogger = new StringBuilder();
    for (int index = 0; index < CapturedLogRecord.MAX_LOGGER_NAME_CHARS + 10; index++) {
      hugeLogger.append('l');
    }
    CapturedLogRecord record =
        CapturedLogRecord.of(
            1L,
            "INFO",
            hugeLogger.toString(),
            "thread",
            huge.toString(),
            huge.toString(),
            Collections.<LoadedPlugin>emptyList());

    assertEquals(CapturedLogRecord.MAX_MESSAGE_CHARS, record.message().length());
    assertTrue(record.message().endsWith("...[truncated]"));
    assertEquals(CapturedLogRecord.MAX_THROWABLE_CHARS, record.throwable().length());
    assertEquals(CapturedLogRecord.MAX_LOGGER_NAME_CHARS, record.loggerName().length());
    assertEquals(LogLevel.INFO, record.level());
  }

  @Test
  void truncationNeverSplitsASurrogatePair() {
    StringBuilder text = new StringBuilder();
    for (int index = 0; index < CapturedLogRecord.MAX_MESSAGE_CHARS - 1; index++) {
      text.append('a');
    }
    text.append('\uD83D');
    CapturedLogRecord record =
        CapturedLogRecord.of(1L, "INFO", "logger", "thread", text.toString(), "", null);
    assertTrue(record.message().length() <= CapturedLogRecord.MAX_MESSAGE_CHARS);
    char lastKept =
        record.message().charAt(record.message().length() - "...[truncated]".length() - 1);
    assertTrue(!Character.isHighSurrogate(lastKept));
  }

  @Test
  void normalizesKnownLevelsAndKeepsUnknownsUnknown() {
    assertEquals(LogLevel.WARN, LogLevel.parse("warning"));
    assertEquals(LogLevel.ERROR, LogLevel.parse("SEVERE"));
    assertEquals(LogLevel.UNKNOWN, LogLevel.parse("BANANA"));
    assertEquals(LogLevel.UNKNOWN, LogLevel.parse(null));
    assertEquals(
        LogLevel.UNKNOWN,
        CapturedLogRecord.of(1L, "BANANA", "logger", "thread", "message", "", null).level());
  }

  @Test
  void attributionIsHeuristicAndUnknownIsNeverUnattributed() {
    CapturedLogRecord matched =
        CapturedLogRecord.of(
            1L,
            "ERROR",
            "com.example.sub.Logger",
            "main",
            "boom",
            "",
            Collections.singletonList(EXAMPLE));
    assertEquals(LogAttribution.TARGET, matched.attribution());
    assertEquals("ExamplePlugin", matched.attributedPlugin());

    CapturedLogRecord other =
        CapturedLogRecord.of(
            1L,
            "INFO",
            "net.other.Logger",
            "main",
            "hello",
            "",
            Collections.singletonList(EXAMPLE));
    assertEquals(LogAttribution.OTHER, other.attribution());
    assertNull(other.attributedPlugin());

    CapturedLogRecord empty =
        CapturedLogRecord.of(
            1L, "INFO", "net.other.Logger", "main", "hello", "", Collections.emptyList());
    assertEquals(LogAttribution.UNATTRIBUTED, empty.attribution());

    CapturedLogRecord unknown =
        CapturedLogRecord.of(1L, "INFO", "net.other.Logger", "main", "hello", "", null);
    assertEquals(LogAttribution.UNKNOWN, unknown.attribution());
  }

  @Test
  void bracketedPluginNameIsAttributedAndConsoleLineIsPreserved() {
    CapturedLogRecord record =
        CapturedLogRecord.of(
            5L,
            "WARN",
            "some.logger",
            "Server thread",
            "[ExamplePlugin] save failed",
            "",
            Arrays.asList(EXAMPLE));
    assertEquals("ExamplePlugin", record.attributedPlugin());
    assertEquals(5L, record.toConsoleLine().timestampMillis());
    assertEquals("some.logger", record.toConsoleLine().loggerName());
    assertEquals("Server thread", record.toConsoleLine().threadName());
  }
}
