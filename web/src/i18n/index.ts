import en from '../locales/en.json';
import { FORMAT_KEYS } from './keys';
import { pseudoLocalize } from './pseudo';

export const SUPPORTED_LOCALES = ['en', 'ja', 'pseudo', 'rtl'] as const;
export const USER_LOCALES = ['en', 'ja'] as const;
export const TEST_LOCALES = ['pseudo', 'rtl'] as const;

export type UserLocale = (typeof USER_LOCALES)[number];
export type Locale = (typeof SUPPORTED_LOCALES)[number];

type RawCatalog = Record<string, unknown>;

export type Catalog = Readonly<Record<string, string>>;

export type TranslationValues = Readonly<Record<string, string | number>>;

const PLURAL_PATTERN = /\{(\w+),\s*plural,\s*((?:[^{}]|\{[^{}]*\})*)\}/g;
const BRANCH_PATTERN = /(\w+)\s*\{([^{}]*)\}/g;
const DIRECTIVE_PATTERN = /\{(\w+),\s*(date|time|number|relative)(?:,\s*([\w-]+))?\}/g;
const INTERPOLATION_PATTERN = /\{(\w+)\}/g;

const LOCALE_TAGS: Readonly<Record<Locale, string>> = {
  en: 'en-US',
  ja: 'ja-JP',
  pseudo: 'en-US',
  rtl: 'ar-EG',
};

const DATE_STYLES = new Set(['full', 'long', 'medium', 'short']);
const TIME_STYLES = new Set(['full', 'long', 'medium', 'short']);
const RELATIVE_UNITS = new Set([
  'year',
  'quarter',
  'month',
  'week',
  'day',
  'hour',
  'minute',
  'second',
]);

function toCatalog(raw: RawCatalog): Catalog {
  const entries = Object.entries(raw).filter(
    (entry): entry is [string, string] => !entry[0].startsWith('@') && typeof entry[1] === 'string',
  );
  return Object.freeze(Object.fromEntries(entries));
}

const enCatalog = toCatalog(en as RawCatalog);
const catalogs = new Map<Locale, Catalog>([['en', enCatalog]]);

function deriveTestCatalog(locale: 'pseudo' | 'rtl'): Catalog {
  const marker = locale === 'rtl' ? '\u200f' : '';
  return Object.freeze(
    Object.fromEntries(
      Object.entries(enCatalog).map(([key, message]) => [
        key,
        `${marker}${pseudoLocalize(message)}${marker}`,
      ]),
    ),
  );
}

/** Loads a catalog on demand. English is bundled; other user catalogs become separate chunks. */
export async function loadLocale(locale: Locale): Promise<Catalog> {
  const cached = catalogs.get(locale);
  if (cached !== undefined) {
    return cached;
  }

  let catalog: Catalog;
  if (locale === 'ja') {
    const module = await import('../locales/ja.json');
    catalog = toCatalog(module.default as RawCatalog);
  } else if (locale === 'pseudo' || locale === 'rtl') {
    catalog = deriveTestCatalog(locale);
  } else {
    catalog = enCatalog;
  }

  catalogs.set(locale, Object.freeze(catalog));
  return catalog;
}

/** Returns a catalog only when it has already been loaded by `loadLocale`. */
export function getLoadedCatalog(locale: Locale): Catalog | undefined {
  return catalogs.get(locale);
}

export function isLocale(value: string | null): value is Locale {
  return value !== null && (SUPPORTED_LOCALES as readonly string[]).includes(value);
}

export function isUserLocale(value: string | null): value is UserLocale {
  return value !== null && (USER_LOCALES as readonly string[]).includes(value);
}

export function detectLocale(language: string): UserLocale {
  return language.toLowerCase().startsWith('ja') ? 'ja' : 'en';
}

export function getLocaleTag(locale: Locale): string {
  return LOCALE_TAGS[locale];
}

function toInstant(value: string | number): Date | null {
  const instant = new Date(value);
  return Number.isNaN(instant.getTime()) ? null : instant;
}

function toFiniteNumber(value: string | number): number | null {
  const numeric = typeof value === 'number' ? value : Number(value.trim());
  return Number.isFinite(numeric) ? numeric : null;
}

function formatDate(locale: Locale, value: string | number, option?: string): string | null {
  const instant = toInstant(value);
  if (instant === null) {
    return null;
  }
  const style = option !== undefined && DATE_STYLES.has(option) ? option : 'medium';
  return new Intl.DateTimeFormat(getLocaleTag(locale), {
    dateStyle: style as 'full' | 'long' | 'medium' | 'short',
    timeZone: 'UTC',
  }).format(instant);
}

