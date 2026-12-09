package io.github.woxlo1.deploymc.core.console;

import io.github.woxlo1.deploymc.core.log.CapturedLogRecord;
import java.util.Objects;

/** Immutable event evaluated by a log filter. Fields mirror the shared filter vectors. */
public final class FilterEvent {

  private final long timestampMillis;
  private final String level;
  private final String logger;
  private final String plugin;
  private final String thread;
  private final String text;

  public FilterEvent(
      long timestampMillis,
      String level,
      String logger,
      String plugin,
      String thread,
      String text) {
    this.timestampMillis = timestampMillis;
    this.level = nullToEmpty(level);
    this.logger = nullToEmpty(logger);
    this.plugin = nullToEmpty(plugin);
    this.thread = nullToEmpty(thread);
    this.text = nullToEmpty(text);
  }

  /** Maps one captured record; attribution stays null when the heuristic resolved no plugin. */
  public static FilterEvent from(CapturedLogRecord record) {
    Objects.requireNonNull(record, "record");
    return new FilterEvent(
        record.timestampMillis(),
        record.levelName(),
        record.loggerName(),
        record.attributedPlugin(),
        record.threadName(),
        record.message());
  }

  public long timestampMillis() {
    return timestampMillis;
  }

  public String level() {
    return level;
  }

  public String logger() {
    return logger;
  }

  public String plugin() {
    return plugin;
  }

  public String thread() {
    return thread;
  }

  public String text() {
    return text;
  }

  private static String nullToEmpty(String value) {
    return value == null ? "" : value;
  }
}
