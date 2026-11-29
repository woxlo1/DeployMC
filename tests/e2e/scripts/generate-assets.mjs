/**
 * Generate WP-4.9 documentation assets from the running real UI.
 *
 * The harness supplies a private context file; its token is installed only as an
 * extraHTTPHeaders value on the browser context. Every screenshot is taken after the token field
 * has been cleared. GIF frames are assembled by assemble-gifs.py into deterministic files.
 */
import { spawnSync } from 'node:child_process';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { chromium, expect } from '@playwright/test';
import { readContext } from '../context.mjs';
import { signIn } from '../helpers.mjs';
import { ASSETS, CAPTURE_ROUTES, LOCALES } from '../manifest.mjs';

const here = path.dirname(fileURLToPath(import.meta.url));
const suite = path.resolve(here, '..');
const repo = path.resolve(suite, '..', '..');
const context = readContext();
const python = process.env.DEPLOYMC_PYTHON || 'python';
const delay = 250;

async function assertNoTokenField(page) {
  for (const selector of ['#identity-token', '#doctor-token']) {
    const field = page.locator(selector);
    if ((await field.count()) > 0 && ((await field.inputValue()) ?? '') !== '') {
      throw new Error(`refusing to capture ${selector} while it contains a value`);
    }
  }
}

async function settle(page) {
  await page.waitForFunction(() => document.querySelector('[data-testid="error-boundary"]') === null);
  await page.waitForTimeout(200);
}

async function captureRoute(page, route, locale, frameDir, index) {
  await page.evaluate((next) => {
    window.location.hash = `#/${next}`;
  }, route);
  await page.locator(`[data-route="${route}"]`).waitFor({ state: 'visible' });
  if (route === 'files') {
    await page.locator('[role="tree"]').waitFor();
    await page.locator(`[data-path="${context.sampleFile}"]`).waitFor({ timeout: 15_000 });
  } else if (route === 'doctor') {
    await page.locator('.doctor__form').waitFor();
    if ((await page.locator('#doctor-token').inputValue()) === '') {
      await page.locator('#doctor-token').fill(context.token);
      await page.locator('.doctor__form button[type="submit"]').click();
      await page.locator('.doctor__report').waitFor({ timeout: 15_000 });
    }
  } else if (route === 'snapshots') {
    await page.locator('.snapshot-history__form').waitFor();
    const response = page.waitForResponse(
      (candidate) => candidate.url().includes('/api/v1/snapshots'),
      { timeout: 15_000 },
    );
    await page.locator('.snapshot-history__form input').fill(context.sampleFile);
    await page.locator('.snapshot-history__form button[type="submit"]').click();
    expect((await response).ok()).toBeTruthy();
  }
  await settle(page);
  await assertNoTokenField(page);

  const destination = path.join(repo, 'assets', 'screenshots', locale, `${route}.png`);
  fs.mkdirSync(path.dirname(destination), { recursive: true });
  await page.screenshot({
    path: destination,
    animations: 'disabled',
    caret: 'hide',
    fullPage: false,
    scale: 'css',
  });
  fs.copyFileSync(destination, path.join(frameDir, `${String(index).padStart(3, '0')}-${route}.png`));
}

function assembleGif(frameDir, locale) {
  const output = path.join(repo, 'assets', 'demo', `${locale}-demo.gif`);
  const result = spawnSync(
    python,
    [
      path.join(suite, 'scripts', 'assemble-gifs.py'),
      '--frames',
      frameDir,
      '--output',
      output,
      '--delay',
      String(delay),
    ],
    { cwd: repo, encoding: 'utf8' },
  );
  if (result.status !== 0) {
    throw new Error(`GIF assembly failed for ${locale}: ${result.stderr || result.stdout || result.status}`);
  }
}

async function main() {
  const browser = await chromium.launch({ headless: true });
  const frameDir = fs.mkdtempSync(path.join(os.tmpdir(), 'deploymc-e2e-frames-'));
  try {
    for (const locale of LOCALES) {
      const browserContext = await browser.newContext({
        baseURL: context.baseURL,
        extraHTTPHeaders: { Authorization: `Bearer ${context.token}` },
        locale: locale === 'ja' ? 'ja-JP' : 'en-US',
        viewport: { width: 1280, height: 800 },
        deviceScaleFactor: 1,
        reducedMotion: 'reduce',
      });
      try {
        const page = await browserContext.newPage();
        await page.addInitScript((value) => {
          window.localStorage.setItem('deploymc.locale', value);
        }, locale);
        await signIn(page, context);
        for (const [index, route] of CAPTURE_ROUTES.entries()) {
          await captureRoute(page, route, locale, frameDir, index + 1);
        }
      } finally {
        await browserContext.close();
      }
      assembleGif(frameDir, locale);
      for (const file of fs.readdirSync(frameDir)) {
        fs.unlinkSync(path.join(frameDir, file));
      }
    }
  } finally {
    fs.rmSync(frameDir, { recursive: true, force: true });
    await browser.close();
  }

  for (const asset of ASSETS) {
    const target = path.join(repo, asset);
    if (!fs.statSync(target).isFile()) {
      throw new Error(`generated asset is missing: ${asset}`);
    }
  }
  console.log(
    `generated ${CAPTURE_ROUTES.length * LOCALES.length} screenshots and ${LOCALES.length} GIFs`,
  );
}

await main();
