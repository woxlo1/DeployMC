package io.github.woxlo1.deploymc.core.log;

import java.util.Locale;
import java.util.logging.Level;

/**
 * Closed normalized level vocabulary. Unknown input stays unknown and is never promoted to INFO.
 */
public enum LogLevel {
  TRACE,
  DEBUG,
  INFO,
  WARN,
  ERROR,
  FATAL,
  UNKNOWN;

  /** Parses a Log4j or generic level name without guessing. */
  public static LogLevel parse(String value) {
    if (value == null) {
      return UNKNOWN;
    }
    String normalized = value.trim().toUpperCase(Locale.ROOT);
    if ("WARNING".equals(normalized)) {
      return WARN;
    }
    if ("SEVERE".equals(normalized)) {
      return ERROR;
    }
    for (LogLevel level : values()) {
      if (level.name().equals(normalized)) {
        return level;
      }
    }
    return UNKNOWN;
  }

  /** Maps a {@link java.util.logging.Level} to the closed vocabulary. */
  public static LogLevel fromJul(Level level) {
    if (level == null) {
      return UNKNOWN;
    }
    int value = level.intValue();
    if (value >= Level.SEVERE.intValue()) {
      return ERROR;
    }
    if (value >= Level.WARNING.intValue()) {
      return WARN;
    }
    if (value >= Level.INFO.intValue()) {
      return INFO;
    }
    if (value >= Level.FINE.intValue()) {
      return DEBUG;
    }
    if (value >= Level.FINEST.intValue()) {
      return TRACE;
    }
    return UNKNOWN;
  }
}
