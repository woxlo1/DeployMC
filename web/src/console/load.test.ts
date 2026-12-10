import { describe, expect, it } from 'vitest';
import { ConsoleBuffer, type ConsoleEntry } from './records';

const MAX_RECORDS = 5000;
const MAX_CHARS = 8 * 1024 * 1024;
const FLOOD_SIZE = 100_000;

const LEVELS = ['INFO', 'WARN', 'ERROR', 'DEBUG'] as const;

function entry(index: number, message: string): ConsoleEntry {
  return {
    id: `evt_console_${index.toString(36)}`,
    sequence: index,
    timestamp: '2026-12-10T00:00:00Z',
    level: LEVELS[index % LEVELS.length]!,
    loggerName: 'deploymc.console',
    threadName: 'Server thread',
    message,
    truncated: false,
  };
}

/** Same field sum the buffer documents and charges against its character budget. */
function entryCharSize(item: ConsoleEntry): number {
  return (
    item.id.length +
    item.timestamp.length +
    item.level.length +
    item.loggerName.length +
    item.threadName.length +
    item.message.length
  );
}

describe('ConsoleBuffer under load', () => {
  it('stays bounded while ingesting 100,000 console entries', { timeout: 30_000 }, () => {
    const buffer = new ConsoleBuffer();
    const started = performance.now();
    for (let index = 0; index < FLOOD_SIZE; index += 1) {
      // Lengths span 1700-2000 so the character budget binds before the record cap.
      const messageLength = 1700 + (index % 301);
      buffer.add(entry(index, `line ${index} ${'x'.repeat(messageLength)}`));
    }
    const elapsedMs = performance.now() - started;

    const retained = buffer.entries();
    expect(retained.length).toBeLessThanOrEqual(MAX_RECORDS);
    const retainedChars = retained.reduce((sum, item) => sum + entryCharSize(item), 0);
    expect(retainedChars).toBeLessThanOrEqual(MAX_CHARS);
    expect(buffer.dropped()).toBeGreaterThanOrEqual(95_000);
    expect(buffer.lastSequence()).toBe(FLOOD_SIZE - 1);

    const ids = new Set(retained.map((item) => item.id));
    expect(ids.size).toBe(retained.length);

    const newest = retained[retained.length - 1];
    expect(newest?.sequence).toBe(FLOOD_SIZE - 1);

    // Smoke bound, not a benchmark: the flood must finish well within a generous limit.
    expect(elapsedMs).toBeLessThan(10_000);
  });

  it('keeps a single oversized entry as the newest record', () => {
    const buffer = new ConsoleBuffer();
    buffer.add(entry(1, 'first'));
    buffer.add(entry(2, 'second'));
    const oversized = entry(3, 'y'.repeat(MAX_CHARS + 1));
    buffer.add(oversized);

    const retained = buffer.entries();
    expect(retained).toHaveLength(1);
    expect(retained[0]).toBe(oversized);
    expect(buffer.lastSequence()).toBe(3);
    expect(buffer.dropped()).toBe(2);
  });
});
