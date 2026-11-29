'use strict';

const fs = require('node:fs');
const path = require('node:path');

const DEFAULT_ROOT = path.resolve(__dirname, '..', '..');
const BUDGET_CONFIG_PATH = path.join(DEFAULT_ROOT, 'web', 'budget.json');
const SPIKE_PATH = 'docs/research/spikes/06-embedded-ui-size.md';

class UsageError extends Error {}

const GZIP_MAGIC = Buffer.from([0x1f, 0x8b]);
const JAR_MAGIC = Buffer.from([0x50, 0x4b, 0x03, 0x04]);
const BUDGET_KINDS = new Set(['gzipTotal', 'gzipLargest', 'jar']);

function requireString(value, field) {
  if (typeof value !== 'string' || value.length === 0) {
    throw new Error(`${field} must be a non-empty string`);
  }
  return value;
}

function requirePositiveInteger(value, field) {
  if (!Number.isSafeInteger(value) || value <= 0) {
    throw new Error(`${field} must be a positive integer`);
  }
  return value;
}

function loadBudgetConfig(root = DEFAULT_ROOT) {
  const configPath = path.join(root, 'web', 'budget.json');
  let raw;
  try {
    raw = fs.readFileSync(configPath, 'utf8');
  } catch (error) {
    throw new Error(`unreadable budget config (${error.code || 'error'}): ${configPath}`);
  }

  let parsed;
  try {
    parsed = JSON.parse(raw);
  } catch (error) {
    throw new Error(`invalid budget config JSON: ${configPath}: ${error.message}`);
  }
  if (!parsed || typeof parsed !== 'object' || parsed.version !== 1) {
    throw new Error(`unsupported budget config version: ${configPath}`);
  }
  if (!Array.isArray(parsed.budgets) || parsed.budgets.length === 0) {
    throw new Error(`budget config must define at least one budget: ${configPath}`);
  }
  if (
    !parsed.evidence ||
    typeof parsed.evidence.url !== 'string' ||
    typeof parsed.evidence.accessed !== 'string' ||
    typeof parsed.evidence.note !== 'string'
  ) {
    throw new Error(`budget config evidence is incomplete: ${configPath}`);
  }

  const budgets = parsed.budgets.map((entry, index) => {
    if (!entry || typeof entry !== 'object') {
      throw new Error(`budget ${index} must be an object: ${configPath}`);
    }
    if (!BUDGET_KINDS.has(entry.kind)) {
      throw new Error(`unsupported budget kind: ${entry.kind}`);
    }
    return Object.freeze({
      key: requireString(entry.key, `budget ${index} key`),
      label: requireString(entry.label, `budget ${index} label`),
      budgetBytes: requirePositiveInteger(entry.budgetBytes, `budget ${index} budgetBytes`),
      baselineBytes: requirePositiveInteger(entry.baselineBytes, `budget ${index} baselineBytes`),
      expectedPath: requireString(entry.expectedPath, `budget ${index} expectedPath`),
      kind: entry.kind,
    });
  });

  return {
    evidence: Object.freeze({ ...parsed.evidence }),
    budgets: Object.freeze(budgets),
  };
}

const BUDGET_CONFIG = loadBudgetConfig(DEFAULT_ROOT);
const BUDGETS = BUDGET_CONFIG.budgets;
const BUDGET_EVIDENCE = BUDGET_CONFIG.evidence;

const AREAS = Object.freeze([
  Object.freeze({
    id: 'core-coverage',
    name: 'Core logic coverage (sandbox, RBAC, auth, deploy state machine, snapshot)',
    gate: 'Line >= 90%, branch >= 85%, mutation testing where feasible',
    evidence: 'No coverage or mutation report is read.',
  }),
  Object.freeze({
    id: 'java-coverage',
    name: 'Other Java modules',
    gate: 'Line >= 80%',
    evidence: 'No coverage report is read.',
  }),
  Object.freeze({
    id: 'web-ui',
    name: 'Web UI',
    gate: 'Unit >= 70%, all core workflows covered by E2E',
    evidence: 'No coverage or E2E result is read.',
  }),
  Object.freeze({
    id: 'cli-sdks',
    name: 'CLI / SDKs',
    gate: 'Line >= 80% plus conformance suite',
    evidence: 'No coverage or conformance result is read.',
  }),
  Object.freeze({
    id: 'static-analysis',
    name: 'Static analysis',
    gate: 'Zero new high-severity findings',
    evidence: 'No finding baseline is read.',
  }),
  Object.freeze({
    id: 'bundle-sizes',
    name: 'Bundle sizes',
    gate: BUDGETS.map((budget) => `${budget.label} <= ${budget.budgetBytes} bytes`).join('; '),
    evidence: '',
  }),
  Object.freeze({
    id: 'startup',
    name: 'Startup overhead',
    gate: 'Enable time under 1 second excluding optional network checks',
    evidence: 'No server timing is read.',
  }),
  Object.freeze({
    id: 'idle',
    name: 'Idle overhead',
    gate: 'CPU and memory budget on a reference server profile',
    evidence: 'No reference profile measurement is read.',
  }),
  Object.freeze({
    id: 'api-stability',
    name: 'API stability',
    gate: 'No breaking changes to released API versions',
    evidence: 'No breaking-change result is read.',
  }),
  Object.freeze({
    id: 'docs',
    name: 'Docs',
    gate: 'Zero broken links; public config keys, permissions, and error codes documented',
    evidence: 'No link or key check result is read.',
  }),
  Object.freeze({
    id: 'i18n',
    name: 'i18n',
    gate: 'Zero structural errors; stale/missing tracked and reported',
    evidence: 'No catalog check result is read.',
  }),
  Object.freeze({
    id: 'flakiness',
    name: 'Flakiness',
    gate: 'Retry-free green rate >= 98% over rolling 30 runs',
    evidence: 'No run history is read.',
  }),
]);

