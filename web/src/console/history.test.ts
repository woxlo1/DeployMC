import { describe, expect, it } from 'vitest';
import { COMMAND_HISTORY_STORAGE_KEY, CommandHistory, type ConsoleStorage } from './history';

class MemoryStorage implements ConsoleStorage {
  readonly values = new Map<string, string>();

  getItem(key: string): string | null {
    return this.values.get(key) ?? null;
  }

  setItem(key: string, value: string): void {
    this.values.set(key, value);
  }

  removeItem(key: string): void {
    this.values.delete(key);
  }
}

function stored(storage: MemoryStorage): string[] {
  const raw = storage.getItem(COMMAND_HISTORY_STORAGE_KEY);
  return raw === null ? [] : (JSON.parse(raw) as string[]);
}

describe('CommandHistory', () => {
  it('trims commands and persists them under the history key', () => {
    const storage = new MemoryStorage();
    const history = new CommandHistory(storage);
    history.add('  say hello  ');
    expect(history.entries()).toEqual(['say hello']);
    expect(stored(storage)).toEqual(['say hello']);
  });

  it('ignores empty and over-long commands', () => {
    const storage = new MemoryStorage();
    const history = new CommandHistory(storage);
    history.add('');
    history.add('   ');
    history.add('x'.repeat(513));
    history.add('x'.repeat(512));
    expect(history.entries()).toEqual(['x'.repeat(512)]);
  });

  it('keeps the newest command first', () => {
    const history = new CommandHistory(new MemoryStorage());
    history.add('one');
    history.add('two');
    history.add('three');
    expect(history.entries()).toEqual(['three', 'two', 'one']);
  });

  it('moves an existing command to the front instead of duplicating it', () => {
    const history = new CommandHistory(new MemoryStorage());
    history.add('one');
    history.add('two');
    history.add('one');
    expect(history.entries()).toEqual(['one', 'two']);
  });

  it('deduplicates consecutive commands', () => {
    const history = new CommandHistory(new MemoryStorage());
    history.add('list');
    history.add('list');
    expect(history.entries()).toEqual(['list']);
  });

  it('bounds the history to the configured size', () => {
    const storage = new MemoryStorage();
    const history = new CommandHistory(storage, 2);
    history.add('one');
    history.add('two');
    history.add('three');
    expect(history.entries()).toEqual(['three', 'two']);
    expect(stored(storage)).toEqual(['three', 'two']);
  });

  it('restores entries from storage', () => {
    const storage = new MemoryStorage();
    storage.setItem(COMMAND_HISTORY_STORAGE_KEY, JSON.stringify(['older', 'newer']));
    const history = new CommandHistory(storage);
    expect(history.entries()).toEqual(['older', 'newer']);
  });

  it('suggests case-insensitive prefix matches newest first', () => {
    const history = new CommandHistory(new MemoryStorage());
    history.add('Say one');
    history.add('stop');
    history.add('say two');
    expect(history.suggestions('SAY')).toEqual(['say two', 'Say one']);
  });

  it('limits suggestions and returns the newest entries for an empty prefix', () => {
    const history = new CommandHistory(new MemoryStorage());
    history.add('alpha');
    history.add('beta');
    history.add('gamma');
    expect(history.suggestions('', 2)).toEqual(['gamma', 'beta']);
    expect(history.suggestions('a', 1)).toEqual(['alpha']);
    expect(history.suggestions('a', 0)).toEqual([]);
    expect(history.suggestions('missing')).toEqual([]);
  });

  it('ignores corrupt JSON without throwing', () => {
    const storage = new MemoryStorage();
    storage.setItem(COMMAND_HISTORY_STORAGE_KEY, '{not json');
    expect(new CommandHistory(storage).entries()).toEqual([]);
  });

  it('ignores values that are not arrays', () => {
    const storage = new MemoryStorage();
    storage.setItem(COMMAND_HISTORY_STORAGE_KEY, JSON.stringify({ command: 'list' }));
    expect(new CommandHistory(storage).entries()).toEqual([]);
  });

  it('filters invalid, duplicate and over-long stored entries', () => {
    const storage = new MemoryStorage();
    storage.setItem(
      COMMAND_HISTORY_STORAGE_KEY,
      JSON.stringify(['list', 42, null, '', 'list', 'x'.repeat(513), '  say hi  ']),
    );
    expect(new CommandHistory(storage).entries()).toEqual(['list', 'say hi']);
  });

  it('bounds restored entries to the configured size', () => {
    const storage = new MemoryStorage();
    storage.setItem(COMMAND_HISTORY_STORAGE_KEY, JSON.stringify(['one', 'two', 'three']));
    expect(new CommandHistory(storage, 2).entries()).toEqual(['one', 'two']);
  });

  it('clears the stored history', () => {
    const storage = new MemoryStorage();
    const history = new CommandHistory(storage);
    history.add('list');
    history.clear();
    expect(history.entries()).toEqual([]);
    expect(storage.getItem(COMMAND_HISTORY_STORAGE_KEY)).toBeNull();
  });

  it('survives unavailable storage', () => {
    const failing: ConsoleStorage = {
      getItem: () => {
        throw new Error('blocked');
      },
      setItem: () => {
        throw new Error('blocked');
      },
      removeItem: () => {
        throw new Error('blocked');
      },
    };
    const history = new CommandHistory(failing);
    expect(history.entries()).toEqual([]);
    expect(() => history.add('list')).not.toThrow();
    expect(history.entries()).toEqual(['list']);
    expect(() => history.clear()).not.toThrow();
  });
});
