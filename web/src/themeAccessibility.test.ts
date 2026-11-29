import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { describe, expect, it } from 'vitest';

const CSS = readFileSync(resolve(process.cwd(), 'src/index.css'), 'utf8');

function block(selector: string): string {
  const start = CSS.indexOf(`${selector} {`);
  if (start < 0) {
    throw new Error(`Missing CSS block: ${selector}`);
  }
  const end = CSS.indexOf('}', start);
  return CSS.slice(start, end);
}

function token(source: string, name: string): string {
  const match = source.match(new RegExp(`${name}:\\s*(#[0-9a-fA-F]{6})\\s*;`));
  if (match === null) {
    throw new Error(`Missing token: ${name}`);
  }
  return match[1] as string;
}

function luminance(hex: string): number {
  const channels = hex
    .slice(1)
    .match(/../g)
    ?.map((part) => parseInt(part, 16) / 255);
  if (channels === undefined || channels.length !== 3) {
    throw new Error(`Invalid hex color: ${hex}`);
  }
  const linear = channels.map((channel) =>
    channel <= 0.03928 ? channel / 12.92 : ((channel + 0.055) / 1.055) ** 2.4,
  );
  return 0.2126 * (linear[0] ?? 0) + 0.7152 * (linear[1] ?? 0) + 0.0722 * (linear[2] ?? 0);
}

function contrastRatio(foreground: string, background: string): number {
  const light = Math.max(luminance(foreground), luminance(background));
  const dark = Math.min(luminance(foreground), luminance(background));
  return (light + 0.05) / (dark + 0.05);
}

const TEXT_AA = 4.5;
const NON_TEXT_AA = 3;

const THEMES = [
  {
    name: 'light',
    source: block(':root'),
    expected: {
      bg: '#f5f6f8',
      surface: '#ffffff',
      'surface-alt': '#eef1f6',
      text: '#1f2430',
      muted: '#566174',
      accent: '#2457b8',
      'accent-contrast': '#ffffff',
      danger: '#a4262c',
      warning: '#8a5a00',
      success: '#1b6b3a',
      focus: '#0b5fff',
    },
  },
  {
    name: 'dark',
    source: block(":root[data-theme='dark']"),
    expected: {
      bg: '#14161c',
      surface: '#1d2029',
      'surface-alt': '#262a35',
      text: '#e6e8ee',
      muted: '#aeb6c6',
      accent: '#7aa7ff',
      'accent-contrast': '#101828',
      danger: '#ff9b9b',
      warning: '#ffd08a',
      success: '#8fd6a8',
      focus: '#9dc0ff',
    },
  },
] as const;

describe('theme accessibility tokens', () => {
  for (const theme of THEMES) {
    it(`meets WCAG AA ratios for the ${theme.name} theme`, () => {
      const values = Object.fromEntries(
        Object.keys(theme.expected).map((name) => [
          name,
          token(theme.source, `--dm-color-${name}`),
        ]),
      ) as Record<keyof typeof theme.expected, string>;

      for (const name of Object.keys(theme.expected) as Array<keyof typeof theme.expected>) {
        expect(values[name], `${theme.name}/${name}`).toBe(theme.expected[name]);
      }

      for (const background of ['bg', 'surface', 'surface-alt'] as const) {
        expect(
          contrastRatio(values.text, values[background]),
          `${background}/text`,
        ).toBeGreaterThanOrEqual(TEXT_AA);
      }
      expect(contrastRatio(values.muted, values.surface)).toBeGreaterThanOrEqual(TEXT_AA);
      for (const status of ['danger', 'warning', 'success'] as const) {
        expect(
          contrastRatio(values[status], values.surface),
          `${status}/surface`,
        ).toBeGreaterThanOrEqual(TEXT_AA);
      }
      expect(contrastRatio(values['accent-contrast'], values.accent)).toBeGreaterThanOrEqual(
        TEXT_AA,
      );
      expect(contrastRatio(values.focus, values.bg)).toBeGreaterThanOrEqual(NON_TEXT_AA);
    });
  }

  it('keeps a visible focus indicator', () => {
    expect(block(':focus-visible')).toContain('outline: 0.1875rem solid var(--dm-color-focus)');
  });

  it('honors prefers-reduced-motion', () => {
    const start = CSS.indexOf('@media (prefers-reduced-motion: reduce) {');
    expect(start).toBeGreaterThanOrEqual(0);
    const reduced = CSS.slice(start, CSS.indexOf('}', start));
    expect(reduced).toContain('scroll-behavior: auto !important');
    expect(reduced).toContain('transition-duration: 0.01ms !important');
    expect(reduced).toContain('animation-duration: 0.01ms !important');
    expect(reduced).toContain('animation-iteration-count: 1 !important');
  });
});
