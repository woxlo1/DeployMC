package io.github.woxlo1.deploymc.core.verification;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** Immutable bounded log observation. Attribution is explicit, not inferred from UI labels. */
public final class LogLine {
  private final long timestampMillis;
  private final String message;
  private final LogAttribution attribution;
  private final boolean exception;
  private final boolean exceptionKnown;
  private final boolean duringEnable;

  public LogLine(
      long timestampMillis,
      String message,
      LogAttribution attribution,
      boolean exception,
      boolean exceptionKnown,
      boolean duringEnable) {
    this.timestampMillis = timestampMillis;
    this.message = Objects.requireNonNull(message, "message");
    if (message.getBytes(StandardCharsets.UTF_8).length
        > VerificationLimits.MAX_LOG_MESSAGE_LENGTH) {
      throw new VerificationException("verification.invalid-log-message");
    }
    this.attribution = Objects.requireNonNull(attribution, "attribution");
    this.exception = exception;
    this.exceptionKnown = exceptionKnown;
    this.duringEnable = duringEnable;
  }

  public static LogLine of(String message, LogAttribution attribution, boolean exception) {
    return new LogLine(0L, message, attribution, exception, true, false);
  }

  public long timestampMillis() {
    return timestampMillis;
  }

  public String message() {
    return message;
  }

  public LogAttribution attribution() {
    return attribution;
  }

  public boolean exception() {
    return exception;
  }

  public boolean exceptionKnown() {
    return exceptionKnown;
  }

  public boolean duringEnable() {
    return duringEnable;
  }
}
