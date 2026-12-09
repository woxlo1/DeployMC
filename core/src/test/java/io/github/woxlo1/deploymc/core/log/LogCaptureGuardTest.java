package io.github.woxlo1.deploymc.core.log;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class LogCaptureGuardTest {

  private static final CapturedLogRecord RECORD =
      CapturedLogRecord.of(1L, "INFO", "logger", "thread", "message", "", null);

  @Test
  void deliversOnceAndResetsAfterTheSinkReturns() {
    final List<CapturedLogRecord> received = new ArrayList<CapturedLogRecord>();
    LogCaptureGuard.deliver(received::add, RECORD);
    assertEquals(1, received.size());
    assertFalse(LogCaptureGuard.isDelivering());
  }

  @Test
  void dropsRecursiveDeliveryFromInsideTheSink() {
    final int[] delivered = new int[1];
    LogSink recursive =
        new LogSink() {
          @Override
          public void accept(CapturedLogRecord record) {
            delivered[0]++;
            LogCaptureGuard.deliver(this, record);
          }
        };
    LogCaptureGuard.deliver(recursive, RECORD);
    assertEquals(1, delivered[0]);
    assertFalse(LogCaptureGuard.isDelivering());
  }

  @Test
  void containsSinkFailuresAndStillResetsTheGuard() {
    LogCaptureGuard.deliver(
        new LogSink() {
          @Override
          public void accept(CapturedLogRecord record) {
            throw new IllegalStateException("sink failure");
          }
        },
        RECORD);
    assertFalse(LogCaptureGuard.isDelivering());
    assertTrue(LogCaptureGuard.enter());
    LogCaptureGuard.exit();
  }
}
