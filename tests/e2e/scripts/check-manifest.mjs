/**
 * Browser-free structural check for the E2E suite. It proves the manifest, specs, harness command,
 * and asset names are consistent. It does NOT claim that a browser or Paper server ran.
 */
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import {
  ASSETS,
  GIF_ASSETS,
  LOCALES,
  ROUTES,
  SCENARIOS,
  SCREENSHOT_ASSETS,
  SKIPPED_SCENARIOS,
} from '../manifest.mjs';

const here = path.dirname(fileURLToPath(import.meta.url));
const suite = path.resolve(here, '..');
const repo = path.resolve(suite, '..', '..');
const read = (file) => fs.readFileSync(file, 'utf8');

assert.deepEqual([...LOCALES], ['en', 'ja'], 'locales must remain en and ja');
assert.equal(ROUTES.length, 11, 'all 11 Web routes must be enumerated');
assert.equal(new Set(ROUTES).size, ROUTES.length, 'route ids must be unique');
assert.equal(SCREENSHOT_ASSETS.length, LOCALES.length * 6, 'six screenshots per locale');
assert.equal(GIF_ASSETS.length, LOCALES.length, 'one demo GIF per locale');
assert.equal(new Set(ASSETS).size, ASSETS.length, 'asset paths must be unique');
for (const asset of ASSETS) {
  assert.match(asset, /^assets\/(screenshots\/(en|ja)\/[a-z-]+\.png|demo\/(en|ja)-demo\.gif)$/, asset);
}

const routesSource = read(path.join(repo, 'web', 'src', 'app', 'routes.ts'));
const declared = routesSource.match(/export const ROUTE_IDS = \[([\s\S]*?)\] as const/);
assert.ok(declared, 'web route ids could not be located');
const webRoutes = [...declared[1].matchAll(/'([a-z-]+)'/g)].map((match) => match[1]);
assert.deepEqual([...ROUTES], webRoutes, 'E2E route list drifted from web/src/app/routes.ts');

const functional = read(path.join(suite, 'tests', 'functional.spec.mjs'));
for (const scenario of SCENARIOS) {
  assert.ok(functional.includes(scenario), `scenario ${scenario} is missing from the functional suite`);
}
const skipped = read(path.join(suite, 'tests', 'skipped.spec.mjs'));
for (const scenario of SKIPPED_SCENARIOS) {
  assert.ok(skipped.includes(scenario.id), `skipped scenario ${scenario.id} is not declared`);
  assert.match(scenario.reason, /^NOT IMPLEMENTED:/, 'a skip must state a real reason');
}

const harness = read(path.join(repo, 'tests', 'compat-matrix', 'harness.py'));
assert.ok(harness.includes('commands.add_parser(\n        "e2e"'), 'harness e2e command is missing');
assert.ok(harness.includes('def write_e2e_context'), 'harness context writer is missing');
assert.ok(harness.includes('def prepare_e2e_sandbox'), 'harness E2E sandbox is missing');
assert.ok(harness.includes('args.context.unlink()'), 'the private context file must be deleted');

const contextSource = read(path.join(suite, 'context.mjs'));
assert.ok(contextSource.includes('CONTEXT_SCHEMA'), 'context reader does not use the manifest schema');
assert.ok(contextSource.includes('DEPLOYMC_E2E_CONTEXT'), 'context reader ignores the harness variable');
assert.ok(
  contextSource.includes('DEPLOYMC_E2E_TOKEN'),
  'the token must come from the child process environment, not the context file',
);
assert.ok(
  harness.includes('env["DEPLOYMC_E2E_TOKEN"]'),
  'the harness must pass the token only through the child process environment',
);
const config = JSON.parse(read(path.join(suite, 'package.json')));
assert.equal(config.devDependencies['@playwright/test'], '1.65.1', 'Playwright must be pinned');
assert.ok(fs.existsSync(path.join(suite, 'scripts', 'generate-assets.mjs')), 'asset generator is missing');
assert.ok(fs.existsSync(path.join(suite, 'scripts', 'assemble-gifs.py')), 'GIF assembler is missing');
assert.equal(
  read(path.join(suite, 'requirements.txt')).trim(),
  'Pillow==13.0.0',
  'Pillow must be pinned',
);

console.log(
  `e2e structure OK: ${SCENARIOS.length} scenarios, ${SKIPPED_SCENARIOS.length} declared skips, ` +
    `${ROUTES.length} routes, ${ASSETS.length} assets; browser not run`,
);
