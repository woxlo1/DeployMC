'use strict';

const assert = require('node:assert/strict');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const { test } = require('node:test');
const YAML = require('yaml');

const { compareDocuments, writeBaseline } = require('../check-breaking.cjs');

const BASELINE = `
openapi: 3.1.0
info: { title: test, version: '0.1.0' }
security: [{ bearerAuth: [] }]
paths:
  /api/v1/things:
    get:
      operationId: listThings
      parameters:
        - { name: cursor, in: query, required: false, schema: { type: string } }
      responses:
        '200':
          description: ok
          content:
            application/json:
              schema: { $ref: '#/components/schemas/ThingList' }
        '429': { description: limited }
components:
  schemas:
    ThingList:
      type: object
      required: [items]
      properties:
        items:
          type: array
          items: { $ref: '#/components/schemas/Thing' }
        nextCursor: { type: string }
    Thing:
      type: object
      required: [id]
      properties:
        id: { type: string }
        name: { type: string }
        level: { type: string, enum: [A, B] }
`;

function parse(text) {
  return YAML.parse(text);
}

test('identical documents report no breaking changes', () => {
  const document = parse(BASELINE);
  assert.deepEqual(compareDocuments(document, document).breaking, []);
});

test('removing a path, operation, response, or parameter is breaking', () => {
  const baseline = parse(BASELINE);

  const removedPath = parse(BASELINE);
  delete removedPath.paths['/api/v1/things'];
  assert.ok(
    compareDocuments(baseline, removedPath).breaking.some((message) =>
      message.includes('removed path /api/v1/things'),
    ),
  );

  const removedOperation = parse(BASELINE);
  delete removedOperation.paths['/api/v1/things'].get;
  assert.ok(
    compareDocuments(baseline, removedOperation).breaking.some((message) =>
      message.includes('removed operation GET /api/v1/things'),
    ),
  );

  const removedResponse = parse(BASELINE);
  delete removedResponse.paths['/api/v1/things'].get.responses['429'];
  assert.ok(
    compareDocuments(baseline, removedResponse).breaking.some((message) =>
      message.includes('removed response 429'),
    ),
  );

  const removedParameter = parse(BASELINE);
  removedParameter.paths['/api/v1/things'].get.parameters = [];
  assert.ok(
    compareDocuments(baseline, removedParameter).breaking.some((message) =>
      message.includes('removed parameter query:cursor'),
    ),
  );
});

test('an added required parameter is breaking', () => {
  const current = parse(BASELINE);
  current.paths['/api/v1/things'].get.parameters.push({
    name: 'limit',
    in: 'query',
    required: true,
    schema: { type: 'integer' },
  });
  assert.ok(
    compareDocuments(parse(BASELINE), current).breaking.some((message) =>
      message.includes('added required parameter query:limit'),
    ),
  );
});

test('removed schema properties and enum values are breaking', () => {
  const removedProperty = parse(BASELINE);
  delete removedProperty.components.schemas.Thing.properties.name;
  assert.ok(
    compareDocuments(parse(BASELINE), removedProperty).breaking.some((message) =>
      message.includes('removed property name from schema Thing'),
    ),
  );

  const narrowedEnum = parse(BASELINE);
  narrowedEnum.components.schemas.Thing.properties.level.enum = ['A'];
  assert.ok(
    compareDocuments(parse(BASELINE), narrowedEnum).breaking.some((message) =>
      message.includes('removed enum value "B" from schema Thing.level'),
    ),
  );

  const changedType = parse(BASELINE);
  changedType.components.schemas.Thing.properties.id.type = 'integer';
  assert.ok(
    compareDocuments(parse(BASELINE), changedType).breaking.some((message) =>
      message.includes('changed type of schema Thing.id'),
    ),
  );
});

test('an added optional property is informational only', () => {
  const current = parse(BASELINE);
  current.components.schemas.Thing.properties.extra = { type: 'string' };
  const result = compareDocuments(parse(BASELINE), current);
  assert.deepEqual(result.breaking, []);
  assert.ok(
    result.informational.some((message) =>
      message.includes('added optional property extra to schema Thing'),
    ),
  );
});

test('removing security is breaking', () => {
  const current = parse(BASELINE);
  current.paths['/api/v1/things'].get.security = [];
  assert.ok(
    compareDocuments(parse(BASELINE), current).breaking.some((message) =>
      message.includes('removed security requirement from GET /api/v1/things'),
    ),
  );
});

test('writeBaseline copies the current document', () => {
  const directory = fs.mkdtempSync(path.join(os.tmpdir(), 'deploymc-breaking-'));
  const currentFile = path.join(directory, 'openapi.yaml');
  const baselineFile = path.join(directory, 'baseline', 'openapi.yaml');
  fs.writeFileSync(currentFile, BASELINE);
  writeBaseline(currentFile, baselineFile);
  assert.equal(fs.readFileSync(baselineFile, 'utf8'), BASELINE);
});
