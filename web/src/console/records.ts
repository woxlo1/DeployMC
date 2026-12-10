/**
 * Bounded console record buffer.
 *
 * Console lines arrive as validated `console.line` events. Entries are deduplicated by event id
 * and the buffer keeps only the newest records within both a record-count and a character budget.
 * The newest record is always retained so a single oversized line cannot empty the console.
 */
import type { ConsoleLine } from '../events/console';

export interface ConsoleEntry {
  readonly id: string;
  readonly sequence: number;
  readonly timestamp: string;
  readonly level: string;
  readonly loggerName: string;
  readonly threadName: string;
  readonly message: string;
  readonly truncated: boolean;
}

/** Flattens a validated console line event into a display entry. */
export function toEntry(
  event: { id: string; sequence: number; timestamp: string },
  line: ConsoleLine,
): ConsoleEntry {
  return {
    id: event.id,
    sequence: event.sequence,
    timestamp: event.timestamp,
    level: line.payload.level,
    loggerName: line.payload.loggerName ?? '',
    threadName: line.payload.threadName ?? '',
    message: line.payload.message,
    truncated: line.payload.truncated ?? false,
  };
}

function entrySize(entry: ConsoleEntry): number {
  return (
    entry.id.length +
    entry.timestamp.length +
    entry.level.length +
    entry.loggerName.length +
    entry.threadName.length +
    entry.message.length
  );
}

export class ConsoleBuffer {
  private readonly maxRecords: number;
  private readonly maxChars: number;
  private readonly records: ConsoleEntry[] = [];
  private readonly ids = new Set<string>();
  private charCount = 0;
  private droppedCount = 0;

  constructor(maxRecords = 5000, maxChars = 8 * 1024 * 1024) {
    this.maxRecords = Number.isFinite(maxRecords)
      ? Math.max(1, Math.floor(maxRecords))
      : Number.MAX_SAFE_INTEGER;
    this.maxChars = Number.isFinite(maxChars)
      ? Math.max(0, Math.floor(maxChars))
      : Number.MAX_SAFE_INTEGER;
  }

  /** Appends a unique entry and trims the oldest records over either cap. */
  add(entry: ConsoleEntry): boolean {
    if (this.ids.has(entry.id)) {
      return false;
    }
    this.records.push(entry);
    this.ids.add(entry.id);
    this.charCount += entrySize(entry);
    while (
      this.records.length > 1 &&
      (this.records.length > this.maxRecords || this.charCount > this.maxChars)
    ) {
      const oldest = this.records.shift();
      if (oldest === undefined) {
        break;
      }
      this.ids.delete(oldest.id);
      this.charCount -= entrySize(oldest);
      this.droppedCount += 1;
    }
    return true;
  }

  /** Returns a snapshot of the retained entries, oldest first. */
  entries(): readonly ConsoleEntry[] {
    return this.records.slice();
  }

  lastSequence(): number | null {
    const last = this.records[this.records.length - 1];
    return last === undefined ? null : last.sequence;
  }

  /** Total records lost: evicted by caps plus counts reported by `console.gap` events. */
  dropped(): number {
    return this.droppedCount;
  }

  noteGap(dropped: number): void {
    if (!Number.isSafeInteger(dropped) || dropped < 1) {
      return;
    }
    this.droppedCount += dropped;
  }

  /** Removes every record and resets the dropped counter. */
  clear(): void {
    this.records.length = 0;
    this.ids.clear();
    this.charCount = 0;
    this.droppedCount = 0;
  }
}

const LINE_BREAKS = /[\r\n]+/g;

function singleLine(value: string): string {
  return value.replace(LINE_BREAKS, ' ');
}

/** Renders entries as bounded plain text with one line per entry. */
export function formatEntriesForExport(entries: readonly ConsoleEntry[]): string {
  return entries
    .map((entry) =>
      [entry.timestamp, entry.level, entry.loggerName, entry.threadName, entry.message]
        .map(singleLine)
        .join(' '),
    )
    .join('\n');
}
