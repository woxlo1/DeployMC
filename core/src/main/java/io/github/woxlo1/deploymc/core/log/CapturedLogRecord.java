package io.github.woxlo1.deploymc.core.log;

import io.github.woxlo1.deploymc.core.console.LogAttributionClassifier;
import io.github.woxlo1.deploymc.core.spi.ConsoleLine;
import io.github.woxlo1.deploymc.core.spi.LoadedPlugin;
import io.github.woxlo1.deploymc.core.verification.LogAttribution;
import java.util.List;

/**
 * Immutable, bounded structured log record. Attribution is a documented heuristic: it is derived
 * only from the logger name, the bracketed message prefix, and the loaded-plugin snapshot, and an
 * unknown snapshot is never treated as unattributed.
 */
public final class CapturedLogRecord {

  public static final int MAX_LEVEL_NAME_CHARS = 32;
  public static final int MAX_LOGGER_NAME_CHARS = 256;
  public static final int MAX_THREAD_NAME_CHARS = 128;
  public static final int MAX_MESSAGE_CHARS = 65536;
  public static final int MAX_THROWABLE_CHARS = 32768;
  public static final int MAX_PLUGIN_NAME_CHARS = 256;
  private static final String TRUNCATION_MARKER = "...[truncated]";

  private final long timestampMillis;
  private final LogLevel level;
  private final String levelName;
  private final String loggerName;
  private final String threadName;
  private final String message;
  private final String throwable;
  private final String attributedPlugin;
  private final LogAttribution attribution;

  private CapturedLogRecord(
      long timestampMillis,
      String levelName,
      String loggerName,
      String threadName,
      String message,
      String throwable,
      String attributedPlugin,
      LogAttribution attribution) {
    this.timestampMillis = timestampMillis;
    this.levelName = levelName;
    this.level = LogLevel.parse(levelName);
    this.loggerName = loggerName;
    this.threadName = threadName;
    this.message = message;
    this.throwable = throwable;
    this.attributedPlugin = attributedPlugin;
    this.attribution = attribution;
  }

  /**
   * Normalizes and bounds one platform event, then applies the ordered attribution heuristic
   * against the current loaded-plugin snapshot.
   */
  public static CapturedLogRecord of(
      long timestampMillis,
      String levelName,
      String loggerName,
      String threadName,
      String message,
      String throwable,
      List<LoadedPlugin> plugins) {
    String boundedLevel = bounded(levelName, MAX_LEVEL_NAME_CHARS, "");
    String boundedLogger = bounded(loggerName, MAX_LOGGER_NAME_CHARS, "");
    String boundedThread = bounded(threadName, MAX_THREAD_NAME_CHARS, "");
    String boundedMessage = bounded(message, MAX_MESSAGE_CHARS, "");
    String boundedThrowable = bounded(throwable, MAX_THROWABLE_CHARS, "");
    ConsoleLine line =
        new ConsoleLine(
            timestampMillis, boundedLevel, boundedLogger, boundedThread, boundedMessage);
    String plugin = LogAttributionClassifier.attributedPlugin(line, plugins);
    return new CapturedLogRecord(
        timestampMillis,
        boundedLevel,
        boundedLogger,
        boundedThread,
        boundedMessage,
        boundedThrowable,
        plugin == null ? null : bounded(plugin, MAX_PLUGIN_NAME_CHARS, null),
        LogAttributionClassifier.classify(line, plugins));
  }

  public long timestampMillis() {
    return timestampMillis;
  }

  public LogLevel level() {
    return level;
  }

  /** The normalized platform level name, bounded and upper-cased only for the known mapping. */
  public String levelName() {
    return levelName;
  }

  public String loggerName() {
    return loggerName;
  }

  public String threadName() {
    return threadName;
  }

  public String message() {
    return message;
  }

  /** Bounded formatted stack trace, or an empty string when the event carried no throwable. */
  public String throwable() {
    return throwable;
  }

  /** Heuristically attributed plugin name, or null when the heuristic resolved no single plugin. */
  public String attributedPlugin() {
    return attributedPlugin;
  }

  public LogAttribution attribution() {
    return attribution;
  }

  /** Reuses the platform-shaped line for the existing console attribution classifier. */
  public ConsoleLine toConsoleLine() {
    return new ConsoleLine(timestampMillis, levelName, loggerName, threadName, message);
  }

  private static String bounded(String value, int maximum, String fallback) {
    String text = value == null ? fallback : value;
    if (text == null) {
      return null;
    }
    if (text.length() <= maximum) {
      return text;
    }
    int markerLength = Math.min(TRUNCATION_MARKER.length(), maximum);
    int end = maximum - markerLength;
    if (end > 0 && Character.isHighSurrogate(text.charAt(end - 1))) {
      end--;
    }
    return text.substring(0, end) + TRUNCATION_MARKER.substring(0, markerLength);
  }
}
