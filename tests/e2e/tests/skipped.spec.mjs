import { test } from '@playwright/test';

/**
 * Master-spec scenarios whose product surface does not exist yet. They are declared so the gap
 * stays visible in the Playwright report; `test.skip` is never counted as a pass. Reasons are
 * duplicated verbatim from manifest.mjs so the structural checker can verify each declaration.
 */
test.skip(
  'edit-save-lint-error: NOT IMPLEMENTED: no save-with-lint-error E2E flow in the product UI',
  async () => {},
);

test.skip('deploy-jar: NOT IMPLEMENTED: no deployment UI exists yet', async () => {});

test.skip('rollback: NOT IMPLEMENTED: no rollback UI exists yet', async () => {});

test.skip(
  'console-filter: NOT IMPLEMENTED: the console route is an event status view',
  async () => {},
);
