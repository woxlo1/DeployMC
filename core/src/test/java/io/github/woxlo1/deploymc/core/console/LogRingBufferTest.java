package io.github.woxlo1.deploymc.core.console;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.log.CapturedLogRecord;
import io.github.woxlo1.deploymc.core.log.LogLevel;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import org.junit.jupiter.api.Test;

class LogRingBufferTest {

  private static final Instant NOW = Instant.parse("2026-12-09T00:00:00Z");

  @Test
  void dropsOldestRecordsAtTheRecordCap() {
    LogRingBuffer buffer = new LogRingBuffer(3, LogRingBuffer.DEFAULT_MAX_BYTES);
    for (int index = 1; index <= 5; index++) {
      buffer.add(record(index, "INFO", "m" + index));
    }
    assertEquals(3, buffer.size());
    assertEquals(2L, buffer.dropped());
    assertEquals(3L, buffer.oldestSequence());
    assertEquals(5L, buffer.newestSequence());
    List<CapturedLogRecord> snapshot = buffer.snapshot();
    assertEquals(3, snapshot.size());
    assertEquals("m3", snapshot.get(0).message());
    assertEquals("m5", snapshot.get(2).message());
  }

  @Test
  void dropsOldestRecordsAtTheByteCap() {
    LogRingBuffer buffer = new LogRingBuffer(100, 600L);
    for (int index = 1; index <= 5; index++) {
      buffer.add(record(index, "INFO", "message-" + index));
    }
    assertTrue(buffer.bytes() <= 600L);
    assertTrue(buffer.size() < 5);
    assertTrue(buffer.dropped() > 0L);
  }

  @Test
  void keepsOneOversizedRecordQueryable() {
    LogRingBuffer buffer = new LogRingBuffer(10, 1L);
    buffer.add(record(1, "INFO", "alone"));
    assertEquals(1, buffer.size());
    assertEquals(1, buffer.query(LogQuery.builder().build()).records().size());
  }

  @Test
  void queriesByLevelTimeFilterPagingAndLimit() throws Exception {
    LogRingBuffer buffer = new LogRingBuffer();
    long alpha = buffer.add(record(1000, "INFO", "alpha"));
    long boomWarn = buffer.add(record(2000, "WARN", "boom"));
    buffer.add(record(3000, "ERROR", "boom"));
    buffer.add(record(4000, "WARN", "other"));

    assertEquals(2, buffer.query(LogQuery.builder().level(LogLevel.WARN).build()).records().size());
    assertEquals(
        2,
        buffer
            .query(LogQuery.builder().sinceMillis(1500).untilMillis(3500).build())
            .records()
            .size());
    LogFilter filter = LogFilterParser.parse("level>=WARN AND text~\"boom\"");
    List<CapturedLogRecord> filtered =
        buffer.query(LogQuery.builder().filter(filter).now(NOW).build()).records();
    assertEquals(2, filtered.size());
    assertEquals("boom", filtered.get(0).message());

    List<CapturedLogRecord> page =
        buffer.query(LogQuery.builder().afterSequence(boomWarn).build()).records();
    assertEquals(2, page.size());
    assertEquals("boom", page.get(0).message());
    assertEquals(3000L, page.get(0).timestampMillis());

    LogQueryResult limited = buffer.query(LogQuery.builder().limit(1).build());
    assertEquals(1, limited.records().size());
    assertTrue(limited.truncated());
    assertFalse(buffer.query(LogQuery.builder().build()).truncated());

    LogQueryResult fromStart = buffer.query(LogQuery.builder().afterSequence(alpha).build());
    assertEquals(3, fromStart.records().size());
  }

  @Test
  void evictionRemovesIndexEntriesAndReportsGaps() {
    LogRingBuffer buffer = new LogRingBuffer(2, LogRingBuffer.DEFAULT_MAX_BYTES);
    buffer.add(record(1, "ERROR", "evicted"));
    buffer.add(record(2, "INFO", "kept-1"));
    buffer.add(record(3, "INFO", "kept-2"));

    assertEquals(
        0, buffer.query(LogQuery.builder().level(LogLevel.ERROR).build()).records().size());
    LogQueryResult result = buffer.query(LogQuery.builder().build());
    assertEquals(2, result.records().size());
    assertEquals(1L, result.droppedBeforeOldest());
    assertEquals(2L, result.oldestSequence());
    assertEquals(3L, result.newestSequence());
  }

  @Test
  void rejectsInvalidCapacity() {
    assertThrows(IllegalArgumentException.class, () -> new LogRingBuffer(0, 100L));
    assertThrows(IllegalArgumentException.class, () -> new LogRingBuffer(10, 0L));
    assertThrows(IllegalArgumentException.class, () -> LogQuery.builder().limit(0).build());
    assertThrows(
        IllegalArgumentException.class,
        () -> LogQuery.builder().sinceMillis(10).untilMillis(5).build());
  }

  @Test
  void concurrentAddsStayBoundedAndSequenced() throws Exception {
    final LogRingBuffer buffer = new LogRingBuffer(200, LogRingBuffer.DEFAULT_MAX_BYTES);
    final int threads = 4;
    final int perThread = 100;
    final CountDownLatch start = new CountDownLatch(1);
    final List<Thread> workers = new ArrayList<Thread>();
    final List<Throwable> failures = Collections.synchronizedList(new ArrayList<Throwable>());
    for (int worker = 0; worker < threads; worker++) {
      final int workerId = worker;
      Thread thread =
          new Thread(
              () -> {
                try {
                  start.await();
                  for (int index = 0; index < perThread; index++) {
                    buffer.add(record(index, "INFO", "w" + workerId + "-" + index));
                  }
                } catch (Throwable failure) {
                  failures.add(failure);
                }
              });
      thread.start();
      workers.add(thread);
    }
    start.countDown();
    for (Thread worker : workers) {
      worker.join();
    }
    assertTrue(failures.isEmpty(), String.valueOf(failures));
    assertEquals(200, buffer.size());
    assertEquals(400L - 200L, buffer.dropped());
    assertEquals(400L, buffer.newestSequence());
    assertEquals(201L, buffer.oldestSequence());
  }

  private static CapturedLogRecord record(long timestampMillis, String level, String message) {
    return CapturedLogRecord.of(
        timestampMillis, level, "logger", "thread", message, "", Collections.emptyList());
  }
}
