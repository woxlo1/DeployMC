/**
 * ANSI SGR parsing for the console view.
 *
 * Server output is untrusted, so this parser only interprets SGR (Select Graphic Rendition)
 * sequences: reset, bold, underline, and standard or bright foreground/background colors.
 * Every other escape sequence is removed from the visible text, unknown SGR codes are ignored
 * without dropping the surrounding text, and the input is bounded so one hostile line cannot
 * produce unbounded output. Runs carry plain text plus a fixed class name; no markup or HTML
 * is ever produced.
 */

export interface AnsiRun {
  readonly text: string;
  readonly className: string | null;
}

const ESCAPE = '\u001b';
const MAX_INPUT_LENGTH = 16_384;
const MAX_RUNS = 512;
const TRUNCATED_TEXT = '...[truncated]';
const DIGITS = /^\d+$/;
const STANDARD_COLORS = [
  'black',
  'red',
  'green',
  'yellow',
  'blue',
  'magenta',
  'cyan',
  'white',
] as const;

interface Style {
  bold: boolean;
  underline: boolean;
  foreground: string | null;
  background: string | null;
}

interface Escape {
  /** Index of the first character after the escape sequence. */
  readonly next: number;
  /** SGR parameter body when the sequence is `ESC[...m`, otherwise null. */
  readonly sgr: string | null;
}

function describeStyle(style: Style): string | null {
  const classes: string[] = [];
  if (style.bold) {
    classes.push('ansi-bold');
  }
  if (style.underline) {
    classes.push('ansi-underline');
  }
  if (style.foreground !== null) {
    classes.push(`ansi-fg-${style.foreground}`);
  }
  if (style.background !== null) {
    classes.push(`ansi-bg-${style.background}`);
  }
  return classes.length === 0 ? null : classes.join(' ');
}

function applyCode(style: Style, code: number): void {
  if (code === 0) {
    style.bold = false;
    style.underline = false;
    style.foreground = null;
    style.background = null;
    return;
  }
  if (code === 1) {
    style.bold = true;
    return;
  }
  if (code === 4) {
    style.underline = true;
    return;
  }
  if (code === 39) {
    style.foreground = null;
    return;
  }
  if (code === 49) {
    style.background = null;
    return;
  }
  if (code >= 30 && code <= 37) {
    style.foreground = STANDARD_COLORS[code - 30] ?? null;
    return;
  }
  if (code >= 90 && code <= 97) {
    const color = STANDARD_COLORS[code - 90];
    if (color !== undefined) {
      style.foreground = `bright-${color}`;
    }
    return;
  }
  if (code >= 40 && code <= 47) {
    style.background = STANDARD_COLORS[code - 40] ?? null;
    return;
  }
  if (code >= 100 && code <= 107) {
    const color = STANDARD_COLORS[code - 100];
    if (color !== undefined) {
      style.background = `bright-${color}`;
    }
  }
}

function applySgr(style: Style, body: string): void {
  // An omitted parameter means zero (reset), matching the ANSI convention.
  const parameters = body.length === 0 ? ['0'] : body.split(';');
  for (const parameter of parameters) {
    if (parameter.length === 0) {
      applyCode(style, 0);
    } else if (DIGITS.test(parameter)) {
      applyCode(style, Number(parameter));
    }
  }
}

function readEscape(input: string, start: number): Escape {
  const second = input.charCodeAt(start + 1);
  if (Number.isNaN(second)) {
    return { next: input.length, sgr: null };
  }
  if (second === 0x5b) {
    // CSI: parameter bytes 0x30-0x3f, intermediate bytes 0x20-0x2f, final byte 0x40-0x7e.
    let index = start + 2;
    while (index < input.length) {
      const code = input.charCodeAt(index);
      if (code >= 0x40 && code <= 0x7e) {
        const sgr = code === 0x6d ? input.slice(start + 2, index) : null;
        return { next: index + 1, sgr };
      }
      if (code < 0x20 || code > 0x3f) {
        // Malformed sequence: stop before the byte so its text is preserved.
        return { next: index, sgr: null };
      }
      index += 1;
    }
    return { next: input.length, sgr: null };
  }
  if (second === 0x5d || second === 0x50 || second === 0x58 || second === 0x5e || second === 0x5f) {
    // String sequences (OSC, DCS, SOS, PM, APC) end at BEL or ST (ESC \).
    let index = start + 2;
    while (index < input.length) {
      const code = input.charCodeAt(index);
      if (code === 0x07) {
        return { next: index + 1, sgr: null };
      }
      if (code === 0x1b && input.charCodeAt(index + 1) === 0x5c) {
        return { next: index + 2, sgr: null };
      }
      index += 1;
    }
    return { next: input.length, sgr: null };
  }
  if (second >= 0x20 && second <= 0x2f) {
    // Escape with an intermediate byte, for example ESC ( B.
    return { next: Math.min(start + 3, input.length), sgr: null };
  }
  return { next: Math.min(start + 2, input.length), sgr: null };
}

/**
 * Splits one console line into styled runs.
 *
 * Input is truncated to 16384 characters and at most 512 runs are returned; a truncated line
 * ends with a `...[truncated]` run. Adjacent text with the same style is merged.
 */
export function parseAnsi(input: string): AnsiRun[] {
  const truncated = input.length > MAX_INPUT_LENGTH;
  const source = truncated ? input.slice(0, MAX_INPUT_LENGTH) : input;
  const runLimit = truncated ? MAX_RUNS - 1 : MAX_RUNS;
  const runs: AnsiRun[] = [];
  const style: Style = { bold: false, underline: false, foreground: null, background: null };

  const push = (text: string): void => {
    if (text.length === 0) {
      return;
    }
    const className = describeStyle(style);
    const last = runs[runs.length - 1];
    if (last !== undefined && last.className === className) {
      runs[runs.length - 1] = { text: last.text + text, className };
      return;
    }
    if (runs.length >= runLimit) {
      return;
    }
    runs.push({ text, className });
  };

  let index = 0;
  while (index < source.length) {
    if (source.charCodeAt(index) === 0x1b) {
      const escape = readEscape(source, index);
      if (escape.sgr !== null) {
        applySgr(style, escape.sgr);
      }
      index = escape.next;
      continue;
    }
    const next = source.indexOf(ESCAPE, index);
    const end = next === -1 ? source.length : next;
    push(source.slice(index, end));
    index = end;
  }

  if (truncated) {
    runs.push({ text: TRUNCATED_TEXT, className: null });
  }
  return runs;
}

/**
 * Removes every escape sequence and returns the visible text.
 *
 * Unlike `parseAnsi` this does not truncate: it is a linear scan used for copy and search.
 */
export function stripAnsi(input: string): string {
  const parts: string[] = [];
  let index = 0;
  while (index < input.length) {
    const next = input.indexOf(ESCAPE, index);
    if (next === -1) {
      parts.push(input.slice(index));
      break;
    }
    if (next > index) {
      parts.push(input.slice(index, next));
    }
    index = readEscape(input, next).next;
  }
  return parts.join('');
}
