package io.github.woxlo1.deploymc.core.console;

import io.github.woxlo1.deploymc.core.log.CapturedLogRecord;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable query result with the gap evidence a console consumer needs. */
public final class LogQueryResult {

  private final List<CapturedLogRecord> records;
  private final long oldestSequence;
  private final long newestSequence;
  private final long droppedBeforeOldest;
  private final boolean truncated;

  LogQueryResult(
      List<CapturedLogRecord> records,
      long oldestSequence,
      long newestSequence,
      long droppedBeforeOldest,
      boolean truncated) {
    this.records = Collections.unmodifiableList(new ArrayList<CapturedLogRecord>(records));
    this.oldestSequence = oldestSequence;
    this.newestSequence = newestSequence;
    this.droppedBeforeOldest = droppedBeforeOldest;
    this.truncated = truncated;
  }

  public List<CapturedLogRecord> records() {
    return records;
  }

  /** Oldest sequence still buffered, or 0 when the buffer is empty. */
  public long oldestSequence() {
    return oldestSequence;
  }

  /** Newest sequence ever accepted, or 0 when nothing was accepted. */
  public long newestSequence() {
    return newestSequence;
  }

  /** Records evicted by the record or byte cap; a consumer emits {@code console.gap}. */
  public long droppedBeforeOldest() {
    return droppedBeforeOldest;
  }

  /** True when the query limit stopped the scan before the candidate set was exhausted. */
  public boolean truncated() {
    return truncated;
  }
}
