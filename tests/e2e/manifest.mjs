/**
 * Closed manifest for the WP-4.9 E2E suite.
 *
 * The structural checker and the browser suite read the same lists, so a new scenario, locale, or
 * asset cannot be added in one place without updating the other. This is a test manifest only; it
 * is not shipped in the plugin and does not change the product.
 */
export const CONTEXT_SCHEMA = 'deploymc-e2e-context-v1';

export const ROUTES = Object.freeze([
  'identity',
  'dashboard',
  'files',
  'deployments',
  'console',
  'snapshots',
  'audit',
  'tokens',
  'settings',
  'doctor',
  'about',
]);

export const LOCALES = Object.freeze(['en', 'ja']);

export const SCENARIOS = Object.freeze([
  'unauthenticated-entry',
  'ui-login',
  'route-sweep-en',
  'route-sweep-ja',
  'file-explorer',
  'doctor',
  'locale-switch',
  'rtl',
  'theme',
  'snapshots',
]);


/** Product surfaces listed in the master spec that do not exist yet. Never reported as passing. */
export const SKIPPED_SCENARIOS = Object.freeze([
  { id: 'edit-save-lint-error', reason: 'NOT IMPLEMENTED: no save-with-lint-error E2E flow in the product UI' },
  { id: 'deploy-jar', reason: 'NOT IMPLEMENTED: no deployment UI exists yet' },
  { id: 'rollback', reason: 'NOT IMPLEMENTED: no rollback UI exists yet' },
  { id: 'console-filter', reason: 'NOT IMPLEMENTED: the console route is an event status view' },
]);

export const CAPTURE_ROUTES = Object.freeze([
  'dashboard',
  'files',
  'identity',
  'doctor',
  'snapshots',
  'about',
]);

export const SCREENSHOT_ASSETS = Object.freeze(
  LOCALES.flatMap((locale) => CAPTURE_ROUTES.map((route) => `assets/screenshots/${locale}/${route}.png`)),
);

export const GIF_ASSETS = Object.freeze(
  LOCALES.map((locale) => `assets/demo/${locale}-demo.gif`),
);

export const ASSETS = Object.freeze([...SCREENSHOT_ASSETS, ...GIF_ASSETS]);
