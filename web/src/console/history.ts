/**
 * Persisted console command history.
 *
 * The history is best-effort: unreadable or corrupt storage is ignored, and a failed write never
 * breaks the console session. Only trimmed commands between 1 and 512 characters are stored.
 */

export interface ConsoleStorage {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
  removeItem(key: string): void;
}

export const COMMAND_HISTORY_STORAGE_KEY = 'deploymc.console.history';

const MAX_COMMAND_LENGTH = 512;

function isCommand(value: unknown): value is string {
  return typeof value === 'string' && value.length >= 1 && value.length <= MAX_COMMAND_LENGTH;
}

export class CommandHistory {
  private readonly storage: ConsoleStorage;
  private readonly maxEntries: number;
  private items: string[];

  constructor(storage: ConsoleStorage, maxEntries = 100) {
    this.storage = storage;
    this.maxEntries = Number.isFinite(maxEntries)
      ? Math.max(1, Math.floor(maxEntries))
      : Number.MAX_SAFE_INTEGER;
    this.items = this.load();
  }

  private load(): string[] {
    let raw: string | null;
    try {
      raw = this.storage.getItem(COMMAND_HISTORY_STORAGE_KEY);
    } catch {
      return [];
    }
    if (raw === null) {
      return [];
    }

    let parsed: unknown;
    try {
      parsed = JSON.parse(raw);
    } catch {
      return [];
    }
    if (!Array.isArray(parsed)) {
      return [];
    }

    const items: string[] = [];
    for (const value of parsed) {
      if (typeof value !== 'string') {
        continue;
      }
      const command = value.trim();
      if (!isCommand(command) || items.includes(command)) {
        continue;
      }
      items.push(command);
      if (items.length >= this.maxEntries) {
        break;
      }
    }
    return items;
  }

  private persist(): void {
    try {
      this.storage.setItem(COMMAND_HISTORY_STORAGE_KEY, JSON.stringify(this.items));
    } catch {
      // History is best-effort; the in-memory list still works for this session.
    }
  }

  /** Records a command, moving an existing entry to the front. */
  add(command: string): void {
    const trimmed = command.trim();
    if (!isCommand(trimmed)) {
      return;
    }
    const existing = this.items.indexOf(trimmed);
    if (existing !== -1) {
      this.items.splice(existing, 1);
    }
    this.items.unshift(trimmed);
    if (this.items.length > this.maxEntries) {
      this.items.length = this.maxEntries;
    }
    this.persist();
  }

  /** Returns a snapshot of the history, newest first. */
  entries(): readonly string[] {
    return this.items.slice();
  }

  /** Returns case-insensitive prefix matches in newest-first order. */
  suggestions(prefix: string, limit = 5): string[] {
    if (!Number.isFinite(limit) || limit <= 0) {
      return [];
    }
    const max = Math.floor(limit);
    const needle = prefix.toLowerCase();
    const matches: string[] = [];
    for (const command of this.items) {
      if (!command.toLowerCase().startsWith(needle)) {
        continue;
      }
      matches.push(command);
      if (matches.length >= max) {
        break;
      }
    }
    return matches;
  }

  /** Removes the stored history. */
  clear(): void {
    this.items = [];
    try {
      this.storage.removeItem(COMMAND_HISTORY_STORAGE_KEY);
    } catch {
      // Ignore unavailable storage.
    }
  }
}