function parseArgs(argv) {
  let reportPath;
  for (let index = 0; index < argv.length; index += 1) {
    const arg = argv[index];
    if (arg === '--help' || arg === '-h') return { help: true };
    if (arg === '--report') {
      if (reportPath !== undefined) throw new UsageError('--report may be used only once');
      const value = argv[index + 1];
      if (value === undefined || value.startsWith('--')) {
        throw new UsageError('--report requires a path');
      }
      reportPath = value;
      index += 1;
      continue;
    }
    throw new UsageError(`unknown argument: ${arg}`);
  }
  return { help: false, reportPath };
}

function helpText() {
  return [
    'Usage: node tools/quality/check.cjs [--report <path>]',
    '',
    'Prints the PART 41 quality report from existing Web and plugin artifacts.',
    `Budgets are read from ${path.relative(DEFAULT_ROOT, BUDGET_CONFIG_PATH).split(path.sep).join('/')}; no builds, tests, network calls, or CI checks are run.`,
    '--report <path> writes the generated report to the given path.',
    'Exit codes: 0 measured budgets within limits; 1 missing or over-budget artifact;',
    '2 invalid command line or report write error.',
    '',
  ].join('\n');
}

function displayPath(root, absolutePath) {
  return path.relative(root, absolutePath).split(path.sep).join('/');
}

function readSignature(filePath, length) {
  let descriptor;
  try {
    descriptor = fs.openSync(filePath, 'r');
    const buffer = Buffer.alloc(length);
    const bytesRead = fs.readSync(descriptor, buffer, 0, length, 0);
    return buffer.subarray(0, bytesRead);
  } finally {
    if (descriptor !== undefined) fs.closeSync(descriptor);
  }
}

function notMeasured(detail) {
  return { artifactPath: null, measuredBytes: null, status: 'NOT MEASURED', detail };
}

function measured(artifactPath, measuredBytes, budget) {
  const withinBudget = measuredBytes <= budget.budgetBytes;
  return {
    artifactPath,
    measuredBytes,
    status: withinBudget ? 'PASS' : 'FAIL',
    detail: withinBudget
      ? 'within budget'
      : `over budget by ${measuredBytes - budget.budgetBytes} bytes`,
  };
}

function checkGzipArtifacts(root, budget) {
  const assetDir = path.join(root, 'web', 'dist', 'assets');
  let entries;
  try {
    entries = fs.readdirSync(assetDir, { withFileTypes: true });
  } catch (error) {
    return notMeasured(`missing artifact: ${budget.expectedPath}`);
  }

  const names = entries
    .filter((entry) => entry.isFile() && entry.name.endsWith('.js.gz'))
    .map((entry) => entry.name)
    .sort();
  if (names.length === 0) return notMeasured(`missing artifact: ${budget.expectedPath}`);

  const candidates = [];
  for (const name of names) {
    const candidatePath = displayPath(root, path.join(assetDir, name));
    try {
      const signature = readSignature(path.join(assetDir, name), 2);
      if (!signature.equals(GZIP_MAGIC)) {
        return notMeasured(`invalid gzip signature: ${candidatePath}`);
      }
      candidates.push({ artifactPath: candidatePath, bytes: fs.statSync(path.join(assetDir, name)).size });
    } catch (error) {
      return notMeasured(`unreadable artifact (${error.code || 'error'}): ${candidatePath}`);
    }
  }

  if (budget.kind === 'gzipTotal') {
    const total = candidates.reduce((sum, candidate) => sum + candidate.bytes, 0);
    const artifactPath = candidates.map((candidate) => candidate.artifactPath).join(', ');
    return measured(artifactPath, total, budget);
  }

  const largest = candidates.reduce((best, candidate) =>
    candidate.bytes > best.bytes ? candidate : best,
  );
  return measured(largest.artifactPath, largest.bytes, budget);
}

