import { describe, expect, it } from 'vitest';
import { parseAnsi, stripAnsi } from './ansi';

const ESC = '\u001b';

function sgr(body: string): string {
  return `${ESC}[${body}m`;
}

describe('parseAnsi', () => {
  it('returns no runs for empty input', () => {
    expect(parseAnsi('')).toEqual([]);
  });

  it('returns plain text as one unclassified run', () => {
    expect(parseAnsi('hello world')).toEqual([{ text: 'hello world', className: null }]);
  });

  it('applies standard foreground and background colors', () => {
    expect(parseAnsi(`${sgr('31')}red${sgr('0')}plain`)).toEqual([
      { text: 'red', className: 'ansi-fg-red' },
      { text: 'plain', className: null },
    ]);
    expect(parseAnsi(`${sgr('44')}bg`)).toEqual([{ text: 'bg', className: 'ansi-bg-blue' }]);
  });

  it('applies bright colors', () => {
    expect(parseAnsi(`${sgr('91')}x`)).toEqual([{ text: 'x', className: 'ansi-fg-bright-red' }]);
    expect(parseAnsi(`${sgr('107')}x`)).toEqual([{ text: 'x', className: 'ansi-bg-bright-white' }]);
  });

  it('resets foreground and background independently', () => {
    expect(parseAnsi(`${sgr('91')}x${sgr('39')}y`)).toEqual([
      { text: 'x', className: 'ansi-fg-bright-red' },
      { text: 'y', className: null },
    ]);
    expect(parseAnsi(`${sgr('101')}x${sgr('49')}y`)).toEqual([
      { text: 'x', className: 'ansi-bg-bright-red' },
      { text: 'y', className: null },
    ]);
    // Resetting only the foreground keeps the background, and equal styles merge.
    expect(parseAnsi(`${sgr('42')}x${sgr('39')}y`)).toEqual([
      { text: 'xy', className: 'ansi-bg-green' },
    ]);
  });

  it('combines bold, underline, and colors in a stable order', () => {
    expect(parseAnsi(`${sgr('4;1;31;42')}x`)).toEqual([
      { text: 'x', className: 'ansi-bold ansi-underline ansi-fg-red ansi-bg-green' },
    ]);
  });

  it('resets every attribute on code zero', () => {
    expect(parseAnsi(`${sgr('1;4;31;42')}a${sgr('0')}b`)).toEqual([
      { text: 'a', className: 'ansi-bold ansi-underline ansi-fg-red ansi-bg-green' },
      { text: 'b', className: null },
    ]);
  });

  it('treats an omitted parameter as reset', () => {
    expect(parseAnsi(`${sgr('31')}a${sgr('')}b`)).toEqual([
      { text: 'a', className: 'ansi-fg-red' },
      { text: 'b', className: null },
    ]);
  });

  it('ignores unknown codes but keeps the text', () => {
    expect(parseAnsi(`${sgr('5;999;38;5;196')}text`)).toEqual([{ text: 'text', className: null }]);
  });

  it('ignores malformed parameters', () => {
    expect(parseAnsi(`${sgr('31:1;42')}text`)).toEqual([
      { text: 'text', className: 'ansi-bg-green' },
    ]);
    expect(parseAnsi(`${sgr('31:1')}text`)).toEqual([{ text: 'text', className: null }]);
  });

  it('strips non-SGR CSI sequences', () => {
    expect(parseAnsi(`${ESC}[2K${ESC}[1A${ESC}[?25ltext`)).toEqual([
      { text: 'text', className: null },
    ]);
  });

  it('strips OSC sequences terminated by BEL or ST', () => {
    expect(parseAnsi(`${ESC}]0;title\u0007a${ESC}]8;;http://example.invalid${ESC}\\b`)).toEqual([
      { text: 'ab', className: null },
    ]);
  });

  it('strips two-character and intermediate escapes', () => {
    expect(parseAnsi(`${ESC}(B${ESC}7text`)).toEqual([{ text: 'text', className: null }]);
  });

  it('strips an incomplete trailing escape', () => {
    expect(parseAnsi(`text${ESC}[31`)).toEqual([{ text: 'text', className: null }]);
    expect(parseAnsi(`text${ESC}`)).toEqual([{ text: 'text', className: null }]);
  });

  it('preserves text after a malformed CSI sequence', () => {
    expect(parseAnsi(`${ESC}[31\ntext`)).toEqual([{ text: '\ntext', className: null }]);
  });

  it('merges adjacent runs with the same class', () => {
    expect(parseAnsi(`a${sgr('0')}b`)).toEqual([{ text: 'ab', className: null }]);
    expect(parseAnsi(`${sgr('31')}a${sgr('31')}b`)).toEqual([
      { text: 'ab', className: 'ansi-fg-red' },
    ]);
  });

  it('does not merge runs with different classes', () => {
    expect(parseAnsi(`${sgr('31')}a${sgr('32')}b`)).toEqual([
      { text: 'a', className: 'ansi-fg-red' },
      { text: 'b', className: 'ansi-fg-green' },
    ]);
  });

  it('bounds input to 16384 characters and appends the truncation marker', () => {
    const runs = parseAnsi('a'.repeat(16_385));
    expect(runs).toHaveLength(2);
    expect(runs[0]?.text).toHaveLength(16_384);
    expect(runs[1]).toEqual({ text: '...[truncated]', className: null });
  });

  it('does not mark input at exactly the bound', () => {
    const runs = parseAnsi('a'.repeat(16_384));
    expect(runs).toHaveLength(1);
    expect(runs[0]?.text).toHaveLength(16_384);
  });

  it('does not leak an escape sequence split by truncation', () => {
    const runs = parseAnsi(`${'a'.repeat(16_380)}${sgr('31')}`);
    expect(runs).toHaveLength(2);
    expect(runs[0]?.text).toBe('a'.repeat(16_380));
    expect(runs[1]).toEqual({ text: '...[truncated]', className: null });
    expect(runs.some((run) => run.text.includes(ESC))).toBe(false);
  });

  it('returns at most 512 runs', () => {
    const segments = Array.from(
      { length: 600 },
      (_, index) => `${sgr(index % 2 === 0 ? '31' : '32')}x`,
    );
    const runs = parseAnsi(segments.join(''));
    expect(runs).toHaveLength(512);
    // Once the cap is reached, same-class text still merges into the last run.
    expect(runs.every((run) => /^x+$/.test(run.text))).toBe(true);
    expect(runs[0]?.className).toBe('ansi-fg-red');
    expect(runs[511]?.className).toBe('ansi-fg-green');
  });

  it('reserves the final run for the truncation marker at the run bound', () => {
    const segments = Array.from(
      { length: 600 },
      (_, index) => `${sgr(index % 2 === 0 ? '31' : '32')}x`,
    );
    const prefix = segments.join('');
    const runs = parseAnsi(prefix + 'a'.repeat(16_385 - prefix.length));
    expect(runs).toHaveLength(512);
    expect(runs[511]).toEqual({ text: '...[truncated]', className: null });
    expect(runs.slice(0, 511).every((run) => run.className !== null)).toBe(true);
    expect(runs.slice(0, 511).every((run) => /^x+$/.test(run.text))).toBe(true);
  });

  it('never produces markup or HTML', () => {
    expect(parseAnsi('<b>hi</b>')).toEqual([{ text: '<b>hi</b>', className: null }]);
    for (const run of parseAnsi(`${sgr('1;31')}<script>alert(1)</script>`)) {
      expect(run.className === null || /^ansi-[a-z -]+$/.test(run.className)).toBe(true);
      expect(run.text).toBe('<script>alert(1)</script>');
    }
  });
});

describe('stripAnsi', () => {
  it('returns plain text unchanged', () => {
    expect(stripAnsi('plain text')).toBe('plain text');
    expect(stripAnsi('')).toBe('');
  });

  it('removes SGR and other CSI sequences', () => {
    expect(stripAnsi(`${sgr('31')}red${sgr('0')} ${ESC}[2Kdone`)).toBe('red done');
  });

  it('removes OSC and incomplete escapes', () => {
    expect(stripAnsi(`${ESC}]0;t\u0007x${ESC}[1`)).toBe('x');
    expect(stripAnsi(`x${ESC}`)).toBe('x');
  });

  it('preserves text after a malformed CSI sequence', () => {
    expect(stripAnsi(`${ESC}[31\ntext`)).toBe('\ntext');
  });
});
