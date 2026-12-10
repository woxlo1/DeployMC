import { describe, expect, it } from 'vitest';
import { WS_PROTOCOL_VERSION } from '../api/generated-events';
import type { ConsoleLine } from '../events/console';
import { ConsoleBuffer, formatEntriesForExport, toEntry, type ConsoleEntry } from './records';

function lineEvent(payload: Partial<ConsoleLine['payload']> = {}): ConsoleLine {
  return {
    id: 'evt_console_0001',
    type: 'console.line',
    sequence: 1,
    protocolVersion: WS_PROTOCOL_VERSION,
    timestamp: '2026-12-09T05:00:00Z',
    payload: { level: 'INFO', message: 'server started', ...payload },
  };
}

function entry(overrides: Partial<ConsoleEntry> = {}): ConsoleEntry {
  return {
    id: 'evt_console_0001',
    sequence: 1,
    timestamp: '2026-12-09T05:00:00Z',
    level: 'INFO',
    loggerName: 'app',
    threadName: 'main',
    message: 'server started',
    truncated: false,
    ...overrides,
  };
}

describe('toEntry', () => {
  it('copies the envelope identity and the line payload', () => {
    expect(
      toEntry(
        { id: 'evt_1', sequence: 7, timestamp: '2026-12-09T05:00:00Z' },
        lineEvent({
          level: 'WARN',
          message: 'slow tick',
          loggerName: 'tick',
          threadName: 'worker',
        }),
      ),
    ).toEqual({
      id: 'evt_1',
      sequence: 7,
      timestamp: '2026-12-09T05:00:00Z',
      level: 'WARN',
      loggerName: 'tick',
      threadName: 'worker',
      message: 'slow tick',
      truncated: false,
    });
  });

  it('defaults optional payload fields', () => {
    const result = toEntry(
      { id: 'evt_1', sequence: 1, timestamp: '2026-12-09T05:00:00Z' },
      lineEvent({ truncated: true }),
    );
    expect(result.loggerName).toBe('');
    expect(result.threadName).toBe('');
    expect(result.truncated).toBe(true);
  });
});

describe('ConsoleBuffer', () => {
  it('starts empty', () => {
    const buffer = new ConsoleBuffer();
    expect(buffer.entries()).toEqual([]);
    expect(buffer.lastSequence()).toBeNull();
    expect(buffer.dropped()).toBe(0);
  });

  it('rejects duplicate ids', () => {
    const buffer = new ConsoleBuffer();
    expect(buffer.add(entry({ id: 'a', sequence: 1 }))).toBe(true);
    expect(buffer.add(entry({ id: 'a', sequence: 2 }))).toBe(false);
    expect(buffer.entries().map((item) => item.sequence)).toEqual([1]);
    expect(buffer.dropped()).toBe(0);
  });

  it('drops the oldest entries over the record cap', () => {
    const buffer = new ConsoleBuffer(2);
    buffer.add(entry({ id: 'a', sequence: 1 }));
    buffer.add(entry({ id: 'b', sequence: 2 }));
    buffer.add(entry({ id: 'c', sequence: 3 }));
    expect(buffer.entries().map((item) => item.id)).toEqual(['b', 'c']);
    expect(buffer.lastSequence()).toBe(3);
    expect(buffer.dropped()).toBe(1);
  });

  it('drops the oldest entries over the character cap', () => {
    // Each entry is 1 + 1 + 4 + 1 + 1 + 1 = 9 characters of string content.
    const small = (id: string, sequence: number) =>
      entry({
        id,
        sequence,
        timestamp: 't',
        level: 'INFO',
        loggerName: 'L',
        threadName: 'T',
        message: 'm',
      });
    const buffer = new ConsoleBuffer(100, 20);
    buffer.add(small('a', 1));
    buffer.add(small('b', 2));
    expect(buffer.dropped()).toBe(0);
    buffer.add(small('c', 3));
    expect(buffer.entries().map((item) => item.id)).toEqual(['b', 'c']);
    expect(buffer.dropped()).toBe(1);
  });

  it('keeps the newest entry even when it alone exceeds the character cap', () => {
    const buffer = new ConsoleBuffer(100, 5);
    buffer.add(entry({ id: 'huge', message: 'a much longer message' }));
    expect(buffer.entries().map((item) => item.id)).toEqual(['huge']);
    expect(buffer.dropped()).toBe(0);
  });

  it('adds gap counts to the dropped total', () => {
    const buffer = new ConsoleBuffer(1);
    buffer.add(entry({ id: 'a' }));
    buffer.add(entry({ id: 'b' }));
    buffer.noteGap(5);
    expect(buffer.dropped()).toBe(6);
  });

  it('ignores invalid gap counts', () => {
    const buffer = new ConsoleBuffer();
    buffer.noteGap(0);
    buffer.noteGap(-3);
    buffer.noteGap(1.5);
    expect(buffer.dropped()).toBe(0);
  });

  it('returns snapshots that callers cannot mutate', () => {
    const buffer = new ConsoleBuffer();
    buffer.add(entry({ id: 'a' }));
    const snapshot = buffer.entries() as ConsoleEntry[];
    snapshot.pop();
    expect(buffer.entries()).toHaveLength(1);
  });

  it('clears records and counters', () => {
    const buffer = new ConsoleBuffer(1);
    buffer.add(entry({ id: 'a' }));
    buffer.add(entry({ id: 'b' }));
    buffer.clear();
    expect(buffer.entries()).toEqual([]);
    expect(buffer.lastSequence()).toBeNull();
    expect(buffer.dropped()).toBe(0);
  });
});

describe('formatEntriesForExport', () => {
  it('renders one space-joined line per entry', () => {
    expect(
      formatEntriesForExport([
        entry({
          timestamp: '2026-12-09T05:00:00Z',
          level: 'INFO',
          loggerName: 'app',
          threadName: 'main',
          message: 'server started',
        }),
      ]),
    ).toBe('2026-12-09T05:00:00Z INFO app main server started');
  });

  it('replaces newlines inside fields with spaces', () => {
    const output = formatEntriesForExport([
      entry({ message: 'first\nsecond', loggerName: 'a\r\nb' }),
    ]);
    expect(output).toBe('2026-12-09T05:00:00Z INFO a b main first second');
    expect(output).not.toContain('\n');
  });

  it('separates entries with a single newline', () => {
    const output = formatEntriesForExport([
      entry({ id: 'a', sequence: 1, message: 'one' }),
      entry({ id: 'b', sequence: 2, message: 'two' }),
    ]);
    expect(output.split('\n')).toHaveLength(2);
    expect(output.endsWith('two')).toBe(true);
  });

  it('returns an empty string for no entries', () => {
    expect(formatEntriesForExport([])).toBe('');
  });
});
