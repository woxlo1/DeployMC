package io.github.woxlo1.deploymc.platform.bukkit;

import io.github.woxlo1.deploymc.core.log.CapturedLogRecord;
import io.github.woxlo1.deploymc.core.log.LogCapture;
import io.github.woxlo1.deploymc.core.log.LogCaptureGuard;
import io.github.woxlo1.deploymc.core.log.LogSink;
import io.github.woxlo1.deploymc.core.spi.LoadedPlugin;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.AbstractConfiguration;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.LoggerConfig;

/**
 * Log4j 2 capture for Paper-family servers.
 *
 * <p>The appender is created by this plugin's class loader and attached to the server's existing
 * {@link LoggerContext}. Detaching removes it from both the root logger and the configuration and
 * stops it before the plugin is unloaded, so no server logger keeps a reference to plugin classes.
 * The appender registers no Log4j plugin descriptor, so Log4j never has to scan the plugin class
 * loader for it.
 */
public final class Log4jLogCapture implements LogCapture {

  public static final String DEFAULT_APPENDER_NAME = "DeployMC-LogCapture";

  private final String appenderName;
  private final Supplier<List<LoadedPlugin>> plugins;
  private LoggerContext context;
  private Appender appender;

  public Log4jLogCapture(Supplier<List<LoadedPlugin>> plugins) {
    this(DEFAULT_APPENDER_NAME, plugins);
  }

  public Log4jLogCapture(String appenderName, Supplier<List<LoadedPlugin>> plugins) {
    if (appenderName == null || appenderName.isEmpty()) {
      throw new IllegalArgumentException("appenderName");
    }
    this.appenderName = appenderName;
    this.plugins = plugins;
  }

  /** True only when the Log4j 2 core classes are visible to the plugin class loader. */
  public static boolean available() {
    try {
      Class.forName(
          "org.apache.logging.log4j.core.LoggerContext",
          false,
          Log4jLogCapture.class.getClassLoader());
      return true;
    } catch (Throwable missing) {
      return false;
    }
  }

  @Override
  public synchronized void attach(LogSink sink) {
    Objects.requireNonNull(sink, "sink");
    if (appender != null) {
      throw new IllegalStateException("log capture already attached");
    }
    LoggerContext current;
    try {
      current = (LoggerContext) LogManager.getContext(false);
    } catch (RuntimeException unavailable) {
      throw new IllegalStateException("log4j context unavailable", unavailable);
    }
    if (current == null) {
      throw new IllegalStateException("log4j context unavailable");
    }
    Configuration configuration = current.getConfiguration();
    DeployMCAppender created = new DeployMCAppender(appenderName, sink, plugins);
    created.start();
    configuration.addAppender(created);
    configuration.getRootLogger().addAppender(created, Level.ALL, null);
    current.updateLoggers();
    this.context = current;
    this.appender = created;
  }

  @Override
  public synchronized boolean isAttached() {
    return appender != null;
  }

  @Override
  public synchronized void detach() {
    Appender current = appender;
    LoggerContext currentContext = context;
    appender = null;
    context = null;
    if (current == null || currentContext == null) {
      return;
    }
    Configuration configuration = currentContext.getConfiguration();
    LoggerConfig root = configuration.getRootLogger();
    root.removeAppender(current.getName());
    if (configuration instanceof AbstractConfiguration) {
      ((AbstractConfiguration) configuration).removeAppender(current.getName());
    } else {
      try {
        configuration.getAppenders().remove(current.getName());
      } catch (UnsupportedOperationException ignored) {
        // The root logger no longer references the appender; stopping it ends delivery.
      }
    }
    currentContext.updateLoggers();
    current.stop();
  }

  private static final class DeployMCAppender extends AbstractAppender {

    private final LogSink sink;
    private final Supplier<List<LoadedPlugin>> plugins;

    private DeployMCAppender(String name, LogSink sink, Supplier<List<LoadedPlugin>> plugins) {
      super(name, null, null, false, null);
      this.sink = sink;
      this.plugins = plugins;
    }

    @Override
    public void append(LogEvent event) {
      if (event == null || LogCaptureGuard.isDelivering()) {
        return;
      }
      List<LoadedPlugin> snapshot;
      try {
        snapshot = plugins == null ? null : plugins.get();
      } catch (RuntimeException unavailable) {
        snapshot = null;
      }
      CapturedLogRecord record =
          CapturedLogRecord.of(
              event.getTimeMillis(),
              event.getLevel() == null ? "" : event.getLevel().name(),
              event.getLoggerName(),
              event.getThreadName(),
              event.getMessage() == null ? "" : event.getMessage().getFormattedMessage(),
              throwable(event.getThrown()),
              snapshot);
      LogCaptureGuard.deliver(sink, record);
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
