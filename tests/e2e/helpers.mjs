/** Browser helpers for the real UI. No product code is imported or modified. */
import { expect } from '@playwright/test';

export async function signIn(page, context) {
  await page.goto('/#/identity');
  await page.locator('#identity-token').fill(context.token);
  await page.locator('.identity__form button[type="submit"]').click();
  await expect(page.locator('[data-auth-status="authenticated"]').first()).toBeVisible();
  // The identity panel clears the password input immediately after submission.
  await expect(page.locator('#identity-token')).toHaveValue('');
}

/** Hash navigation keeps the in-memory token and query cache alive across screens. */
export async function navigateRoute(page, route) {
  await page.evaluate((next) => {
    window.location.hash = `#/${next}`;
  }, route);
  await expect(page.locator(`[data-route="${route}"]`)).toBeVisible();
}

export function fatalErrors(page) {
  const errors = [];
  page.on('pageerror', (error) => errors.push(error.message));
  return errors;
}