function formatTime(locale: Locale, value: string | number, option?: string): string | null {
  const instant = toInstant(value);
  if (instant === null) {
    return null;
  }
  const style = option !== undefined && TIME_STYLES.has(option) ? option : 'short';
  return new Intl.DateTimeFormat(getLocaleTag(locale), {
    timeStyle: style as 'full' | 'long' | 'medium' | 'short',
    timeZone: 'UTC',
  }).format(instant);
}

function formatNumber(locale: Locale, value: string | number, option?: string): string | null {
  const numeric = toFiniteNumber(value);
  if (numeric === null) {
    return null;
  }
  if (option === 'percent') {
    return new Intl.NumberFormat(getLocaleTag(locale), {
      style: 'percent',
      maximumFractionDigits: 1,
    }).format(numeric);
  }
  if (option === 'integer') {
    return new Intl.NumberFormat(getLocaleTag(locale), {
      maximumFractionDigits: 0,
    }).format(numeric);
  }
  return new Intl.NumberFormat(getLocaleTag(locale)).format(numeric);
}

function formatRelative(locale: Locale, value: string | number, option?: string): string | null {
  const numeric = toFiniteNumber(value);
  if (numeric === null) {
    return null;
  }
  const unit =
    option !== undefined && RELATIVE_UNITS.has(option)
      ? (option as Intl.RelativeTimeFormatUnit)
      : 'day';
  return new Intl.RelativeTimeFormat(getLocaleTag(locale), { numeric: 'auto' }).format(
    numeric,
    unit,
  );
}

function formatDirective(
  locale: Locale,
  type: 'date' | 'time' | 'number' | 'relative',
  value: string | number | undefined,
  option: string | undefined,
): string | null {
  if (value === undefined) {
    return null;
  }
  if (type === 'date') {
    return formatDate(locale, value, option);
  }
  if (type === 'time') {
    return formatTime(locale, value, option);
  }
  if (type === 'number') {
    return formatNumber(locale, value, option);
  }
  return formatRelative(locale, value, option);
}

function formatPlural(
  locale: Locale,
  name: string,
  body: string,
  values: TranslationValues,
): string {
  const value = values[name];
  if (typeof value !== 'number' || !Number.isFinite(value)) {
    throw new Error(`Plural value for "${name}" must be a finite number`);
  }

  const branches = new Map<string, string>();
  for (const match of body.matchAll(BRANCH_PATTERN)) {
    const selector = match[1];
    const message = match[2];
    if (selector !== undefined && message !== undefined) {
      branches.set(selector, message);
    }
  }

  const selector = new Intl.PluralRules(getLocaleTag(locale)).select(value);
  const branch = branches.get(selector) ?? branches.get('other');
  if (branch === undefined) {
    throw new Error(`Plural "${name}" has no "other" branch`);
  }
  return branch.replaceAll('#', String(value));
}

function formatMessage(locale: Locale, template: string, values: TranslationValues): string {
  const withPlurals = template.replace(PLURAL_PATTERN, (_match, name: string, body: string) =>
    formatPlural(locale, name, body, values),
  );
  const withDirectives = withPlurals.replace(
    DIRECTIVE_PATTERN,
    (match, name: string, type: string, option: string | undefined) => {
      const formatted = formatDirective(
        locale,
        type as 'date' | 'time' | 'number' | 'relative',
        values[name],
        option,
      );
      return formatted ?? match;
    },
  );
  return withDirectives.replace(INTERPOLATION_PATTERN, (match, name: string) => {
    const value = values[name];
    return value === undefined ? match : String(value);
  });
}

function isDevelopment(): boolean {
  const meta = import.meta as ImportMeta & { env?: { DEV?: boolean } };
  return meta.env?.DEV === true;
}

export type Translator = (key: string, values?: TranslationValues) => string;

export function createTranslator(locale: Locale): Translator {
  return (key, values = {}) => {
    const localized = getLoadedCatalog(locale)?.[key];
    const template = localized ?? enCatalog[key];
    if (template === undefined) {
      if (isDevelopment()) {
        console.warn(`[i18n] Missing message key "${key}" for locale "${locale}"`);
      }
      return enCatalog[FORMAT_KEYS.missingMessage] ?? key;
    }
    return formatMessage(locale, template, values);
  };
}
