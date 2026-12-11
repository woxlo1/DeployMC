'use strict';

/**
 * Compares two OpenAPI 3.1 documents and reports breaking API changes.
 *
 * Usage:
 *   node check-breaking.cjs <baseline> <current>
 *   node check-breaking.cjs --write-baseline <current> <baseline>
 *
 * The baseline is the last approved API contract. Refreshing it is an explicit,
 * reviewed act; normal invocations never write.
 */

const fs = require('node:fs');
const path = require('node:path');
const YAML = require('yaml');

const METHODS = ['get', 'put', 'post', 'delete', 'options', 'head', 'patch', 'trace'];
const MAX_REF_DEPTH = 8;

function readDocument(file) {
  return YAML.parse(fs.readFileSync(file, 'utf8'));
}

function resolve(node, document) {
  let current = node;
  for (let depth = 0; depth < MAX_REF_DEPTH && current && current.$ref; depth += 1) {
    const ref = current.$ref;
    if (typeof ref !== 'string' || !ref.startsWith('#/')) {
      return null;
    }
    let target = document;
    for (const segment of ref.slice(2).split('/')) {
      const key = segment.replace(/~1/g, '/').replace(/~0/g, '~');
      target = target && typeof target === 'object' ? target[key] : undefined;
    }
    current = target;
  }
  return current;
}

function compareDocuments(baseline, current) {
  const result = { breaking: [], informational: [] };
  comparePaths(baseline, current, result);
  compareComponents(baseline, current, result);
  return result;
}

function comparePaths(baseline, current, result) {
  const baselinePaths = baseline.paths || {};
  const currentPaths = current.paths || {};
  for (const route of Object.keys(baselinePaths)) {
    if (!currentPaths[route]) {
      result.breaking.push(`removed path ${route}`);
      continue;
    }
    for (const method of METHODS) {
      const baselineOperation = baselinePaths[route][method];
      if (!baselineOperation) {
        continue;
      }
      const currentOperation = currentPaths[route][method];
      const operation = `${method.toUpperCase()} ${route}`;
      if (!currentOperation) {
        result.breaking.push(`removed operation ${operation}`);
        continue;
      }
      if (
        baselineOperation.operationId &&
        baselineOperation.operationId !== currentOperation.operationId
      ) {
        result.breaking.push(`changed operationId for ${operation}`);
      }
      compareParameters(baselineOperation, currentOperation, baseline, current, operation, result);
      compareResponses(baselineOperation, currentOperation, baseline, current, operation, result);
      compareSecurity(baselineOperation, currentOperation, baseline, current, operation, result);
    }
  }
  for (const route of Object.keys(currentPaths)) {
    if (!baselinePaths[route]) {
      result.informational.push(`added path ${route}`);
    }
  }
}

function compareParameters(
  baselineOperation,
  currentOperation,
  baseline,
  current,
  operation,
  result,
) {
  const baselineParameters = parametersOf(baselineOperation, baseline);
  const currentParameters = parametersOf(currentOperation, current);
  for (const key of baselineParameters.keys()) {
    if (!currentParameters.has(key)) {
      result.breaking.push(`removed parameter ${key} from ${operation}`);
    }
  }
  for (const entry of currentParameters.entries()) {
    const [key, parameter] = entry;
    const previous = baselineParameters.get(key);
    if (!previous && parameter.required === true) {
      result.breaking.push(`added required parameter ${key} to ${operation}`);
    } else if (previous && previous.required !== true && parameter.required === true) {
      result.breaking.push(`parameter ${key} became required on ${operation}`);
    }
  }
}

function parametersOf(operation, document) {
  const parameters = new Map();
  for (const raw of operation.parameters || []) {
    const parameter = resolve(raw, document);
    if (parameter && parameter.name && parameter.in) {
      parameters.set(`${parameter.in}:${parameter.name}`, parameter);
    }
  }
  return parameters;
}

function compareResponses(
  baselineOperation,
  currentOperation,
  baseline,
  current,
  operation,
  result,
) {
  const baselineResponses = baselineOperation.responses || {};
  const currentResponses = currentOperation.responses || {};
  for (const status of Object.keys(baselineResponses)) {
    const baselineResponse = resolve(baselineResponses[status], baseline);
    const currentResponse = resolve(currentResponses[status], current);
    if (!currentResponse) {
      result.breaking.push(`removed response ${status} from ${operation}`);
      continue;
    }
    const baselineContent = (baselineResponse && baselineResponse.content) || {};
    const currentContent = (currentResponse && currentResponse.content) || {};
    for (const mediaType of Object.keys(baselineContent)) {
      if (!currentContent[mediaType]) {
        result.breaking.push(`removed media type ${mediaType} from ${status} on ${operation}`);
        continue;
      }
      compareSchema(
        baselineContent[mediaType].schema,
        currentContent[mediaType].schema,
        baseline,
        current,
        `${operation} ${status} ${mediaType}`,
        result,
      );
    }
  }
}

