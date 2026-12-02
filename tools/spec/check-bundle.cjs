#!/usr/bin/env node
"use strict";

/**
 * Validate the normative bundle data in `specification/deployment/bundle.md`.
 *
 * This checks the specification's own consistency: the manifest vocabulary must be closed and
 * canonical, every operation must be snapshotted with a data-folder target ban, application must
 * be all-or-nothing, rollback must be bundle-scoped, and implementation status uses only closed
 * values; `IMPLEMENTED` may be claimed only for the server-free `core.bundle` boundary.
 */

const fs = require("node:fs");
const path = require("node:path");
const YAML = require("yaml");

const REPO_ROOT = path.resolve(__dirname, "..", "..");
const SPEC_PATH = path.join(REPO_ROOT, "specification", "deployment", "bundle.md");
const BEGIN = "<!-- bundle-data:begin -->";
const END = "<!-- bundle-data:end -->";

const TOP_LEVEL_KEYS = [
  "version",
  "deploymentId",
  "createdAt",
  "operations",
  "healthChecks",
];

const OPERATION_KINDS = {
  CREATE_FILE: { "direct-write": true, "requires-staging": true, "requires-restart": false },
  REPLACE_FILE: { "direct-write": true, "requires-staging": true, "requires-restart": false },
  UPDATE_FOLDER_PLUGIN: {
    "direct-write": false,
    "requires-staging": true,
    "requires-restart": true,
  },
  DELETE_FILE: { "direct-write": true, "requires-staging": false, "requires-restart": false },
};

const HEALTH_CHECK_KINDS = ["PLUGIN_ENABLED", "SERVER_READY", "NO_ATTRIBUTED_EXCEPTION"];

const LIMITS = {
  maxOperations: 64,
  maxArtifactBytes: 268435456,
  maxManifestBytes: 1048576,
  maxManifestDepth: 32,
  maxHealthChecks: 16,
  maxHealthCheckTimeoutSeconds: 600,
  maxRelativePathBytes: 4096,
  maxDeploymentIdBytes: 128,
};

const IMPLEMENTATION_KEYS = [
  "manifest",
  "atomic-apply",
  "snapshot-link",
  "rollback",
  "health-checks",
  "rest-route",
  "cli",
  "github-action",
];

function extractDataBlock(markdown) {
  const start = markdown.indexOf(BEGIN);
  const end = markdown.indexOf(END);
  if (start === -1 || end === -1 || end <= start) {
    throw new Error(`missing bundle data markers (${BEGIN} ... ${END})`);
  }
  const section = markdown.slice(start + BEGIN.length, end);
  const fence = section.match(/```ya?ml\n([\s\S]*?)```/);
  if (!fence) {
    throw new Error("the marked section does not contain a fenced yaml block");
  }
  return YAML.parse(fence[1]);
}

function loadBundle(filePath = SPEC_PATH) {
  return extractDataBlock(fs.readFileSync(filePath, "utf8"));
}

function hasDuplicates(values) {
  return !Array.isArray(values) || new Set(values).size !== values.length;
}

