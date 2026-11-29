import { defineConfig } from '@playwright/test';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { readContext } from './context.mjs';

const context = readContext();
const here = path.dirname(fileURLToPath(import.meta.url));

export default defineConfig({
  testDir: path.join(here, 'tests'),
  testMatch: '**/*.spec.mjs',
  timeout: 45_000,
  expect: { timeout: 10_000 },
  fullyParallel: false,
  workers: 1,
  retries: 0,
  reporter: [['line']],
  use: {
    baseURL: context.baseURL,
    // Static assets and API calls are all authenticated. Browsers cannot set a header on the
    // top-level navigation, so the test context supplies it for every request.
    extraHTTPHeaders: { Authorization: `Bearer ${context.token}` },
    viewport: { width: 1280, height: 800 },
    deviceScaleFactor: 1,
    // A trace would record the Authorization header, so it is disabled even on failure.
    trace: 'off',
    screenshot: 'only-on-failure',
  },
});
