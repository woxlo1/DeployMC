package io.github.woxlo1.deploymc.core.console;

import io.github.woxlo1.deploymc.core.log.LogLevel;
import java.time.Instant;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/** Immutable query over a log ring buffer. Filters are shared with the CLI and UI. */
public final class LogQuery {

  public static final int DEFAULT_LIMIT = 5000;
  public static final int MAX_LIMIT = 100000;

  private final Long sinceMillis;
  private final Long untilMillis;
  private final Set<LogLevel> levels;
  private final LogFilter filter;
  private final Instant now;
  private final int limit;
  private final long afterSequence;

  private LogQuery(Builder builder) {
    if (builder.limit < 1 || builder.limit > MAX_LIMIT) {
      throw new IllegalArgumentException("limit");
    }
    if (builder.sinceMillis != null
        && builder.untilMillis != null
        && builder.sinceMillis.longValue() > builder.untilMillis.longValue()) {
      throw new IllegalArgumentException("time range");
    }
    this.sinceMillis = builder.sinceMillis;
    this.untilMillis = builder.untilMillis;
    this.levels =
        builder.levels.isEmpty()
            ? Collections.<LogLevel>emptySet()
            : Collections.unmodifiableSet(EnumSet.copyOf(builder.levels));
    this.filter = builder.filter;
    this.now = builder.now;
    this.limit = builder.limit;
    this.afterSequence = builder.afterSequence;
  }

  public static Builder builder() {
    return new Builder();
  }

  public Long sinceMillis() {
    return sinceMillis;
  }

  public Long untilMillis() {
    return untilMillis;
  }

  public Set<LogLevel> levels() {
    return levels;
  }

  public LogFilter filter() {
    return filter;
  }

  public Instant now() {
    return now;
  }

  public int limit() {
    return limit;
  }

  public long afterSequence() {
    return afterSequence;
  }

  /** Builder for bounded queries. */
  public static final class Builder {
    private Long sinceMillis;
    private Long untilMillis;
    private final EnumSet<LogLevel> levels = EnumSet.noneOf(LogLevel.class);
    private LogFilter filter;
    private Instant now;
    private int limit = DEFAULT_LIMIT;
    private long afterSequence;

    private Builder() {}

    public Builder sinceMillis(long value) {
      this.sinceMillis = Long.valueOf(value);
      return this;
    }

    public Builder untilMillis(long value) {
      this.untilMillis = Long.valueOf(value);
      return this;
    }

    public Builder level(LogLevel value) {
      if (value == null) {
        throw new IllegalArgumentException("level");
      }
      this.levels.add(value);
      return this;
    }

    public Builder filter(LogFilter value) {
      this.filter = value;
      return this;
    }

    /** Required for time-relative filters such as {@code since:10m}. */
    public Builder now(Instant value) {
      this.now = value;
      return this;
    }

    public Builder limit(int value) {
      this.limit = value;
      return this;
    }

    public Builder afterSequence(long value) {
      this.afterSequence = value;
      return this;
    }

    public LogQuery build() {
      return new LogQuery(this);
    }
  }
}
