package io.github.woxlo1.deploymc.platform.bukkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.log.CapturedLogRecord;
import io.github.woxlo1.deploymc.core.log.LogSink;
import io.github.woxlo1.deploymc.core.spi.LoadedPlugin;
import io.github.woxlo1.deploymc.core.verification.LogAttribution;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.AppenderRef;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Server-free Log4j 2 capture tests against a real logger context. */
class Log4jLogCaptureTest {

  private static final String APPENDER = "DeployMC-TestCapture";
  private static final String LOGGER = "io.github.woxlo1.deploymc.test.capture";

  private Log4jLogCapture capture;

  @AfterEach
  void tearDown() {
    if (capture != null) {
      capture.detach();
    }
  }

  @Test
  void attachesAndDetachesWithoutLeakingTheAppender() {
    assertTrue(Log4jLogCapture.available());
    final List<CapturedLogRecord> received = new ArrayList<CapturedLogRecord>();
    final LoadedPlugin example =
        new LoadedPlugin(
            "ExamplePlugin", "1.0.0", "io.github.woxlo1.deploymc.test.ExamplePlugin", true);
    capture = new Log4jLogCapture(APPENDER, () -> Collections.singletonList(example));
    capture.attach(received::add);
    assertTrue(capture.isAttached());

    Logger logger = LogManager.getLogger(LOGGER);
    logger.error("hello capture");

    assertEquals(1, received.size());
    CapturedLogRecord record = received.get(0);
    assertEquals("hello capture", record.message());
    assertEquals("ERROR", record.levelName());
    assertEquals(LOGGER, record.loggerName());
    assertEquals(Thread.currentThread().getName(), record.threadName());
    assertEquals("ExamplePlugin", record.attributedPlugin());
    assertTrue(record.timestampMillis() > 0L);

    capture.detach();
    assertFalse(capture.isAttached());
    logger.error("after detach");
    assertEquals(1, received.size());

    LoggerContext context = (LoggerContext) LogManager.getContext(false);
    assertFalse(context.getConfiguration().getAppenders().containsKey(APPENDER));
    for (AppenderRef reference : context.getConfiguration().getRootLogger().getAppenderRefs()) {
      assertFalse(APPENDER.equals(reference.getRef()));
    }
  }

  @Test
  void capturesThrowableAndGuardsAgainstRecursion() {
    final List<CapturedLogRecord> received = new ArrayList<CapturedLogRecord>();
    capture = new Log4jLogCapture(APPENDER, Collections::emptyList);
    LogSink recursive =
        new LogSink() {
          @Override
          public void accept(CapturedLogRecord record) {
            received.add(record);
            LogManager.getLogger(LOGGER).error("sink delivery log");
          }
        };
    capture.attach(recursive);

    LogManager.getLogger(LOGGER).error("boom", new IllegalStateException("bad"));

    assertEquals(1, received.size());
    assertTrue(received.get(0).throwable().contains("IllegalStateException"));
    assertTrue(received.get(0).throwable().contains("bad"));
    assertEquals(LogAttribution.UNATTRIBUTED, received.get(0).attribution());
  }

  @Test
  void doubleAttachFailsClosedAndDetachIsIdempotent() {
    capture = new Log4jLogCapture(APPENDER, Collections::emptyList);
    capture.attach(record -> {});
    assertThrows(IllegalStateException.class, () -> capture.attach(record -> {}));
    capture.detach();
    capture.detach();
    assertFalse(capture.isAttached());
  }
}
