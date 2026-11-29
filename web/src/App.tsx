import { useEffect, useMemo, useState } from 'react';
import { applyTheme, persistThemeMode, readThemeMode, type ThemeMode } from './app/theme';
import { AuthProvider } from './auth/AuthProvider';
import { AppShell } from './components/AppShell';
import { ToastProvider } from './components/ToastProvider';
import type { SocketFactory } from './events/socket';
import { createTranslator, detectLocale, isLocale, loadLocale, type Locale } from './i18n';
import { SHELL_KEYS } from './i18n/keys';

const LOCALE_STORAGE_KEY = 'deploymc.locale';

function readInitialLocale(): Locale {
  try {
    const stored = window.localStorage.getItem(LOCALE_STORAGE_KEY);
    if (isLocale(stored)) {
      return stored;
    }
  } catch {
    // Storage can be unavailable in private or hardened browser contexts.
  }
  return detectLocale(window.navigator.language);
}

function persistLocale(locale: Locale): void {
  try {
    window.localStorage.setItem(LOCALE_STORAGE_KEY, locale);
  } catch {
    // Persisting the locale is best effort; the session still works without it.
  }
}

function documentLanguage(locale: Locale): string {
  if (locale === 'pseudo') {
    return 'en';
  }
  if (locale === 'rtl') {
    return 'ar';
  }
  return locale;
}

interface AppProps {
  readonly socketFactory?: SocketFactory;
}

export function App({ socketFactory }: AppProps = {}) {
  const [locale, setLocale] = useState<Locale>(readInitialLocale);
  const [activeLocale, setActiveLocale] = useState<Locale>('en');
  const [theme, setTheme] = useState<ThemeMode>(readThemeMode);
  const t = useMemo(() => createTranslator(activeLocale), [activeLocale]);

  useEffect(() => {
    let active = true;
    void loadLocale(locale).then(() => {
      if (active) {
        setActiveLocale(locale);
      }
    });
    return () => {
      active = false;
    };
  }, [locale]);

  useEffect(() => {
    document.documentElement.lang = documentLanguage(locale);
    document.documentElement.dir = locale === 'rtl' ? 'rtl' : 'ltr';
    document.title = t(SHELL_KEYS.appTitle);
    persistLocale(locale);
  }, [locale, t]);

  useEffect(() => {
    applyTheme(theme);
    persistThemeMode(theme);

    if (theme !== 'system' || typeof window.matchMedia !== 'function') {
      return;
    }
    const query = window.matchMedia('(prefers-color-scheme: dark)');
    if (typeof query.addEventListener !== 'function') {
      return;
    }
    const onPreferenceChange = () => applyTheme(theme);
    query.addEventListener('change', onPreferenceChange);
    return () => query.removeEventListener('change', onPreferenceChange);
  }, [theme]);

  return (
    <ToastProvider t={t}>
      <AuthProvider>
        <AppShell
          locale={locale}
          theme={theme}
          t={t}
          socketFactory={socketFactory}
          onLocaleChange={setLocale}
          onThemeChange={setTheme}
        />
      </AuthProvider>
    </ToastProvider>
  );
}