function checkJarArtifact(root, budget) {
  const jarPath = path.join(root, 'plugin', 'build', 'libs', 'DeployMC-0.1.0-SNAPSHOT.jar');
  let stats;
  try {
    stats = fs.statSync(jarPath);
    if (!stats.isFile()) return notMeasured(`missing artifact: ${budget.expectedPath}`);
  } catch (error) {
    return notMeasured(`missing artifact: ${budget.expectedPath}`);
  }

  const display = displayPath(root, jarPath);
  try {
    const signature = readSignature(jarPath, 4);
    if (!signature.equals(JAR_MAGIC)) return notMeasured(`invalid jar signature: ${display}`);
    return measured(display, stats.size, budget);
  } catch (error) {
    return notMeasured(`unreadable artifact (${error.code || 'error'}): ${display}`);
  }
}

function inspectBudgets(root) {
  return BUDGETS.map((budget) => {
    const measurement = budget.kind === 'jar' ? checkJarArtifact(root, budget) : checkGzipArtifacts(root, budget);
    return { ...budget, ...measurement };
  });
}

function bundleStatus(results) {
  if (results.some((result) => result.status === 'FAIL')) return 'FAIL';
  if (results.every((result) => result.status === 'PASS')) return 'PASS';
  return 'NOT MEASURED';
}

function buildReport(results) {
  const status = bundleStatus(results);
  const bundleDetail = results.map((result) => result.detail).join('; ');
  const lines = [
    '# PART 41 quality report',
    '',
    'Generated from existing local artifacts only. No builds, tests, network calls, or CI checks',
    'are run. Areas without a local measurement are always `NOT MEASURED`.',
    '',
    '## Area status',
    '',
    '| Area | Gate | Status | Evidence |',
    '|---|---|---|---|',
  ];

  for (const area of AREAS) {
    const areaStatus = area.id === 'bundle-sizes' ? status : 'NOT MEASURED';
    const detail = area.id === 'bundle-sizes' ? bundleDetail : area.evidence;
    lines.push(`| ${area.name} | ${area.gate} | ${areaStatus} | ${detail} |`);
  }

  lines.push(
    '',
    '## Budget results',
    '',
    '| Artifact | Artifact path | Measured | Budget | Result | Detail |',
    '|---|---|---:|---:|---|---|',
  );
  for (const result of results) {
    const artifactPath = result.artifactPath || result.expectedPath;
    const measuredText =
      result.measuredBytes === null ? 'NOT MEASURED' : `${result.measuredBytes} bytes`;
    lines.push(
      `| ${result.label} | \`${artifactPath}\` | ${measuredText} | ` +
        `<= ${result.budgetBytes} bytes | ${result.status} | ${result.detail} |`,
    );
  }

  const measuredCount = results.filter((result) => result.status !== 'NOT MEASURED').length;
  const failedCount = results.filter((result) => result.status === 'FAIL').length;
  const unmeasuredAreas =
    AREAS.length - 1 + (results.some((result) => result.status === 'NOT MEASURED') ? 1 : 0);
  lines.push(
    '',
    '## Budget evidence',
    '',
    `The ${BUDGETS.length} enforced budgets are read from \`web/budget.json\`. Current baselines:`,
    ...BUDGETS.map((budget) => `- ${budget.label}: ${budget.baselineBytes} bytes`),
    '',
    'These are local baselines, not support or performance claims. Original spike evidence:',
    `[PR #210](${BUDGET_EVIDENCE.url}), accessed ${BUDGET_EVIDENCE.accessed}.`,
    BUDGET_EVIDENCE.note,
    `The full spike is at \`${SPIKE_PATH}\`, merged in PR #210 at \`a998f7e\`.`,
    '',
    '## Summary',
    '',
    `- Enforced budgets: ${BUDGETS.length}`,
    `- Measured budgets: ${measuredCount}`,
    `- Failed budgets: ${failedCount}`,
    `- Unmeasured PART 41 areas: ${unmeasuredAreas}`,
    '',
  );
  return lines.join('\n');
}

function run(argv, options = {}) {
  const args = parseArgs(argv);
  if (args.help) return { help: true, report: helpText(), exitCode: 0, budgetResults: [] };

  const root = options.root ? path.resolve(options.root) : DEFAULT_ROOT;
  const cwd = options.cwd ? path.resolve(options.cwd) : process.cwd();
  const budgetResults = inspectBudgets(root);
  const report = buildReport(budgetResults);

  if (args.reportPath !== undefined) {
    const target = path.resolve(cwd, args.reportPath);
    fs.mkdirSync(path.dirname(target), { recursive: true });
    fs.writeFileSync(target, report, 'utf8');
  }

  return {
    help: false,
    report,
    exitCode: budgetResults.every((result) => result.status === 'PASS') ? 0 : 1,
    budgetResults,
  };
}

module.exports = {
  AREAS,
  BUDGETS,
  BUDGET_EVIDENCE,
  UsageError,
  buildReport,
  helpText,
  inspectBudgets,
  loadBudgetConfig,
  run,
};
