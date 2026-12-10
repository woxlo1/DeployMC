import { describe, expect, it } from 'vitest';
import { WS_PROTOCOL_VERSION } from '../api/generated-events';
import type { ConsoleLine, ConsoleLinePayload } from '../events/console';
import {
  EMPTY_FILTER,
  PRESETS_STORAGE_KEY,
  deletePreset,
  isValidRegex,
  loadPresets,
  matchesFilter,
  savePreset,
  type ConsoleFilter,
  type ConsoleStorage,
} from './filters';

function line(
  payload: ConsoleLinePayload = { level: 'INFO', message: 'server started' },
): ConsoleLine {
  return {
    id: 'evt_console_0001',
    type: 'console.line',
    sequence: 1,
    protocolVersion: WS_PROTOCOL_VERSION,
    timestamp: '2026-12-09T05:00:00Z',
    payload,
  };
}

function filter(overrides: Partial<ConsoleFilter> = {}): ConsoleFilter {
  return {
    levels: overrides.levels ?? EMPTY_FILTER.levels,
    logger: overrides.logger ?? '',
    text: overrides.text ?? '',
    regex: overrides.regex ?? false,
  };
}

class MemoryStorage implements ConsoleStorage {
  readonly items = new Map<string, string>();
  readonly removed: string[] = [];

  getItem(key: string): string | null {
    return this.items.get(key) ?? null;
  }

  setItem(key: string, value: string): void {
    this.items.set(key, value);
  }

  removeItem(key: string): void {
    this.removed.push(key);
    this.items.delete(key);
  }
}

function rawPreset(
  name: unknown = 'preset',
  filterValue: unknown = { levels: ['ERROR'], logger: '', text: '', regex: false },
): Record<string, unknown> {
  return { name, filter: filterValue };
}

function storeRaw(storage: MemoryStorage, value: unknown): void {
  storage.items.set(PRESETS_STORAGE_KEY, typeof value === 'string' ? value : JSON.stringify(value));
}

describe('matchesFilter', () => {
  it('matches every line with the empty filter', () => {
    expect(matchesFilter(line(), EMPTY_FILTER)).toBe(true);
    expect(matchesFilter(line({ level: 'FATAL', message: '' }), EMPTY_FILTER)).toBe(true);
  });

  it('treats an empty level set as all levels and compares levels exactly', () => {
    const errors = filter({ levels: new Set(['ERROR']) });
    expect(matchesFilter(line({ level: 'ERROR', message: 'boom' }), errors)).toBe(true);
    expect(matchesFilter(line({ level: 'INFO', message: 'boom' }), errors)).toBe(false);
    expect(matchesFilter(line({ level: 'error', message: 'boom' }), errors)).toBe(false);
  });

  it('matches logger names case-insensitively as a substring', () => {
    const serverLine = line({ level: 'INFO', message: 'm', loggerName: 'Server Thread' });
    expect(matchesFilter(serverLine, filter({ logger: 'serv' }))).toBe(true);
    expect(matchesFilter(serverLine, filter({ logger: 'THREAD' }))).toBe(true);
    expect(matchesFilter(serverLine, filter({ logger: 'plugin' }))).toBe(false);
    expect(matchesFilter(line(), filter({ logger: 'server' }))).toBe(false);
    expect(matchesFilter(line(), filter({ logger: '' }))).toBe(true);
  });

  it('matches message text case-insensitively as a substring', () => {
    expect(matchesFilter(line(), filter({ text: 'STARTED' }))).toBe(true);
    expect(matchesFilter(line(), filter({ text: 'stopped' }))).toBe(false);
    expect(matchesFilter(line(), filter({ text: '' }))).toBe(true);
  });

  it('treats text as a regular expression when regex is true', () => {
    expect(matchesFilter(line(), filter({ text: '^server\\s+started$', regex: true }))).toBe(true);
    expect(matchesFilter(line(), filter({ text: 'STARTED', regex: true }))).toBe(true);
    expect(matchesFilter(line(), filter({ text: '^stopped', regex: true }))).toBe(false);
  });

  it('fails closed for invalid or over-long regexes', () => {
    const repeated = line({ level: 'INFO', message: 'aaaa' });
    const nestedQuantifier = ['(', 'a', '+', ')', '+', '$'].join('');
    for (const pattern of ['(', 'a'.repeat(257), nestedQuantifier, '(a)\\1', '\\k<name>']) {
      expect(matchesFilter(repeated, filter({ text: pattern, regex: true }))).toBe(false);
    }
  });

  it('requires every non-empty criterion to match', () => {
    const combined = filter({ levels: new Set(['ERROR']), logger: 'srv', text: 'Boom' });
    expect(
      matchesFilter(
        line({ level: 'ERROR', message: 'boom happened', loggerName: 'Srv' }),
        combined,
      ),
    ).toBe(true);
    expect(
      matchesFilter(line({ level: 'WARN', message: 'boom', loggerName: 'Srv' }), combined),
    ).toBe(false);
    expect(
      matchesFilter(line({ level: 'ERROR', message: 'boom', loggerName: 'Other' }), combined),
    ).toBe(false);
    expect(
      matchesFilter(line({ level: 'ERROR', message: 'quiet', loggerName: 'Srv' }), combined),
    ).toBe(false);
  });
});

