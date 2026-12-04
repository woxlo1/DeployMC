package io.github.woxlo1.deploymc.core.verification;

import java.util.Objects;

/** Immutable bounded request for a complete log window. */
public final class LogQuery {
  private final VerificationCheckKind kind;
  private final String targetPlugin;
  private final String regex;
  private final long timeoutMillis;
  private final long gracePeriodMillis;
  private final long deadlineNanos;

  public LogQuery(
      VerificationCheckKind kind,
      String targetPlugin,
      String regex,
      long timeoutMillis,
      long gracePeriodMillis,
      long deadlineNanos) {
    this.kind = Objects.requireNonNull(kind, "kind");
    this.targetPlugin = targetPlugin;
    this.regex = regex;
    this.timeoutMillis = timeoutMillis;
    this.gracePeriodMillis = gracePeriodMillis;
    this.deadlineNanos = deadlineNanos;
  }

  public VerificationCheckKind kind() {
    return kind;
  }

  public String targetPlugin() {
    return targetPlugin;
  }

  public String regex() {
    return regex;
  }

  public long timeoutMillis() {
    return timeoutMillis;
  }

  public long gracePeriodMillis() {
    return gracePeriodMillis;
  }

  public long deadlineNanos() {
    return deadlineNanos;
  }
}
