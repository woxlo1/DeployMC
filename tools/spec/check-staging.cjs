#!/usr/bin/env node
"use strict";

/**
 * Validate the normative staging data in `specification/deployment/staging.md`.
 *
 * This checks the specification's own consistency: the application decision table must be
 * closed, must never directly replace a loaded target, and must allow a runtime claim only with
 * complete CI evidence on both required operating systems.
 */

const fs = require("node:fs");
const path = require("node:path");
const YAML = require("yaml");

const REPO_ROOT = path.resolve(__dirname, "..", "..");
const SPEC_PATH = path.join(REPO_ROOT, "specification", "deployment", "staging.md");
const BEGIN = "<!-- staging-data:begin -->";
const END = "<!-- staging-data:end -->";

const STRATEGY_EXPECTATION = {
  UPDATE_FOLDER: { directWrite: false, requiresRestart: true, capability: "update-folder" },
  RESTART_TIME_SWAP: { directWrite: false, requiresRestart: true, capability: "restart-time-swap" },
  DIRECT_UNLOADED: { directWrite: true, requiresRestart: false, capability: "direct-replace" },
  REFUSE: { directWrite: false, requiresRestart: false, capability: "none" },
};

const LIMITS = {
  maxArtifactBytes: 268435456,
  maxArtifacts: 64,
  maxManifestBytes: 1048576,
  maxRelativePathBytes: 4096,
  maxDeploymentIdBytes: 128,
  maxTargetNameBytes: 255,
};

const PLATFORMS = [
  "PAPER",
  "FOLIA",
  "SPIGOT",
  "CRAFTBUKKIT",
  "BUNGEE",
  "WATERFALL",
  "VELOCITY",
  "STANDALONE",
];

const DECISION_FIELDS = ["loaded", "update-folder", "restart-time-swap", "direct-replace"];
const UPDATE_FOLDER_STATES = new Set(["SOURCE_DOCUMENTED", "UNVERIFIED", "HOST_CONTROLLED"]);

function extractDataBlock(markdown) {
  const start = markdown.indexOf(BEGIN);
  const end = markdown.indexOf(END);
  if (start === -1 || end === -1 || end <= start) {
    throw new Error(`missing staging data markers (${BEGIN} ... ${END})`);
  }
  const section = markdown.slice(start + BEGIN.length, end);
  const fence = section.match(/```ya?ml\n([\s\S]*?)```/);
  if (!fence) {
    throw new Error("the marked section does not contain a fenced yaml block");
  }
  return YAML.parse(fence[1]);
}

function matches(when, observation) {
  return DECISION_FIELDS.every((field) => {
    const expected = when[field];
    return expected === "any" || expected === observation[field];
  });
}

function selectStrategy(data, observation) {
  for (const decision of data.decisions || []) {
    if (matches(decision.when || {}, observation)) {
      return decision.strategy;
    }
  }
  return null;
}

