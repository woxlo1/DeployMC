import { describe, expect, it, vi } from 'vitest';
import {
  createTranslator,
  detectLocale,
  getLoadedCatalog,
  isLocale,
  isUserLocale,
  loadLocale,
  SUPPORTED_LOCALES,
  TEST_LOCALES,
  USER_LOCALES,
} from './index';
import { FORMAT_KEYS } from './keys';

describe('translation catalog', () => {
  it('loads non-English catalogs on demand', async () => {
    expect(getLoadedCatalog('ja')).toBeUndefined();

    const catalog = await loadLocale('ja');

    expect(catalog['app.status.preAlpha']).toBe('プレアルファ：基盤開発中です。');
    expect(getLoadedCatalog('ja')).toBe(catalog);
  });

  it('excludes metadata entries from every catalog', async () => {
    for (const locale of SUPPORTED_LOCALES) {
      const catalog = await loadLocale(locale);
      expect(Object.keys(catalog).some((key) => key.startsWith('@'))).toBe(false);
    }
  });

  it('translates simple messages', async () => {
    await loadLocale('ja');

    expect(createTranslator('en')('app.title')).toBe('DeployMC');
    expect(createTranslator('ja')('app.status.preAlpha')).toBe('プレアルファ：基盤開発中です。');
  });

  it('formats English plural categories', () => {
    const t = createTranslator('en');

    expect(t('app.plugins.count', { count: 1 })).toBe('1 plugin');
    expect(t('app.plugins.count', { count: 2 })).toBe('2 plugins');
  });

  it('formats Japanese plural categories', async () => {
    await loadLocale('ja');

    expect(createTranslator('ja')('app.plugins.count', { count: 2 })).toBe('2 個のプラグイン');
  });

  it('falls back to a cataloged generic message and reports missing keys in development', () => {
    const warn = vi.spyOn(console, 'warn').mockImplementation(() => {});

    expect(createTranslator('en')('app.missing')).toBe('Message unavailable');

    const meta = import.meta as ImportMeta & { env?: { DEV?: boolean } };
    if (meta.env?.DEV === true) {
      expect(warn).toHaveBeenCalledWith('[i18n] Missing message key "app.missing" for locale "en"');
    }
    warn.mockRestore();
  });

  it('rejects plural formatting without a numeric value', () => {
    expect(() => createTranslator('en')('app.plugins.count')).toThrow(
      'Plural value for "count" must be a finite number',
    );
  });
});

describe('locale-aware formatting', () => {
  it('formats dates, times, numbers, and relative values with Intl', async () => {
    const en = createTranslator('en');
    const instant = '2026-11-28T01:02:03Z';

    expect(en(FORMAT_KEYS.date, { value: instant })).toMatch(/Nov 28, 2026/);
    expect(en(FORMAT_KEYS.time, { value: instant })).toMatch(/1:02/);
    expect(en(FORMAT_KEYS.number, { value: 1234.5 })).toMatch(/1,234\.5/);
    expect(en(FORMAT_KEYS.relative, { value: -2 })).toMatch(/2 days ago/);

    await loadLocale('ja');
    const ja = createTranslator('ja');

    expect(ja(FORMAT_KEYS.number, { value: 1234.5 })).toMatch(/1,234\.5/);
    expect(ja(FORMAT_KEYS.relative, { value: -2 })).not.toBe(
      en(FORMAT_KEYS.relative, { value: -2 }),
    );
  });

  it('derives test-only pseudo and RTL catalogs from English', async () => {
    const pseudo = await loadLocale('pseudo');
    const rtl = await loadLocale('rtl');

    expect(pseudo['app.title']).toContain('···');
    expect(pseudo['app.plugins.count']).toContain('{count, plural,');
    expect(rtl['app.title']).toContain('\u200f');
    expect(createTranslator('rtl')('app.plugins.count', { count: 2 })).toContain('2');
  });
});

describe('locale helpers', () => {
  it('detects Japanese variants and falls back to English', () => {
    expect(detectLocale('ja-JP')).toBe('ja');
    expect(detectLocale('JA')).toBe('ja');
    expect(detectLocale('en-GB')).toBe('en');
    expect(detectLocale('fr-FR')).toBe('en');
  });

  it('keeps test locales out of the user-facing locale set', () => {
    expect(USER_LOCALES).toEqual(['en', 'ja']);
    expect(TEST_LOCALES).toEqual(['pseudo', 'rtl']);
    expect(isLocale('en')).toBe(true);
    expect(isLocale('pseudo')).toBe(true);
    expect(isUserLocale('ja')).toBe(true);
    expect(isUserLocale('rtl')).toBe(false);
    expect(isLocale('fr')).toBe(false);
    expect(isLocale(null)).toBe(false);
  });
});
