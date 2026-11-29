import { expect, test } from '@playwright/test';
import { readContext } from '../context.mjs';
import { fatalErrors, navigateRoute, signIn } from '../helpers.mjs';
import { ROUTES } from '../manifest.mjs';

const context = readContext();

/** Route sweep body shared by the two locale-specific tests below. */
async function sweepRoutes(page, locale) {
  await page.addInitScript((value) => {
    window.localStorage.setItem('deploymc.locale', value);
  }, locale);
  const errors = fatalErrors(page);
  await signIn(page, context);
  for (const route of ROUTES) {
    await navigateRoute(page, route);
    await expect(page.locator('[data-testid="error-boundary"]')).toHaveCount(0);
  }
  await expect(page.locator('html')).toHaveAttribute('lang', locale);
  expect(errors).toEqual([]);
}

test('unauthenticated-entry: token-free API requests receive 401', async ({ browser }) => {
  // An explicit empty header set prevents the project-level Authorization header from being used.
  const anonymous = await browser.newContext({
    baseURL: context.baseURL,
    extraHTTPHeaders: {},
  });
  try {
    const page = await anonymous.newPage();
    await page.goto('/healthz');
    const status = await page.evaluate(async () => (await fetch('/api/v1/server')).status);
    expect(status).toBe(401);
  } finally {
    await anonymous.close();
  }
});

test('ui-login: the real identity screen authenticates and clears the token field', async ({ page }) => {
  const errors = fatalErrors(page);
  await signIn(page, context);
  expect(errors).toEqual([]);
});

test('route-sweep-en: all declared routes render without an error boundary', async ({ page }) => {
  await sweepRoutes(page, 'en');
});

test('route-sweep-ja: all declared routes render without an error boundary', async ({ page }) => {
  await sweepRoutes(page, 'ja');
});

test('file-explorer: the seeded sandbox file is listed and opened from the server', async ({ page }) => {
  const errors = fatalErrors(page);
  await signIn(page, context);
  await navigateRoute(page, 'files');
  const row = page.locator(`[data-path="${context.sampleFile}"]`);
  await expect(row).toBeVisible();
  await row.click({ button: 'right' });
  await page.locator('[role="menuitem"]').nth(2).click();
  await expect(page.locator('textarea.editor__textarea')).toHaveValue(/e2e-fixture/);
  expect(errors).toEqual([]);
});

test('doctor: the real authenticated report renders 15 redacted checks', async ({ page }) => {
  const errors = fatalErrors(page);
  await page.goto('/#/doctor');
  await page.locator('#doctor-token').fill(context.token);
  await page.locator('.doctor__form button[type="submit"]').click();
  await expect(page.locator('.doctor__report')).toBeVisible();
  await expect(page.locator('.doctor__check')).toHaveCount(15);
  expect(errors).toEqual([]);
});

test('locale-switch: changing the shell language updates the document language', async ({ page }) => {
  await page.goto('/');
  const localeSelect = page.locator('.shell__control select').first();
  await localeSelect.selectOption('ja');
  await expect(page.locator('html')).toHaveAttribute('lang', 'ja');
  await localeSelect.selectOption('en');
  await expect(page.locator('html')).toHaveAttribute('lang', 'en');
});

test('rtl: the test-only RTL catalog sets document direction', async ({ page }) => {
  await page.addInitScript(() => {
    window.localStorage.setItem('deploymc.locale', 'rtl');
  });
  await page.goto('/');
  await expect(page.locator('html')).toHaveAttribute('dir', 'rtl');
});

test('theme: light and dark selections set the document theme', async ({ page }) => {
  await page.goto('/');
  const themeSelect = page.locator('.shell__control select').nth(1);
  await themeSelect.selectOption('dark');
  await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
  await themeSelect.selectOption('light');
  await expect(page.locator('html')).toHaveAttribute('data-theme', 'light');
});

test('snapshots: the snapshot screen completes a real API-backed load', async ({ page }) => {
  const errors = fatalErrors(page);
  await signIn(page, context);
  const responsePromise = page.waitForResponse(
    (response) => response.url().includes('/api/v1/snapshots'),
    { timeout: 15_000 },
  );
  await navigateRoute(page, 'snapshots');
  // The snapshot store rejects the sandbox root; a concrete seeded path returns an empty page.
  await page.locator('.snapshot-history__form input').fill(context.sampleFile);
  await page.locator('.snapshot-history__form button[type="submit"]').click();
  const response = await responsePromise;
  expect(response.ok()).toBeTruthy();
  await expect(page.locator('[data-testid="error-boundary"]')).toHaveCount(0);
  expect(errors).toEqual([]);
});
