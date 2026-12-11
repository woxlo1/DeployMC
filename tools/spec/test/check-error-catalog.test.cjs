'use strict';

const assert = require('node:assert/strict');
const { test } = require('node:test');

const { compareCatalog, openApiCodes, parseCatalog } = require('../check-error-catalog.cjs');

const CATALOG = `# Errors

| Code | HTTP |
|---|---|
| \`outside.catalog\` | 999 |

## Initial catalog

| Code | Status | Retryable | Meaning |
|---|---|---|---|
| \`auth.required\` | 401 | no | Authentication is required. |
| \`files.not-found\` | 404 | no | The file does not exist. |
| \`console.gap\` | event | n/a | Console messages were dropped. |

## Other section

| Code | Note |
|---|---|
| \`not.a.catalog.row\` | ignored |
`;

const OPENAPI = `
responses:
  '401':
    content:
      application/problem+json:
        example: { type: 'urn:deploymc:error:auth.required' }
  '404':
    content:
      application/problem+json:
        example: { type: 'urn:deploymc:error:files.not-found' }
`;

test('parses only the initial catalog section', () => {
  const parsed = parseCatalog(CATALOG);
  assert.deepEqual(parsed.problems, []);
  assert.deepEqual(
    [...parsed.entries.keys()],
    ['auth.required', 'files.not-found', 'console.gap'],
  );
  assert.equal(parsed.entries.get('auth.required'), '401');
  assert.equal(parsed.entries.get('console.gap'), 'event');
});

test('a consistent catalog has no problems', () => {
  const result = compareCatalog(CATALOG, OPENAPI);
  assert.deepEqual(result.problems, []);
  assert.ok(result.informational.some((message) => message.includes('console.gap')));
});

test('duplicate and malformed rows are reported with line numbers', () => {
  const broken = CATALOG.replace(
    '| `files.not-found` | 404 | no | The file does not exist. |',
    '| `files.not-found` | 404 | no | The file does not exist. |\n| `files.not-found` | 404 | no | Duplicate. |\n| `Bad Code` | 404 | no | Invalid. |\n| `other.code` | nope | no | Invalid status. |',
  );
  const problems = parseCatalog(broken).problems.join('\n');
  assert.match(problems, /duplicate code files\.not-found/);
  assert.match(problems, /invalid code Bad Code/);
  assert.match(problems, /invalid status nope for other\.code/);
});

test('openapi codes are collected from urn literals', () => {
  const codes = openApiCodes(OPENAPI);
  assert.deepEqual([...codes].sort(), ['auth.required', 'files.not-found']);
});

test('an openapi code missing from the catalog is a problem', () => {
  const result = compareCatalog(
    CATALOG,
    OPENAPI + "urn:deploymc:error:metrics.not-found\n",
  );
  assert.ok(
    result.problems.some((message) =>
      message.includes('openapi references uncatalogued code metrics.not-found'),
    ),
  );
});
