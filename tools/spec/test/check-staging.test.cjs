"use strict";

const assert = require("node:assert/strict");
const test = require("node:test");
const {
  checkStaging,
  extractDataBlock,
  loadStaging,
  matches,
  selectStrategy,
  SPEC_PATH,
} = require("../check-staging.cjs");

function fixture() {
  return loadStaging(SPEC_PATH);
}

function clone(value) {
  return JSON.parse(JSON.stringify(value));
}

test("the committed staging contract is consistent", () => {
  assert.deepEqual(checkStaging(fixture()), []);
});

test("the staging data block markers are required", () => {
  assert.throws(() => extractDataBlock("# no data\n"), /missing staging data markers/);
  assert.throws(
    () => extractDataBlock("<!-- staging-data:begin -->\ntext\n<!-- staging-data:end -->"),
    /fenced yaml block/,
  );
});

test("every closed observation combination is covered exactly once", () => {
  const data = fixture();
  const observed = [];
  for (const loaded of [false, true]) {
    for (const updateFolder of [false, true]) {
      for (const restartSwap of [false, true]) {
        for (const directReplace of [false, true]) {
          const observation = {
            loaded,
            "update-folder": updateFolder,
            "restart-time-swap": restartSwap,
            "direct-replace": directReplace,
          };
          const matching = data.decisions.filter((decision) => matches(decision.when, observation));
          assert.equal(matching.length, 1, JSON.stringify(observation));
          observed.push(selectStrategy(data, observation));
        }
      }
    }
  }
  assert.equal(observed.length, 16);
  assert.equal(observed.filter((strategy) => strategy === "DIRECT_UNLOADED").length, 1);
});

test("a loaded target never selects a direct-write strategy", () => {
  for (const updateFolder of [false, true]) {
    for (const restartSwap of [false, true]) {
      for (const directReplace of [false, true]) {
        const strategy = selectStrategy(fixture(), {
          loaded: true,
          "update-folder": updateFolder,
          "restart-time-swap": restartSwap,
          "direct-replace": directReplace,
        });
        assert.notEqual(strategy, "DIRECT_UNLOADED");
      }
    }
  }
});

test("a duplicate decision is rejected", () => {
  const data = clone(fixture());
  data.decisions.push(clone(data.decisions[0]));
  const errors = checkStaging(data);
  assert.ok(errors.some((error) => error.includes("matched 2 rules")));
  assert.ok(errors.some((error) => error.includes("duplicate id")));
});

test("a direct-write strategy for a loaded target is rejected", () => {
  const data = clone(fixture());
  const loadedRefusal = data.decisions.find((decision) => decision.id === "refuse-loaded-without-safe-strategy");
  loadedRefusal.when["direct-replace"] = false;
  data.decisions.unshift({
    id: "unsafe-direct-loaded",
    when: {
      loaded: true,
      "update-folder": false,
      "restart-time-swap": false,
      "direct-replace": true,
    },
    strategy: "DIRECT_UNLOADED",
  });
  const errors = checkStaging(data);
  assert.ok(errors.some((error) => error.includes("direct-write strategy for a loaded target")));
});

test("a changed bound is rejected", () => {
  const data = clone(fixture());
  data.limits.maxArtifactBytes = 536870912;
  assert.ok(checkStaging(data).some((error) => error.includes("limits.maxArtifactBytes")));
});

test("an unrecorded runtime platform claim is rejected", () => {
  const data = clone(fixture());
  data.platforms[0]["runtime-evidence"] = "PASS";
  assert.ok(
    checkStaging(data).some((error) => error.includes("recorded CI evidence object")),
  );
});

test("partial runtime evidence is rejected", () => {
  const data = clone(fixture());
  data.platforms[0]["runtime-evidence"] = { status: "PASS" };
  const errors = checkStaging(data);
  assert.ok(errors.some((error) => error.includes("runtime-evidence.ci-run")));
  assert.ok(errors.some((error) => error.includes("runtime-evidence.merged-commit")));
  assert.ok(errors.some((error) => error.includes("runtime-evidence.operating-systems")));
  assert.ok(errors.some((error) => error.includes("runtime-evidence.server-build")));
  assert.ok(errors.some((error) => error.includes("runtime-evidence.observed-at")));
});

test("a platform that permits direct replacement while loaded is rejected", () => {
  const data = clone(fixture());
  data.platforms[0]["direct-replace-loaded"] = "ALLOWED";
  assert.ok(
    checkStaging(data).some((error) => error.includes("direct-replace-loaded must be FORBIDDEN")),
  );
});
