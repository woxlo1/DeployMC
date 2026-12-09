package io.github.woxlo1.deploymc.platform.bukkit;

import io.github.woxlo1.deploymc.core.log.CapturedLogRecord;
import io.github.woxlo1.deploymc.core.log.LogCapture;
import io.github.woxlo1.deploymc.core.log.LogCaptureGuard;
import io.github.woxlo1.deploymc.core.log.LogSink;
import io.github.woxlo1.deploymc.core.spi.LoadedPlugin;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.MessageFormat;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Fallback capture through a {@link java.util.logging} handler on the root logger. Used when the
 * Log4j 2 core is not visible, for example on Spigot-family servers. Detaching removes and closes
 * the handler so the root logger holds no plugin reference afterwards.
 */
public final class JulLogCapture implements LogCapture {

  private final Supplier<List<LoadedPlugin>> plugins;
  private Handler handler;

  public JulLogCapture(Supplier<List<LoadedPlugin>> plugins) {
    this.plugins = plugins;
  }

  @Override
  public synchronized void attach(LogSink sink) {
    Objects.requireNonNull(sink, "sink");
    if (handler != null) {
      throw new IllegalStateException("log capture already attached");
    }
    DeployMCHandler created = new DeployMCHandler(sink, plugins);
    created.setLevel(Level.ALL);
    Logger.getLogger("").addHandler(created);
    this.handler = created;
  }

  @Override
  public synchronized boolean isAttached() {
    return handler != null;
  }

  @Override
  public synchronized void detach() {
    Handler current = handler;
    handler = null;
    if (current == null) {
      return;
    }
    Logger.getLogger("").removeHandler(current);
    current.flush();
    current.close();
  }

  private static final class DeployMCHandler extends Handler {

    private final LogSink sink;
    private final Supplier<List<LoadedPlugin>> plugins;

    private DeployMCHandler(LogSink sink, Supplier<List<LoadedPlugin>> plugins) {
      this.sink = sink;
      this.plugins = plugins;
    }

    @Override
    public void publish(LogRecord record) {
      if (record == null || LogCaptureGuard.isDelivering()) {
        return;
      }
      try {
        List<LoadedPlugin> snapshot;
        try {
          snapshot = plugins == null ? null : plugins.get();
        } catch (RuntimeException unavailable) {
          snapshot = null;
        }
        CapturedLogRecord captured =
            CapturedLogRecord.of(
                record.getMillis(),
                record.getLevel() == null ? "" : record.getLevel().getName(),
                record.getLoggerName(),
                Thread.currentThread().getName(),
                message(record),
                throwable(record.getThrown()),
                snapshot);
        LogCaptureGuard.deliver(sink, captured);
      } catch (RuntimeException contained) {
        // A handler must never break server logging.
      }
    }

    @Override
    public void flush() {}

    @Override
    public void close() {}

    private static String message(LogRecord record) {
      String message = record.getMessage();
      if (message == null) {
        return "";
      }
      Object[] parameters = record.getParameters();
      if (parameters == null || parameters.length == 0) {
        return message;
      }
      try {
        return MessageFormat.format(message, parameters);
      } catch (IllegalArgumentException invalid) {
        return message;
      }
    }

    private static String throwable(Throwable thrown) {
      if (thrown == null) {
        return "";
      }
      StringWriter writer = new StringWriter();
      thrown.printStackTrace(new PrintWriter(writer));
      return writer.toString();
    }
  }
}