function checkStaging(data) {
  const errors = [];
  const push = (message) => errors.push(message);

  if (!data || typeof data !== "object") {
    return ["data block is not a mapping"];
  }
  if (data.version !== 1) {
    push(`version: expected 1, found ${JSON.stringify(data.version)}`);
  }

  const layout = data.layout || {};
  if (layout.root !== ".deploymc/staging") {
    push(`layout.root: expected ".deploymc/staging", found ${JSON.stringify(layout.root)}`);
  }
  if (!String(layout.transaction || "").includes("{deploymentId}")) {
    push("layout.transaction: must contain {deploymentId}");
  }
  if (
    !String(layout.artifact || "").includes("{artifactIndex}") ||
    !String(layout.artifact || "").includes("{safeTargetName}")
  ) {
    push("layout.artifact: must contain {artifactIndex} and {safeTargetName}");
  }
  if (layout.temporarySuffix !== ".part") {
    push(`layout.temporarySuffix: expected ".part", found ${JSON.stringify(layout.temporarySuffix)}`);
  }
  if (layout.manifest !== "manifest.json") {
    push(`layout.manifest: expected "manifest.json", found ${JSON.stringify(layout.manifest)}`);
  }

  const limits = data.limits || {};
  for (const [name, expected] of Object.entries(LIMITS)) {
    if (limits[name] !== expected) {
      push(`limits.${name}: expected ${expected}, found ${JSON.stringify(limits[name])}`);
    }
  }

  const strategies = Array.isArray(data.strategies) ? data.strategies : [];
  const strategyById = new Map();
  for (const strategy of strategies) {
    const id = strategy && strategy.id;
    const expected = STRATEGY_EXPECTATION[id];
    if (!expected) {
      push(`strategies: unknown strategy ${JSON.stringify(id)}`);
      continue;
    }
    if (strategyById.has(id)) {
      push(`strategies.${id}: duplicate strategy`);
    }
    strategyById.set(id, strategy);
    if (strategy["direct-write"] !== expected.directWrite) {
      push(`strategies.${id}: direct-write must be ${expected.directWrite}`);
    }
    if (strategy["requires-restart"] !== expected.requiresRestart) {
      push(`strategies.${id}: requires-restart must be ${expected.requiresRestart}`);
    }
    if (strategy.capability !== expected.capability) {
      push(`strategies.${id}: capability must be ${expected.capability}`);
    }
  }
  for (const id of Object.keys(STRATEGY_EXPECTATION)) {
    if (!strategyById.has(id)) {
      push(`strategies: missing ${id}`);
    }
  }

  const decisions = Array.isArray(data.decisions) ? data.decisions : [];
  const decisionIds = new Set();
  for (const decision of decisions) {
    if (!decision || typeof decision.id !== "string" || decision.id.length === 0) {
      push("decisions: every entry needs an id");
      continue;
    }
    if (decisionIds.has(decision.id)) {
      push(`decisions.${decision.id}: duplicate id`);
    }
    decisionIds.add(decision.id);
    if (!strategyById.has(decision.strategy)) {
      push(`decisions.${decision.id}: unknown strategy ${JSON.stringify(decision.strategy)}`);
    }
    const when = decision.when || {};
    const keys = Object.keys(when);
    if (keys.length !== DECISION_FIELDS.length || !DECISION_FIELDS.every((field) => keys.includes(field))) {
      push(`decisions.${decision.id}: when must contain exactly ${DECISION_FIELDS.join(", ")}`);
    }
    for (const field of DECISION_FIELDS) {
      if (![true, false, "any"].includes(when[field])) {
        push(`decisions.${decision.id}.${field}: must be true, false, or any`);
      }
    }
  }

  const combinations = [];
  for (const loaded of [false, true]) {
    for (const updateFolder of [false, true]) {
      for (const restartSwap of [false, true]) {
        for (const directReplace of [false, true]) {
          combinations.push({
            loaded,
            "update-folder": updateFolder,
            "restart-time-swap": restartSwap,
            "direct-replace": directReplace,
          });
        }
      }
    }
  }

  for (const observation of combinations) {
    const matched = decisions.filter((decision) => matches(decision.when || {}, observation));
    const label = `loaded=${observation.loaded} update=${observation["update-folder"]} ` +
      `restart=${observation["restart-time-swap"]} direct=${observation["direct-replace"]}`;
    if (matched.length !== 1) {
      push(`decisions: ${label} matched ${matched.length} rules; exactly one is required`);
      continue;
    }
    const strategy = strategyById.get(matched[0].strategy);
    if (observation.loaded && strategy && strategy["direct-write"] === true) {
      push(`decisions: ${label} selects a direct-write strategy for a loaded target`);
    }
    if (observation.loaded && strategy && strategy.capability === "update-folder") {
      // The update folder does not write the active JAR, so this is allowed. Documented here so
      // future changes do not accidentally turn it into a direct-write path.
      if (strategy["direct-write"] !== false) {
        push(`decisions: ${label} must not write the active JAR through the update folder`);
      }
    }
  }

  const platforms = Array.isArray(data.platforms) ? data.platforms : [];
  const platformIds = new Set();
  for (const platform of platforms) {
    const id = platform && platform.id;
    if (!PLATFORMS.includes(id)) {
      push(`platforms: unknown platform ${JSON.stringify(id)}`);
      continue;
    }
    if (platformIds.has(id)) {
      push(`platforms.${id}: duplicate platform`);
    }
    platformIds.add(id);
    if (!UPDATE_FOLDER_STATES.has(platform["update-folder"])) {
      push(`platforms.${id}: update-folder has an unsupported value`);
    }
    if (platform["direct-replace-loaded"] !== "FORBIDDEN") {
      push(`platforms.${id}: direct-replace-loaded must be FORBIDDEN`);
    }
    const evidence = platform["runtime-evidence"];
    if (evidence === "NOT_RUN") {
      continue;
    }
    if (!evidence || typeof evidence !== "object" || Array.isArray(evidence)) {
      push(`platforms.${id}: runtime-evidence must be NOT_RUN or a recorded CI evidence object`);
      continue;
    }
    if (id !== "PAPER") {
      push(`platforms.${id}: recorded runtime evidence is only allowed for PAPER in v1`);
    }
    if (evidence.status !== "PASS") {
      push(`platforms.${id}: runtime-evidence.status must be PASS`);
    }
    if (typeof evidence["ci-run"] !== "string" || !/^\d+$/.test(evidence["ci-run"])) {
      push(`platforms.${id}: runtime-evidence.ci-run must be a numeric CI run id`);
    }
    if (
      typeof evidence["merged-commit"] !== "string"
      || !/^[0-9a-f]{40}$/.test(evidence["merged-commit"])
    ) {
      push(`platforms.${id}: runtime-evidence.merged-commit must be a full sha1`);
    }
    const systems = evidence["operating-systems"];
    if (
      !Array.isArray(systems)
      || !systems.includes("ubuntu-latest")
      || !systems.includes("windows-latest")
    ) {
      push(`platforms.${id}: runtime-evidence.operating-systems must include Ubuntu and Windows`);
    }
    if (typeof evidence["server-build"] !== "string" || evidence["server-build"].length === 0) {
      push(`platforms.${id}: runtime-evidence.server-build is required`);
    }
    if (
      typeof evidence["observed-at"] !== "string"
      || !/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}Z$/.test(evidence["observed-at"])
    ) {
      push(`platforms.${id}: runtime-evidence.observed-at must be an ISO UTC timestamp`);
    }
  }
  for (const id of PLATFORMS) {
    if (!platformIds.has(id)) {
      push(`platforms: missing ${id}`);
    }
  }
  if (platforms.filter((platform) => platform["update-folder"] === "SOURCE_DOCUMENTED").length !== 1) {
    push('platforms: only PAPER may be SOURCE_DOCUMENTED in v1');
  }
  const paper = platforms.find((platform) => platform.id === "PAPER");
  if (paper && paper["update-folder"] !== "SOURCE_DOCUMENTED") {
    push('platforms.PAPER: update-folder must be SOURCE_DOCUMENTED in v1');
  }

  return errors;
}

function loadStaging(filePath = SPEC_PATH) {
  return extractDataBlock(fs.readFileSync(filePath, "utf8"));
}

function main() {
  let data;
  try {
    data = loadStaging();
  } catch (error) {
    process.stderr.write(`staging contract: ${error.message}\n`);
    return 1;
  }
  const errors = checkStaging(data);
  if (errors.length > 0) {
    for (const error of errors) {
      process.stderr.write(`error  ${error}\n`);
    }
    process.stderr.write("staging contract validation failed\n");
    return 1;
  }
  process.stdout.write(
    `ok  specification/deployment/staging.md  (${data.strategies.length} strategies, ` +
      `${data.decisions.length} decisions, ${data.platforms.length} platforms)\n`,
  );
  process.stdout.write("staging contract validation passed\n");
  return 0;
}

if (require.main === module) {
  process.exitCode = main();
}

module.exports = {
  checkStaging,
  extractDataBlock,
  loadStaging,
  matches,
  selectStrategy,
  SPEC_PATH,
};
