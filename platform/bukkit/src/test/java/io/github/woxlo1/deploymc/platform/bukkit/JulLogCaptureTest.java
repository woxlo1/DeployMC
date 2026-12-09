package io.github.woxlo1.deploymc.platform.bukkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.log.CapturedLogRecord;
import io.github.woxlo1.deploymc.core.log.LogLevel;
import io.github.woxlo1.deploymc.core.log.LogSink;
import io.github.woxlo1.deploymc.core.spi.LoadedPlugin;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Server-free fallback capture tests against the real JUL root logger. */
class JulLogCaptureTest {

  private static final String LOGGER = "io.github.woxlo1.deploymc.test.jul";

  private JulLogCapture capture;

  @AfterEach
  void tearDown() {
    if (capture != null) {
      capture.detach();
    }
  }

  @Test
  void attachesAndDetachesWithoutLeakingTheHandler() {
    final List<CapturedLogRecord> received = new ArrayList<CapturedLogRecord>();
    final LoadedPlugin example =
        new LoadedPlugin(
            "ExamplePlugin", "1.0.0", "io.github.woxlo1.deploymc.test.ExamplePlugin", true);
    capture = new JulLogCapture(() -> Collections.singletonList(example));
    capture.attach(received::add);
    assertTrue(capture.isAttached());

    Logger logger = Logger.getLogger(LOGGER);
    logger.warning("jul hello");

    assertEquals(1, received.size());
    CapturedLogRecord record = received.get(0);
    assertEquals("jul hello", record.message());
    assertEquals(LogLevel.WARN, record.level());
    assertEquals("WARNING", record.levelName());
    assertEquals(LOGGER, record.loggerName());
    assertEquals("ExamplePlugin", record.attributedPlugin());

    capture.detach();
    assertFalse(capture.isAttached());
    logger.warning("after detach");
    assertEquals(1, received.size());

    int handlers = Logger.getLogger("").getHandlers().length;
    capture.detach();
    assertEquals(handlers, Logger.getLogger("").getHandlers().length);
  }

  @Test
  void formatsParametersCapturesThrowableAndGuardsRecursion() {
    final List<CapturedLogRecord> received = new ArrayList<CapturedLogRecord>();
    capture = new JulLogCapture(Collections::emptyList);
    LogSink recursive =
        new LogSink() {
          @Override
          public void accept(CapturedLogRecord record) {
            received.add(record);
            Logger.getLogger(LOGGER).warning("sink delivery log");
          }
        };
    capture.attach(recursive);

    Logger.getLogger(LOGGER).log(Level.WARNING, "value {0}", "boom");
    Logger.getLogger(LOGGER).log(Level.WARNING, "failed", new IllegalStateException("bad"));

    assertEquals(2, received.size());
    assertEquals("value boom", received.get(0).message());
    assertTrue(received.get(1).throwable().contains("IllegalStateException"));
    assertTrue(received.get(1).throwable().contains("bad"));
  }

  @Test
  void doubleAttachFailsClosed() {
    capture = new JulLogCapture(Collections::emptyList);
    capture.attach(record -> {});
    assertThrows(IllegalStateException.class, () -> capture.attach(record -> {}));
    capture.detach();
    capture.detach();
    assertFalse(capture.isAttached());
  }
}