function compareSecurity(baselineOperation, currentOperation, baseline, current, operation, result) {
  const baselineSecurity =
    baselineOperation.security !== undefined ? baselineOperation.security : baseline.security;
  const currentSecurity =
    currentOperation.security !== undefined ? currentOperation.security : current.security;
  const baselineRequired = Array.isArray(baselineSecurity) && baselineSecurity.length > 0;
  const currentRequired = Array.isArray(currentSecurity) && currentSecurity.length > 0;
  if (baselineRequired && !currentRequired) {
    result.breaking.push(`removed security requirement from ${operation}`);
  }
}

function compareComponents(baseline, current, result) {
  const baselineSchemas = (baseline.components && baseline.components.schemas) || {};
  const currentSchemas = (current.components && current.components.schemas) || {};
  for (const name of Object.keys(baselineSchemas)) {
    if (!currentSchemas[name]) {
      result.breaking.push(`removed component schema ${name}`);
      continue;
    }
    compareSchema(
      { $ref: `#/components/schemas/${name}` },
      { $ref: `#/components/schemas/${name}` },
      baseline,
      current,
      `schema ${name}`,
      result,
    );
  }
}

function compareSchema(baselineSchema, currentSchema, baseline, current, where, result) {
  const before = resolve(baselineSchema, baseline);
  const after = resolve(currentSchema, current);
  if (!before || !after) {
    return;
  }
  if (before.type && after.type) {
    const beforeType = normalizeType(before.type);
    const afterType = normalizeType(after.type);
    if (beforeType !== afterType) {
      result.breaking.push(`changed type of ${where} from ${beforeType} to ${afterType}`);
      return;
    }
  }
  if (Array.isArray(before.enum)) {
    const currentValues = new Set(Array.isArray(after.enum) ? after.enum : []);
    for (const value of before.enum) {
      if (!currentValues.has(value)) {
        result.breaking.push(`removed enum value ${JSON.stringify(value)} from ${where}`);
      }
    }
    if (!Array.isArray(after.enum)) {
      result.breaking.push(`removed enum from ${where}`);
    }
    return;
  }
  const beforeProperties = before.properties || {};
  const afterProperties = after.properties || {};
  const beforeRequired = new Set(before.required || []);
  const afterRequired = new Set(after.required || []);
  for (const property of Object.keys(beforeProperties)) {
    if (!afterProperties[property]) {
      result.breaking.push(`removed property ${property} from ${where}`);
      continue;
    }
    compareSchema(
      beforeProperties[property],
      afterProperties[property],
      baseline,
      current,
      `${where}.${property}`,
      result,
    );
  }
  for (const property of Object.keys(afterProperties)) {
    if (!beforeProperties[property]) {
      if (afterRequired.has(property)) {
        result.breaking.push(`added required property ${property} to ${where}`);
      } else {
        result.informational.push(`added optional property ${property} to ${where}`);
      }
    }
  }
  for (const property of beforeRequired) {
    if (!afterRequired.has(property) && afterProperties[property]) {
      result.informational.push(`property ${property} is no longer required on ${where}`);
    }
  }
  if (before.items && after.items) {
    compareSchema(before.items, after.items, baseline, current, `${where}[]`, result);
  }
}

function normalizeType(type) {
  if (Array.isArray(type)) {
    return type.slice().sort().join('|');
  }
  return typeof type === 'string' ? type : null;
}

function writeBaseline(currentFile, baselineFile) {
  fs.mkdirSync(path.dirname(baselineFile), { recursive: true });
  fs.copyFileSync(currentFile, baselineFile);
  process.stdout.write(`wrote baseline ${baselineFile} from ${currentFile}\n`);
}

function main(argv) {
  if (argv.length === 3 && argv[0] === '--write-baseline') {
    writeBaseline(argv[1], argv[2]);
    return 0;
  }
  if (argv.length !== 2) {
    process.stderr.write(
      'usage: check-breaking.cjs <baseline> <current> | --write-baseline <current> <baseline>\n',
    );
    return 2;
  }
  const result = compareDocuments(readDocument(argv[0]), readDocument(argv[1]));
  for (const message of result.informational) {
    process.stdout.write(`info: ${message}\n`);
  }
  for (const message of result.breaking) {
    process.stdout.write(`breaking: ${message}\n`);
  }
  if (result.breaking.length > 0) {
    process.stderr.write(`breaking API changes: ${result.breaking.length}\n`);
    return 1;
  }
  process.stdout.write('no breaking API changes\n');
  return 0;
}

if (require.main === module) {
  process.exitCode = main(process.argv.slice(2));
}

module.exports = { compareDocuments, main, writeBaseline };
