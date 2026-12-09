package io.github.woxlo1.deploymc.core.console;

import io.github.woxlo1.deploymc.core.log.CapturedLogRecord;
import io.github.woxlo1.deploymc.core.log.LogLevel;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Bounded, memory-capped log buffer with time and level indexes. Capacity defaults are 5,000
 * records and 8 MiB, whichever is reached first. When full, the oldest record is dropped and a gap
 * counter is kept; logging never blocks on a consumer.
 *
 * <p>The byte cap counts record payload characters (two bytes each) plus a fixed per-record
 * overhead, not JVM object headers. The newest record is always retained even if it alone exceeds
 * the byte cap, because one bounded record must stay queryable.
 */
public final class LogRingBuffer {

  public static final int DEFAULT_MAX_RECORDS = 5000;
  public static final long DEFAULT_MAX_BYTES = 8L * 1024L * 1024L;
  private static final int RECORD_OVERHEAD_BYTES = 128;

  private final int maxRecords;
  private final long maxBytes;
  private final ArrayDeque<Entry> entries = new ArrayDeque<Entry>();
  private final Map<Long, Entry> bySequence = new HashMap<Long, Entry>();
  private final TreeMap<Long, List<Long>> byTimestamp = new TreeMap<Long, List<Long>>();
  private final EnumMap<LogLevel, TreeSet<Long>> byLevel =
      new EnumMap<LogLevel, TreeSet<Long>>(LogLevel.class);
  private long nextSequence = 1L;
  private long dropped;
  private long bytes;

  public LogRingBuffer() {
    this(DEFAULT_MAX_RECORDS, DEFAULT_MAX_BYTES);
  }

  public LogRingBuffer(int maxRecords, long maxBytes) {
    if (maxRecords < 1 || maxBytes < 1L) {
      throw new IllegalArgumentException("buffer capacity");
    }
    this.maxRecords = maxRecords;
    this.maxBytes = maxBytes;
  }

  /** Appends one record, evicts oldest entries over a cap, and returns its sequence. */
  public synchronized long add(CapturedLogRecord record) {
    Objects.requireNonNull(record, "record");
    long sequence = nextSequence++;
    Entry entry = new Entry(sequence, record, sizeOf(record));
    entries.addLast(entry);
    bySequence.put(Long.valueOf(sequence), entry);
    bytes += entry.bytes;
    index(entry);
    while ((entries.size() > maxRecords || bytes > maxBytes) && entries.size() > 1) {
      evictOldest();
    }
    return sequence;
  }

  /** Runs a bounded query against the indexes, then verifies each candidate exactly. */
  public synchronized LogQueryResult query(LogQuery query) {
    Objects.requireNonNull(query, "query");
    List<CapturedLogRecord> result = new ArrayList<CapturedLogRecord>();
    boolean truncated = false;
    for (Long sequence : candidates(query)) {
      Entry entry = bySequence.get(sequence);
      if (entry == null) {
        continue;
      }
      CapturedLogRecord record = entry.record;
      if (query.sinceMillis() != null
          && record.timestampMillis() < query.sinceMillis().longValue()) {
        continue;
      }
      if (query.untilMillis() != null
          && record.timestampMillis() > query.untilMillis().longValue()) {
        continue;
      }
      if (!query.levels().isEmpty() && !query.levels().contains(record.level())) {
        continue;
      }
      if (query.filter() != null
          && !query.filter().matches(FilterEvent.from(record), query.now())) {
        continue;
      }
      if (result.size() >= query.limit()) {
        truncated = true;
        break;
      }
      result.add(record);
    }
    return new LogQueryResult(result, oldestSequence(), nextSequence - 1L, dropped, truncated);
  }

  /** All buffered records in sequence order. */
  public synchronized List<CapturedLogRecord> snapshot() {
    List<CapturedLogRecord> result = new ArrayList<CapturedLogRecord>(entries.size());
    for (Entry entry : entries) {
      result.add(entry.record);
    }
    return result;
  }

  public synchronized int size() {
    return entries.size();
  }

  public synchronized long bytes() {
    return bytes;
  }

  public synchronized long dropped() {
    return dropped;
  }

  public synchronized long oldestSequence() {
    Entry first = entries.peekFirst();
    return first == null ? 0L : first.sequence;
  }

  public synchronized long newestSequence() {
    return nextSequence - 1L;
  }

  private TreeSet<Long> candidates(LogQuery query) {
    TreeSet<Long> candidates = new TreeSet<Long>();
    if (query.sinceMillis() != null || query.untilMillis() != null) {
      NavigableMap<Long, List<Long>> range;
      long from = query.sinceMillis() == null ? Long.MIN_VALUE : query.sinceMillis().longValue();
      long to = query.untilMillis() == null ? Long.MAX_VALUE : query.untilMillis().longValue();
      range = byTimestamp.subMap(Long.valueOf(from), true, Long.valueOf(to), true);
      for (List<Long> sequences : range.values()) {
        candidates.addAll(sequences);
      }
    } else if (!query.levels().isEmpty()) {
      for (LogLevel level : query.levels()) {
        TreeSet<Long> sequences = byLevel.get(level);
        if (sequences != null) {
          candidates.addAll(sequences);
        }
      }
    } else {
      candidates.addAll(bySequence.keySet());
    }
    if (query.afterSequence() > 0L) {
      return new TreeSet<Long>(candidates.tailSet(Long.valueOf(query.afterSequence()), false));
    }
    return candidates;
  }

  private void index(Entry entry) {
    Long timestamp = Long.valueOf(entry.record.timestampMillis());
    List<Long> sequences = byTimestamp.get(timestamp);
    if (sequences == null) {
      sequences = new ArrayList<Long>();
      byTimestamp.put(timestamp, sequences);
    }
    sequences.add(Long.valueOf(entry.sequence));
    levelIndex(entry.record.level()).add(Long.valueOf(entry.sequence));
  }

  private void unindex(Entry entry) {
    Long timestamp = Long.valueOf(entry.record.timestampMillis());
    List<Long> sequences = byTimestamp.get(timestamp);
    if (sequences != null) {
      sequences.remove(Long.valueOf(entry.sequence));
      if (sequences.isEmpty()) {
        byTimestamp.remove(timestamp);
      }
    }
    TreeSet<Long> level = byLevel.get(entry.record.level());
    if (level != null) {
      level.remove(Long.valueOf(entry.sequence));
    }
  }

  private TreeSet<Long> levelIndex(LogLevel level) {
    TreeSet<Long> sequences = byLevel.get(level);
    if (sequences == null) {
      sequences = new TreeSet<Long>();
      byLevel.put(level, sequences);
    }
    return sequences;
  }

  private void evictOldest() {
    Entry oldest = entries.removeFirst();
    bySequence.remove(Long.valueOf(oldest.sequence));
    unindex(oldest);
    bytes -= oldest.bytes;
    dropped++;
  }

  private static long sizeOf(CapturedLogRecord record) {
    long characters =
        (long) record.levelName().length()
            + record.loggerName().length()
            + record.threadName().length()
            + record.message().length()
            + record.throwable().length()
            + (record.attributedPlugin() == null ? 0 : record.attributedPlugin().length());
    return RECORD_OVERHEAD_BYTES + characters * 2L;
  }

  private static final class Entry {
    private final long sequence;
    private final CapturedLogRecord record;
    private final long bytes;

    private Entry(long sequence, CapturedLogRecord record, long bytes) {
      this.sequence = sequence;
      this.record = record;
      this.bytes = bytes;
    }
  }
}
