'use strict';

const assert = require('node:assert/strict');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const { test } = require('node:test');

const { AREAS, BUDGETS, BUDGET_EVIDENCE, UsageError, loadBudgetConfig, run } = require('../lib.cjs');

const GZIP_MAGIC = Buffer.from([0x1f, 0x8b]);
const JAR_MAGIC = Buffer.from([0x50, 0x4b, 0x03, 0x04]);

function makeRoot() {
  return fs.mkdtempSync(path.join(os.tmpdir(), 'deploymc-quality-'));
}

function writeArtifact(root, relativePath, size, magic) {
  const target = path.join(root, relativePath);
  fs.mkdirSync(path.dirname(target), { recursive: true });
  const descriptor = fs.openSync(target, 'w');
  try {
    if (magic) fs.writeSync(descriptor, magic, 0, magic.length, 0);
    fs.ftruncateSync(descriptor, size);
  } finally {
    fs.closeSync(descriptor);
  }
  return target;
}

function writeWebArtifact(root, size, name = 'index-test.js.gz', magic = GZIP_MAGIC) {
  return writeArtifact(root, path.join('web', 'dist', 'assets', name), size, magic);
}

function writeJarArtifact(root, size = 1000, magic = JAR_MAGIC) {
  return writeArtifact(root, 'plugin/build/libs/DeployMC-0.1.0-SNAPSHOT.jar', size, magic);
}

function areaRow(report, areaName) {
  const row = report.split('\n').find((line) => line.startsWith(`| ${areaName} |`));
  assert.ok(row, `missing row for ${areaName}`);
  return row;
}

function budgetRow(report, label) {
  const row = report.split('\n').find((line) => line.startsWith(`| ${label} |`));
  assert.ok(row, `missing row for ${label}`);
  return row;
}

function writeBaselineArtifacts(root) {
  // The four fixture chunks sum to the recorded total baseline, and a-vendor is the largest.
  const observedChunks = [
    ['a-vendor.js.gz', BUDGETS[1].baselineBytes],
    ['b-entry.js.gz', 48498],
    ['c-locale.js.gz', 6891],
    ['d-worker.js.gz', 652],
  ];
  for (const [name, size] of observedChunks) {
    writeWebArtifact(root, size, name);
  }
  writeJarArtifact(root, BUDGETS[2].baselineBytes);
}

test('budget config is validated from the repository root', () => {
  assert.equal(loadBudgetConfig().budgets.length, BUDGETS.length);
  assert.equal(loadBudgetConfig().evidence.url, BUDGET_EVIDENCE.url);
  assert.throws(() => loadBudgetConfig(makeRoot()), /unreadable budget config/);
});

test('reports every PART 41 area and never marks an unmeasured area as passing', () => {
  const root = makeRoot();
  const result = run([], { root, cwd: root });

  assert.equal(result.exitCode, 1);
  assert.equal(result.budgetResults.length, BUDGETS.length);
  for (const area of AREAS) {
    assert.ok(result.report.includes(`| ${area.name} |`), `missing area: ${area.name}`);
  }
  for (const area of AREAS.filter((item) => item.id !== 'bundle-sizes')) {
    assert.match(areaRow(result.report, area.name), /\| NOT MEASURED \|/);
  }
  assert.match(areaRow(result.report, 'Bundle sizes'), /\| NOT MEASURED \|/);
  assert.match(result.report, /missing artifact: web\/dist\/assets\/\*\.js\.gz/);
  assert.match(
    result.report,
    /missing artifact: plugin\/build\/libs\/DeployMC-0\.1\.0-SNAPSHOT\.jar/,
  );
  assert.match(result.report, /- Unmeasured PART 41 areas: 12/);
});

test('enforces the multi-chunk Web budgets and the JAR budget from local baselines', () => {
  const root = makeRoot();
  writeBaselineArtifacts(root);

  const result = run([], { root, cwd: root });

  assert.equal(result.exitCode, 0);
  assert.match(areaRow(result.report, 'Bundle sizes'), /\| PASS \|/);
  assert.match(
    budgetRow(result.report, BUDGETS[0].label),
    new RegExp(`\\| ${BUDGETS[0].baselineBytes} bytes \\| <= ${BUDGETS[0].budgetBytes} bytes \\| PASS \\| within budget \\|`),
  );
  assert.match(
    budgetRow(result.report, BUDGETS[1].label),
    new RegExp(`\\| ${BUDGETS[1].baselineBytes} bytes \\| <= ${BUDGETS[1].budgetBytes} bytes \\| PASS \\| within budget \\|`),
  );
  assert.match(
    budgetRow(result.report, BUDGETS[2].label),
    new RegExp(`\\| ${BUDGETS[2].baselineBytes} bytes \\| <= ${BUDGETS[2].budgetBytes} bytes \\| PASS \\| within budget \\|`),
  );
  assert.match(result.report, /- Unmeasured PART 41 areas: 11/);
  assert.equal(run([], { root, cwd: root }).report, result.report);
});

