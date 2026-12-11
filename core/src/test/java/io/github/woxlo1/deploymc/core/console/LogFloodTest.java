package io.github.woxlo1.deploymc.core.console;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.log.CapturedLogRecord;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * WP-6.6 log-flood smoke test: a fast producer must stay within the buffer caps and remain
 * queryable. The elapsed-time bound is a generous smoke bound, not a benchmark.
 */
class LogFloodTest {

  private static final int FLOOD = 50_000;
  private static final long SMOKE_BOUND_MILLIS = 60_000L;

  @Test
  void floodStaysWithinCapsAndRemainsQueryable() throws Exception {
    LogRingBuffer buffer = new LogRingBuffer();
    String padding = repeat('p', 200);
    long started = System.nanoTime();
    for (int index = 0; index < FLOOD; index++) {
      buffer.add(record(index, "flood line " + index + " " + padding));
    }
    long elapsedMillis = (System.nanoTime() - started) / 1_000_000L;

    assertEquals(LogRingBuffer.DEFAULT_MAX_RECORDS, buffer.size());
    assertTrue(buffer.bytes() <= LogRingBuffer.DEFAULT_MAX_BYTES);
    assertEquals((long) FLOOD - LogRingBuffer.DEFAULT_MAX_RECORDS, buffer.dropped());
    assertEquals((long) FLOOD, buffer.newestSequence());
    assertTrue(
        elapsedMillis < SMOKE_BOUND_MILLIS,
        "flood took " + elapsedMillis + " ms (smoke bound " + SMOKE_BOUND_MILLIS + " ms)");

    LogFilter filter = LogFilterParser.parse("level>=INFO AND text~\"flood line 49999\"");
    List<CapturedLogRecord> matched =
        buffer
            .query(LogQuery.builder().filter(filter).limit(10).now(java.time.Instant.now()).build())
            .records();
    assertEquals(1, matched.size());
    assertEquals(49_999L, matched.get(0).timestampMillis());
  }

  @Test
  void floodWithManyLevelsKeepsTheLevelIndexBounded() {
    LogRingBuffer buffer = new LogRingBuffer(1000, LogRingBuffer.DEFAULT_MAX_BYTES);
    String[] levels = {"TRACE", "DEBUG", "INFO", "WARN", "ERROR", "FATAL"};
    for (int index = 0; index < FLOOD; index++) {
      buffer.add(record(index, "message", levels[index % levels.length]));
    }
    assertEquals(1000, buffer.size());
    for (String level : levels) {
      assertTrue(
          buffer
                  .query(
                      LogQuery.builder()
                          .level(io.github.woxlo1.deploymc.core.log.LogLevel.parse(level))
                          .build())
                  .records()
                  .size()
              <= 1000);
    }
  }

  private static CapturedLogRecord record(int index, String message) {
    return record(index, message, "INFO");
  }

  private static CapturedLogRecord record(int index, String message, String level) {
    return CapturedLogRecord.of(
        index, level, "flood.logger", "Server thread", message, "", Collections.emptyList());
  }

  private static String repeat(char character, int count) {
    StringBuilder text = new StringBuilder(count);
    for (int index = 0; index < count; index++) {
      text.append(character);
    }
    return text.toString();
  }
}