function checkBundle(data) {
  const errors = [];
  const push = (message) => errors.push(message);

  if (!data || typeof data !== "object" || Array.isArray(data)) {
    return ["data block is not a mapping"];
  }
  if (data.version !== 1) {
    push(`version: expected 1, found ${JSON.stringify(data.version)}`);
  }

  const manifest = data.manifest || {};
  if (manifest.file !== "deploymc-bundle.json") {
    push(`manifest.file: expected "deploymc-bundle.json", found ${JSON.stringify(manifest.file)}`);
  }
  if (manifest["canonical-json"] !== true) {
    push("manifest.canonical-json: must be true");
  }
  if (hasDuplicates(manifest["allowed-keys"])) {
    push("manifest.allowed-keys: must be an array without duplicates");
  }
  if (hasDuplicates(manifest["required-keys"])) {
    push("manifest.required-keys: must be an array without duplicates");
  }
  for (const key of manifest["required-keys"] || []) {
    if (!(manifest["allowed-keys"] || []).includes(key)) {
      push(`manifest.required-keys: ${key} is not an allowed key`);
    }
  }
  for (const key of TOP_LEVEL_KEYS) {
    if (!(manifest["required-keys"] || []).includes(key)) {
      push(`manifest.required-keys: missing ${key}`);
    }
  }

  const operations = Array.isArray(data["operation-kinds"]) ? data["operation-kinds"] : [];
  if (operations.length !== Object.keys(OPERATION_KINDS).length) {
    push(`operation-kinds: expected ${Object.keys(OPERATION_KINDS).length} closed kinds`);
  }
  const seenOperations = new Set();
  for (const operation of operations) {
    const id = operation && operation.id;
    if (!Object.hasOwn(OPERATION_KINDS, id)) {
      push(`operation-kinds: unknown kind ${JSON.stringify(id)}`);
      continue;
    }
    if (seenOperations.has(id)) {
      push(`operation-kinds: duplicate kind ${id}`);
    }
    seenOperations.add(id);
    const expected = OPERATION_KINDS[id];
    for (const field of Object.keys(expected)) {
      if (operation[field] !== expected[field]) {
        push(`operation-kinds.${id}.${field}: expected ${expected[field]}`);
      }
    }
    if (operation["requires-snapshot"] !== true) {
      push(`operation-kinds.${id}.requires-snapshot: must be true`);
    }
    if (operation["data-folder-target"] !== "FORBIDDEN") {
      push(`operation-kinds.${id}.data-folder-target: must be FORBIDDEN`);
    }
  }

  const checks = data["health-check-kinds"];
  if (hasDuplicates(checks) || checks.length !== HEALTH_CHECK_KINDS.length) {
    push("health-check-kinds: must contain each closed kind exactly once");
  } else {
    for (const kind of HEALTH_CHECK_KINDS) {
      if (!checks.includes(kind)) {
        push(`health-check-kinds: missing ${kind}`);
      }
    }
  }

  const limits = data.limits || {};
  for (const [name, expected] of Object.entries(LIMITS)) {
    if (limits[name] !== expected) {
      push(`limits.${name}: expected ${expected}, found ${JSON.stringify(limits[name])}`);
    }
  }

  const execution = data.execution || {};
  if (execution["prepare-all-before-apply"] !== true) {
    push("execution.prepare-all-before-apply: must be true");
  }
  if (execution.commit !== "ALL_OR_NOTHING") {
    push("execution.commit: must be ALL_OR_NOTHING");
  }
  if (execution["duplicate-targets"] !== "FORBIDDEN") {
    push("execution.duplicate-targets: must be FORBIDDEN");
  }
  if (execution["protected-targets"] !== "FORBIDDEN") {
    push("execution.protected-targets: must be FORBIDDEN");
  }
  if (execution["host-resolution-required"] !== true) {
    push("execution.host-resolution-required: must be true");
  }

  const rollback = data.rollback || {};
  if (rollback.scope !== "BUNDLE") {
    push("rollback.scope: must be BUNDLE");
  }
  if (rollback["per-operation-snapshot"] !== "REQUIRED") {
    push("rollback.per-operation-snapshot: must be REQUIRED");
  }
  if (rollback.order !== "REVERSE_OPERATION_ORDER") {
    push("rollback.order: must be REVERSE_OPERATION_ORDER");
  }
  if (rollback["partial-rollback"] !== "FORBIDDEN") {
    push("rollback.partial-rollback: must be FORBIDDEN");
  }
  if (rollback["verify-after-rollback"] !== "REQUIRED") {
    push("rollback.verify-after-rollback: must be REQUIRED");
  }

  const upload = data.upload || {};
  if (upload.path !== "bundle") {
    push(`upload.path: expected "bundle", found ${JSON.stringify(upload.path)}`);
  }
  if (upload.authentication !== "REQUIRED") {
    push("upload.authentication: must be REQUIRED");
  }
  const consumers = Array.isArray(upload.consumers) ? upload.consumers : [];
  for (const consumer of ["CLI", "GITHUB_ACTION"]) {
    if (!consumers.includes(consumer)) {
      push(`upload.consumers: missing ${consumer}`);
    }
  }

  const implementation = data.implementation || {};
  const NOT_IMPLEMENTED_ONLY = new Set([
    "health-checks",
    "rest-route",
    "cli",
    "github-action",
  ]);
  for (const key of IMPLEMENTATION_KEYS) {
    const value = implementation[key];
    const allowed = NOT_IMPLEMENTED_ONLY.has(key)
      ? value === "NOT_IMPLEMENTED"
      : value === "NOT_IMPLEMENTED" || value === "IMPLEMENTED";
    if (!allowed) {
      push(`implementation.${key}: must be NOT_IMPLEMENTED or IMPLEMENTED, found ${JSON.stringify(value)}`);
    }
  }

  return errors;
}

function main() {
  const data = loadBundle();
  const errors = checkBundle(data);
  if (errors.length > 0) {
    for (const error of errors) {
      process.stderr.write(`error: ${error}\n`);
    }
    process.exitCode = 1;
    return;
  }
  process.stdout.write(
    `ok  ${path.relative(REPO_ROOT, SPEC_PATH)}  (${TOP_LEVEL_KEYS.length} manifest keys, `
      + `${Object.keys(OPERATION_KINDS).length} operations, ${HEALTH_CHECK_KINDS.length} checks)\n`,
  );
  process.stdout.write("bundle contract validation passed\n");
}

if (require.main === module) {
  main();
}

module.exports = {
  BEGIN,
  END,
  SPEC_PATH,
  checkBundle,
  extractDataBlock,
  loadBundle,
};
