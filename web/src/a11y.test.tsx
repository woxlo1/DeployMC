import { cleanup, render } from '@testing-library/react';
import axe, { type RunOptions } from 'axe-core';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { App } from './App';
import { ROUTES, routeHash } from './app/routes';
import { THEME_STORAGE_KEY } from './app/theme';

/**
 * jsdom has no layout or computed paint, so axe's color-contrast rule cannot
 * produce a meaningful result there. It is disabled only in this jsdom suite;
 * deterministic token-pair ratios are asserted in contrast.test.ts instead.
 */
const OPTIONS: RunOptions = {
  rules: {
    'color-contrast': { enabled: false },
    // This rule measures rendered text with a canvas, which jsdom does not implement.
    'label-content-name-mismatch': { enabled: false },
  },
};

async function expectNoAxeViolations(label: string): Promise<void> {
  const results = await axe.run(document.body, OPTIONS);
  const summary = results.violations.map(
    (violation) =>
      `${violation.id} (${violation.impact ?? 'unknown'}): ${violation.nodes
        .map((node) => node.target.join(' '))
        .join(', ')}`,
  );
  expect(summary, `${label}: ${JSON.stringify(summary)}`).toEqual([]);
}

describe('axe accessibility checks', () => {
  beforeEach(() => {
    window.localStorage.clear();
    document.documentElement.lang = 'en';
    document.documentElement.dir = 'ltr';
    delete document.documentElement.dataset.theme;
    window.location.hash = routeHash('dashboard');
  });

  afterEach(() => {
    cleanup();
  });

  // This sweep renders every route in every preview state. Give the jsdom axe runs enough time
  // when Vitest executes several jsdom suites in parallel; the assertions are unchanged.
  it('finds no axe violations on every preview state of every screen', async () => {
    for (const route of ROUTES) {
      for (const state of ['loading', 'empty', 'error'] as const) {
        window.location.hash = routeHash(route.id, state);
        render(<App />);
        await expectNoAxeViolations(`${route.id}/${state}`);
        cleanup();
      }
    }
  }, 20_000);

  it('finds no axe violations with the explicit dark theme', async () => {
    window.localStorage.setItem(THEME_STORAGE_KEY, 'dark');
    render(<App />);
    expect(document.documentElement.dataset.theme).toBe('dark');
    await expectNoAxeViolations('dashboard/dark');
  }, 10_000);
});
