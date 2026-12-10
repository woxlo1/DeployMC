/**
 * Client-side console filtering and saved presets.
 *
 * A filter narrows console lines by level, logger name, and message text. Regex filters are
 * validated before use: an invalid, over-long, or potentially catastrophic pattern matches
 * nothing rather than everything (fail closed). Presets live in a caller-supplied storage
 * (normally `window.localStorage`) under one key, bounded to 20 entries; corrupted storage is
 * treated as empty and never throws.
 */
import type { ConsoleLine } from '../events/console';

export interface ConsoleFilter {
  readonly levels: ReadonlySet<string>;
  readonly logger: string;
  readonly text: string;
  readonly regex: boolean;
}

export const EMPTY_FILTER: ConsoleFilter = {
  levels: new Set<string>(),
  logger: '',
  text: '',
  regex: false,
};

export interface ConsoleStorage {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
  removeItem(key: string): void;
}

export interface SavedPreset {
  readonly name: string;
  readonly filter: ConsoleFilter;
}

export const PRESETS_STORAGE_KEY = 'deploymc.console.presets';

const MAX_REGEX_LENGTH = 256;
const MAX_PRESETS = 20;
const MIN_NAME_LENGTH = 1;
const MAX_NAME_LENGTH = 32;

/**
 * Returns true when a regex is safe to evaluate.
 *
 * A pattern is accepted only when it is at most 256 characters, contains no backreference, no
 * quantified group whose body is itself quantified, and compiles. The complexity check mirrors
 * the server's filter language (`LogFilterParser`) conservatively; it is a strict-limit
 * mitigation, not a proof of linear-time matching.
 */
export function isValidRegex(pattern: string): boolean {
  if (pattern.length > MAX_REGEX_LENGTH) {
    return false;
  }
  if (hasBackreference(pattern) || hasNestedQuantifier(pattern)) {
    return false;
  }
  try {
    new RegExp(pattern);
    return true;
  } catch {
    return false;
  }
}

function hasBackreference(pattern: string): boolean {
  let escaped = false;
  let inClass = false;
  for (let index = 0; index < pattern.length; index += 1) {
    const character = pattern.charAt(index);
    if (escaped) {
      if (!inClass) {
        if (character >= '1' && character <= '9') {
          return true;
        }
        if (character === 'k' && pattern.charAt(index + 1) === '<') {
          return true;
        }
      }
      escaped = false;
      continue;
    }
    if (character === '\\') {
      escaped = true;
    } else if (character === '[') {
      inClass = true;
    } else if (character === ']') {
      inClass = false;
    }
  }
  return false;
}

/** Rejects a quantified group whose body is itself quantified, for example `((a+)+)$`. */
function hasNestedQuantifier(pattern: string): boolean {
  const outerQuantified: boolean[] = [];
  let inClass = false;
  let escaped = false;
  let currentQuantified = false;
  for (let index = 0; index < pattern.length; index += 1) {
    const character = pattern.charAt(index);
    if (escaped) {
      escaped = false;
      continue;
    }
    if (character === '\\') {
      escaped = true;
      continue;
    }
    if (inClass) {
      if (character === ']') {
        inClass = false;
      }
      continue;
    }
    if (character === '[') {
      inClass = true;
    } else if (character === '(') {
      outerQuantified.push(currentQuantified);
      currentQuantified = false;
    } else if (character === ')') {
      const innerQuantified = currentQuantified;
      currentQuantified = outerQuantified.pop() ?? false;
      if (innerQuantified && isQuantifierStart(pattern.charAt(index + 1))) {
        return true;
      }
      currentQuantified = true;
    } else if (isQuantifierStart(character)) {
      currentQuantified = true;
    }
  }
  return false;
}

function isQuantifierStart(character: string): boolean {
  return character === '+' || character === '*' || character === '{' || character === '?';
}

/**
 * Returns true when a line satisfies every active criterion.
 *
 * An empty level set means all levels, and levels are compared exactly (the UI supplies
 * canonical level names). Logger and text are case-insensitive; with `regex` set the text is a
 * case-insensitive regular expression. An invalid or over-long regex matches nothing.
 */