test('fails closed when the total JS gzip size exceeds its budget', () => {
  const root = makeRoot();
  writeWebArtifact(root, BUDGETS[1].budgetBytes, 'a-largest.js.gz');
  writeWebArtifact(root, BUDGETS[0].budgetBytes - BUDGETS[1].budgetBytes + 1, 'b-remainder.js.gz');
  writeJarArtifact(root, BUDGETS[2].baselineBytes);

  const result = run([], { root, cwd: root });

  assert.equal(result.exitCode, 1);
  assert.match(areaRow(result.report, 'Bundle sizes'), /\| FAIL \|/);
  assert.match(budgetRow(result.report, BUDGETS[0].label), /\| FAIL \| over budget by 1 bytes \|/);
  assert.match(budgetRow(result.report, BUDGETS[1].label), /\| PASS \| within budget \|/);
});

test('fails closed when a single chunk exceeds its budget', () => {
  const root = makeRoot();
  writeWebArtifact(root, BUDGETS[1].budgetBytes + 1, 'a-largest.js.gz');
  writeJarArtifact(root, BUDGETS[2].baselineBytes);

  const result = run([], { root, cwd: root });

  assert.equal(result.exitCode, 1);
  assert.match(areaRow(result.report, 'Bundle sizes'), /\| FAIL \|/);
  assert.match(budgetRow(result.report, BUDGETS[0].label), /\| PASS \| within budget \|/);
  assert.match(budgetRow(result.report, BUDGETS[1].label), /\| FAIL \| over budget by 1 bytes \|/);
});

test('fails closed for an over-budget or invalid JAR artifact', () => {
  const overBudgetRoot = makeRoot();
  writeBaselineArtifacts(overBudgetRoot);
  writeJarArtifact(overBudgetRoot, BUDGETS[2].budgetBytes + 1);
  const overBudget = run([], { root: overBudgetRoot, cwd: overBudgetRoot });
  assert.equal(overBudget.exitCode, 1);
  assert.match(budgetRow(overBudget.report, BUDGETS[2].label), /\| FAIL \| over budget by 1 bytes \|/);

  const invalidRoot = makeRoot();
  writeBaselineArtifacts(invalidRoot);
  writeJarArtifact(invalidRoot, 1000, Buffer.from([0x00, 0x00, 0x00, 0x00]));
  const invalid = run([], { root: invalidRoot, cwd: invalidRoot });
  assert.equal(invalid.exitCode, 1);
  assert.match(invalid.report, /invalid jar signature: plugin\/build\/libs\/DeployMC-0\.1\.0-SNAPSHOT\.jar/);
});

test('fails closed for an invalid gzip artifact', () => {
  const root = makeRoot();
  writeWebArtifact(root, 1000, 'index-test.js.gz', Buffer.from([0x00, 0x00]));
  writeJarArtifact(root);

  const result = run([], { root, cwd: root });

  assert.equal(result.exitCode, 1);
  assert.match(areaRow(result.report, 'Bundle sizes'), /\| NOT MEASURED \|/);
  assert.match(result.report, /invalid gzip signature: web\/dist\/assets\/index-test\.js\.gz/);
});

test('--report writes the generated report and never reads measurements from it', () => {
  const root = makeRoot();
  writeBaselineArtifacts(root);
  const reportPath = path.join(root, 'reports', 'quality.md');
  fs.mkdirSync(path.dirname(reportPath), { recursive: true });
  fs.writeFileSync(reportPath, 'fake measurement: 1 bytes\n');

  const result = run(['--report', 'reports/quality.md'], { root, cwd: root });

  assert.equal(result.exitCode, 0);
  assert.equal(fs.readFileSync(reportPath, 'utf8'), result.report);
  assert.ok(!fs.readFileSync(reportPath, 'utf8').includes('fake measurement'));
  assert.throws(() => run(['--measured-bytes', '1'], { root, cwd: root }), UsageError);
  assert.throws(() => run(['--report'], { root, cwd: root }), /requires a path/);
  assert.throws(
    () => run(['--report', 'a.md', '--report', 'b.md'], { root, cwd: root }),
    /only once/,
  );
});
