package io.github.woxlo1.deploymc.core.log;

/**
 * Per-thread recursion guard for log delivery. A record produced while the same thread is already
 * delivering is dropped instead of being re-delivered forever. Delivery failures are contained so a
 * sink can never break server logging.
 */
public final class LogCaptureGuard {

  private static final ThreadLocal<Boolean> DELIVERING = new ThreadLocal<Boolean>();

  private LogCaptureGuard() {}

  public static boolean isDelivering() {
    return Boolean.TRUE.equals(DELIVERING.get());
  }

  /** Returns false when this thread is already delivering and the caller must drop the record. */
  public static boolean enter() {
    if (isDelivering()) {
      return false;
    }
    DELIVERING.set(Boolean.TRUE);
    return true;
  }

  public static void exit() {
    DELIVERING.remove();
  }

  /** Delivers once; recursive or throwing sinks are contained and never escape to the platform. */
  public static void deliver(LogSink sink, CapturedLogRecord record) {
    if (sink == null || record == null || !enter()) {
      return;
    }
    try {
      sink.accept(record);
    } catch (RuntimeException ignored) {
      // An appender must never break server logging; the record is dropped, not retried.
    } finally {
      exit();
    }
  }
}