export function matchesFilter(line: ConsoleLine, filter: ConsoleFilter): boolean {
  const { level, message, loggerName } = line.payload;
  if (filter.levels.size > 0 && !filter.levels.has(level)) {
    return false;
  }
  if (
    filter.logger.length > 0 &&
    !(loggerName ?? '').toLowerCase().includes(filter.logger.toLowerCase())
  ) {
    return false;
  }
  if (filter.text.length === 0) {
    return true;
  }
  if (!filter.regex) {
    return message.toLowerCase().includes(filter.text.toLowerCase());
  }
  if (!isValidRegex(filter.text)) {
    return false;
  }
  try {
    return new RegExp(filter.text, 'i').test(message);
  } catch {
    return false;
  }
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function isValidName(value: unknown): value is string {
  return (
    typeof value === 'string' && value.length >= MIN_NAME_LENGTH && value.length <= MAX_NAME_LENGTH
  );
}

function parseFilter(value: unknown): ConsoleFilter | null {
  if (!isRecord(value)) {
    return null;
  }
  const { levels, logger, text, regex } = value;
  if (!Array.isArray(levels) || !levels.every((level) => typeof level === 'string')) {
    return null;
  }
  if (typeof logger !== 'string' || typeof text !== 'string' || typeof regex !== 'boolean') {
    return null;
  }
  return { levels: new Set(levels as string[]), logger, text, regex };
}

function parsePreset(value: unknown): SavedPreset | null {
  if (!isRecord(value) || !isValidName(value.name)) {
    return null;
  }
  const filter = parseFilter(value.filter);
  return filter === null ? null : { name: value.name, filter };
}

function serializePresets(presets: readonly SavedPreset[]): string {
  return JSON.stringify(
    presets.map((preset) => ({
      name: preset.name,
      filter: {
        levels: [...preset.filter.levels],
        logger: preset.filter.logger,
        text: preset.filter.text,
        regex: preset.filter.regex,
      },
    })),
  );
}

function snapshotFilter(filter: ConsoleFilter): ConsoleFilter {
  return {
    levels: new Set(filter.levels),
    logger: filter.logger,
    text: filter.text,
    regex: filter.regex,
  };
}

/** Returns null when storage cannot be read, so callers never overwrite unknown data. */
function readPresets(storage: ConsoleStorage): SavedPreset[] | null {
  let raw: string | null;
  try {
    raw = storage.getItem(PRESETS_STORAGE_KEY);
  } catch {
    return null;
  }
  if (raw === null) {
    return [];
  }
  let value: unknown;
  try {
    value = JSON.parse(raw);
  } catch {
    return [];
  }
  if (!Array.isArray(value)) {
    return [];
  }
  const presets: SavedPreset[] = [];
  const names = new Set<string>();
  for (const entry of value) {
    if (presets.length >= MAX_PRESETS) {
      break;
    }
    const preset = parsePreset(entry);
    if (preset === null || names.has(preset.name)) {
      continue;
    }
    names.add(preset.name);
    presets.push(preset);
  }
  return presets;
}

function writePresets(storage: ConsoleStorage, presets: readonly SavedPreset[]): boolean {
  try {
    if (presets.length === 0) {
      storage.removeItem(PRESETS_STORAGE_KEY);
    } else {
      storage.setItem(PRESETS_STORAGE_KEY, serializePresets(presets));
    }
    return true;
  } catch {
    return false;
  }
}

/** Reads saved presets. Invalid JSON, invalid entries, and storage errors yield an empty list. */
export function loadPresets(storage: ConsoleStorage): SavedPreset[] {
  return readPresets(storage) ?? [];
}

/**
 * Adds or replaces a preset, returning the stored list.
 *
 * Names must be 1-32 characters. When 20 presets exist, a new name is not added; an existing
 * name is still replaced. A storage read or write failure leaves storage untouched and returns
 * an empty or unchanged list.
 */
export function savePreset(
  storage: ConsoleStorage,
  name: string,
  filter: ConsoleFilter,
): SavedPreset[] {
  const current = readPresets(storage);
  if (current === null || !isValidName(name)) {
    return current ?? [];
  }
  const existing = current.findIndex((preset) => preset.name === name);
  let next: SavedPreset[];
  if (existing >= 0) {
    next = current.map((preset, index) =>
      index === existing ? { name, filter: snapshotFilter(filter) } : preset,
    );
  } else if (current.length < MAX_PRESETS) {
    next = [...current, { name, filter: snapshotFilter(filter) }];
  } else {
    return current;
  }
  return writePresets(storage, next) ? next : current;
}

/** Removes a preset by name, returning the stored list. Unknown names are a no-op. */
export function deletePreset(storage: ConsoleStorage, name: string): SavedPreset[] {
  const current = readPresets(storage);
  if (current === null) {
    return [];
  }
  const next = current.filter((preset) => preset.name !== name);
  if (next.length === current.length) {
    return current;
  }
  return writePresets(storage, next) ? next : current;
}