describe('isValidRegex', () => {
  it('accepts simple patterns', () => {
    for (const pattern of ['ERROR', '^a+b$', '', '\\d{2,4}', '[+*?]+', '(ab)+']) {
      expect(isValidRegex(pattern)).toBe(true);
    }
  });

  it('accepts escaped and class-contained metacharacters', () => {
    for (const pattern of ['\\+', '[+*?]', '[\\1]']) {
      expect(isValidRegex(pattern)).toBe(true);
    }
  });

  it('rejects invalid syntax', () => {
    expect(isValidRegex('(')).toBe(false);
    expect(isValidRegex('[a')).toBe(false);
  });

  it('enforces the 256 character limit', () => {
    expect(isValidRegex('a'.repeat(256))).toBe(true);
    expect(isValidRegex('a'.repeat(257))).toBe(false);
  });

  it('rejects backreferences', () => {
    expect(isValidRegex('(a)\\1')).toBe(false);
    expect(isValidRegex('(?<n>a)\\k<n>')).toBe(false);
  });

  it('rejects nested quantifiers', () => {
    for (const pattern of ['(a+)+', '(?:a*)*', '((ab?)+)+', '(a{1,3})+']) {
      expect(isValidRegex(pattern)).toBe(false);
    }
  });
});

describe('console presets', () => {
  it('returns an empty list when nothing is stored', () => {
    expect(loadPresets(new MemoryStorage())).toEqual([]);
  });

  it('round-trips a saved preset with levels stored as an array', () => {
    const storage = new MemoryStorage();
    const saved = savePreset(storage, 'errors', {
      levels: new Set(['ERROR', 'WARN']),
      logger: 'Server',
      text: 'boom',
      regex: true,
    });
    expect(saved).toHaveLength(1);
    expect(saved[0]?.name).toBe('errors');

    const stored = JSON.parse(storage.items.get(PRESETS_STORAGE_KEY) ?? '[]') as Array<{
      filter: { levels: unknown };
    }>;
    expect(stored[0]?.filter.levels).toEqual(['ERROR', 'WARN']);

    const [loaded] = loadPresets(storage);
    expect(loaded?.name).toBe('errors');
    expect([...(loaded?.filter.levels ?? [])]).toEqual(['ERROR', 'WARN']);
    expect(loaded?.filter.logger).toBe('Server');
    expect(loaded?.filter.text).toBe('boom');
    expect(loaded?.filter.regex).toBe(true);
  });

  it('snapshots the filter it stores', () => {
    const storage = new MemoryStorage();
    const levels = new Set(['ERROR']);
    savePreset(storage, 'snap', { levels, logger: '', text: '', regex: false });
    levels.add('INFO');
    expect([...(loadPresets(storage)[0]?.filter.levels ?? [])]).toEqual(['ERROR']);
  });

  it('replaces a preset with the same name', () => {
    const storage = new MemoryStorage();
    savePreset(storage, 'same', filter({ text: 'first' }));
    savePreset(storage, 'same', filter({ text: 'second' }));
    const presets = loadPresets(storage);
    expect(presets).toHaveLength(1);
    expect(presets[0]?.filter.text).toBe('second');
  });

  it('enforces the 1-32 character name bound', () => {
    const storage = new MemoryStorage();
    expect(savePreset(storage, '', EMPTY_FILTER)).toEqual([]);
    expect(savePreset(storage, 'n'.repeat(33), EMPTY_FILTER)).toEqual([]);
    expect(storage.items.has(PRESETS_STORAGE_KEY)).toBe(false);
    expect(savePreset(storage, 'n', EMPTY_FILTER)).toHaveLength(1);
    expect(savePreset(storage, 'n'.repeat(32), EMPTY_FILTER)).toHaveLength(2);
  });

  it('bounds storage to 20 presets', () => {
    const storage = new MemoryStorage();
    for (let index = 0; index < 20; index += 1) {
      savePreset(storage, `p${index}`, EMPTY_FILTER);
    }
    const result = savePreset(storage, 'overflow', EMPTY_FILTER);
    expect(result).toHaveLength(20);
    expect(result.some((preset) => preset.name === 'overflow')).toBe(false);

    expect(savePreset(storage, 'p0', filter({ text: 'updated' }))).toHaveLength(20);
    expect(loadPresets(storage)[0]?.filter.text).toBe('updated');
  });

  it('deletes presets and removes the key when the last one is gone', () => {
    const storage = new MemoryStorage();
    savePreset(storage, 'a', EMPTY_FILTER);
    savePreset(storage, 'b', EMPTY_FILTER);

    expect(deletePreset(storage, 'a').map((preset) => preset.name)).toEqual(['b']);
    expect(deletePreset(storage, 'missing').map((preset) => preset.name)).toEqual(['b']);
    expect(deletePreset(storage, 'b')).toEqual([]);
    expect(storage.items.has(PRESETS_STORAGE_KEY)).toBe(false);
    expect(storage.removed).toEqual([PRESETS_STORAGE_KEY]);
  });

  it('ignores invalid JSON and non-array values', () => {
    const storage = new MemoryStorage();
    for (const raw of ['not json', 'null', '{}', '"text"', '42']) {
      storage.items.set(PRESETS_STORAGE_KEY, raw);
      expect(loadPresets(storage)).toEqual([]);
    }
  });

  it('ignores invalid entries and keeps valid ones', () => {
    const storage = new MemoryStorage();
    storeRaw(storage, [
      null,
      42,
      'preset',
      rawPreset(''),
      rawPreset('n'.repeat(33)),
      rawPreset(7),
      { name: 'no-filter' },
      rawPreset('levels-not-array', { levels: 'ERROR', logger: '', text: '', regex: false }),
      rawPreset('levels-not-strings', { levels: [1], logger: '', text: '', regex: false }),
      rawPreset('logger-not-string', { levels: [], logger: 1, text: '', regex: false }),
      rawPreset('text-not-string', { levels: [], logger: '', text: null, regex: false }),
      rawPreset('regex-not-boolean', { levels: [], logger: '', text: '', regex: 'false' }),
      rawPreset('filter-null', null),
      rawPreset('valid'),
    ]);
    expect(loadPresets(storage).map((preset) => preset.name)).toEqual(['valid']);
  });

  it('keeps the first preset for a duplicated name', () => {
    const storage = new MemoryStorage();
    storeRaw(storage, [
      rawPreset('dup', { levels: [], logger: '', text: 'first', regex: false }),
      rawPreset('dup', { levels: [], logger: '', text: 'second', regex: false }),
    ]);
    const presets = loadPresets(storage);
    expect(presets).toHaveLength(1);
    expect(presets[0]?.filter.text).toBe('first');
  });

  it('truncates stored lists to 20 presets', () => {
    const storage = new MemoryStorage();
    storeRaw(
      storage,
      Array.from({ length: 25 }, (_, index) => rawPreset(`p${index}`)),
    );
    const presets = loadPresets(storage);
    expect(presets).toHaveLength(20);
    expect(presets[19]?.name).toBe('p19');
  });

  it('treats unreadable storage as empty and does not write over it', () => {
    const writes: string[] = [];
    const storage: ConsoleStorage = {
      getItem: () => {
        throw new Error('denied');
      },
      setItem: () => {
        writes.push('set');
      },
      removeItem: () => {
        writes.push('remove');
      },
    };
    expect(loadPresets(storage)).toEqual([]);
    expect(savePreset(storage, 'x', EMPTY_FILTER)).toEqual([]);
    expect(deletePreset(storage, 'x')).toEqual([]);
    expect(writes).toEqual([]);
  });

  it('returns the stored list when a write fails', () => {
    const raw = JSON.stringify([rawPreset('kept')]);
    const storage: ConsoleStorage = {
      getItem: () => raw,
      setItem: () => {
        throw new Error('quota');
      },
      removeItem: () => {
        throw new Error('blocked');
      },
    };
    expect(savePreset(storage, 'new', EMPTY_FILTER).map((preset) => preset.name)).toEqual(['kept']);
    expect(deletePreset(storage, 'kept').map((preset) => preset.name)).toEqual(['kept']);
  });
});
