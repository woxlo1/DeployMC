'use strict';

/**
 * Validates the API error catalog against the OpenAPI document.
 *
 * Usage: node check-error-catalog.cjs <errors.md> <openapi.yaml>
 *
 * Fails when a catalog row is malformed or duplicated, or when OpenAPI
 * references an error code the catalog does not declare. Catalog codes
 * without an OpenAPI reference are informational only.
 */

const fs = require('node:fs');

const CODE_PATTERN = /^[a-z][a-z0-9]*(\.[a-z][a-z0-9-]*)+$/;
const ROW = /^\|\s*`([^`]+)`\s*\|\s*([^|]+?)\s*\|/;
const URN = /urn:deploymc:error:([a-z0-9.-]+)/g;

function catalogLines(text) {
  const lines = text.split(/\r?\n/);
  const collected = [];
  let inCatalog = false;
  for (let index = 0; index < lines.length; index += 1) {
    const line = lines[index];
    if (/^##\s/.test(line)) {
      inCatalog = /initial catalog/i.test(line);
      continue;
    }
    if (inCatalog) {
      collected.push({ line, number: index + 1 });
    }
  }
  return collected;
}

function parseCatalog(text) {
  const entries = new Map();
  const problems = [];
  for (const entry of catalogLines(text)) {
    const match = ROW.exec(entry.line.trim());
    if (!match) {
      continue;
    }
    const code = match[1].trim();
    const status = match[2].trim();
    if (!CODE_PATTERN.test(code)) {
      problems.push(`line ${entry.number}: invalid code ${code}`);
    }
    if (entries.has(code)) {
      problems.push(`line ${entry.number}: duplicate code ${code}`);
    }
    if (!/^(\d{3}|[A-Z]+( or [A-Z]+)*|event|n\/a)(\s+\([a-z]+\))?$/.test(status)) {
      problems.push(`line ${entry.number}: invalid status ${status} for ${code}`);
    }
    entries.set(code, status);
  }
  return { entries, problems };
}

function openApiCodes(text) {
  const codes = new Set();
  let match;
  while ((match = URN.exec(text)) !== null) {
    codes.add(match[1]);
  }
  return codes;
}

function compareCatalog(catalogText, openApiText) {
  const catalog = parseCatalog(catalogText);
  const problems = catalog.problems.slice();
  const referenced = openApiCodes(openApiText);
  for (const code of referenced) {
    if (!catalog.entries.has(code)) {
      problems.push(`openapi references uncatalogued code ${code}`);
    }
  }
  const informational = [];
  for (const code of catalog.entries.keys()) {
    if (!referenced.has(code)) {
      informational.push(`catalogued code ${code} is not referenced by openapi`);
    }
  }
  return { problems, informational };
}

function main(argv) {
  if (argv.length !== 2) {
    process.stderr.write('usage: check-error-catalog.cjs <errors.md> <openapi.yaml>\n');
    return 2;
  }
  const result = compareCatalog(
    fs.readFileSync(argv[0], 'utf8'),
    fs.readFileSync(argv[1], 'utf8'),
  );
  for (const message of result.informational) {
    process.stdout.write(`info: ${message}\n`);
  }
  for (const message of result.problems) {
    process.stdout.write(`error: ${message}\n`);
  }
  if (result.problems.length > 0) {
    process.stderr.write(`error catalog problems: ${result.problems.length}\n`);
    return 1;
  }
  process.stdout.write('error catalog is consistent with OpenAPI\n');
  return 0;
}

if (require.main === module) {
  process.exitCode = main(process.argv.slice(2));
}

module.exports = { compareCatalog, openApiCodes, parseCatalog };
