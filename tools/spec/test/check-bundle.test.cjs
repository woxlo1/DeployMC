"use strict";

const assert = require("node:assert/strict");
const test = require("node:test");
const {
  checkBundle,
  extractDataBlock,
  loadBundle,
  SPEC_PATH,
} = require("../check-bundle.cjs");

function fixture() {
  return loadBundle(SPEC_PATH);
}

function clone(value) {
  return JSON.parse(JSON.stringify(value));
}

test("the committed bundle contract is consistent", () => {
  assert.deepEqual(checkBundle(fixture()), []);
});

test("the bundle data block markers are required", () => {
  assert.throws(() => extractDataBlock("# no data\n"), /missing bundle data markers/);
  assert.throws(
    () => extractDataBlock("<!-- bundle-data:begin -->\ntext\n<!-- bundle-data:end -->"),
    /fenced yaml block/,
  );
});

test("required manifest keys are present and allowed", () => {
  const data = clone(fixture());
  data.manifest["required-keys"] = ["version", "deploymentId"];
  const errors = checkBundle(data);
  assert.ok(errors.some((error) => error.includes("missing createdAt")));
  assert.ok(errors.some((error) => error.includes("missing operations")));
  assert.ok(errors.some((error) => error.includes("missing healthChecks")));

  const unknown = clone(fixture());
  unknown.manifest["required-keys"].push("unexpected");
  assert.ok(
    checkBundle(unknown).some((error) => error.includes("unexpected is not an allowed key")),
  );
});

test("every operation requires a snapshot and forbids data-folder targets", () => {
  const data = clone(fixture());
  for (const operation of data["operation-kinds"]) {
    operation["requires-snapshot"] = false;
    operation["data-folder-target"] = "ALLOWED";
  }
  const errors = checkBundle(data);
  for (const operation of data["operation-kinds"]) {
    assert.ok(errors.some((error) => error.includes(`${operation.id}.requires-snapshot`)));
    assert.ok(errors.some((error) => error.includes(`${operation.id}.data-folder-target`)));
  }
});

test("a direct write without staging is only allowed for a deletion", () => {
  const data = clone(fixture());
  const replace = data["operation-kinds"].find((item) => item.id === "REPLACE_FILE");
  replace["requires-staging"] = false;
  assert.ok(checkBundle(data).some((error) => error.includes("REPLACE_FILE.requires-staging")));

  const deletion = clone(fixture());
  const deleteOperation = deletion["operation-kinds"].find((item) => item.id === "DELETE_FILE");
  assert.equal(deleteOperation["direct-write"], true);
  assert.equal(deleteOperation["requires-staging"], false);
  assert.deepEqual(checkBundle(deletion), []);
});

test("the update-folder operation never writes the active target", () => {
  const data = clone(fixture());
  const operation = data["operation-kinds"].find((item) => item.id === "UPDATE_FOLDER_PLUGIN");
  operation["direct-write"] = true;
  operation["requires-restart"] = false;
  const errors = checkBundle(data);
  assert.ok(errors.some((error) => error.includes("UPDATE_FOLDER_PLUGIN.direct-write")));
  assert.ok(errors.some((error) => error.includes("UPDATE_FOLDER_PLUGIN.requires-restart")));
});

test("an unknown or duplicated health-check kind is rejected", () => {
  const unknown = clone(fixture());
  unknown["health-check-kinds"][0] = "CUSTOM_SCRIPT";
  assert.ok(
    checkBundle(unknown).some((error) => error.includes("health-check-kinds: missing")),
  );

  const duplicate = clone(fixture());
  duplicate["health-check-kinds"][1] = duplicate["health-check-kinds"][0];
  assert.ok(
    checkBundle(duplicate).some((error) => error.includes("each closed kind exactly once")),
  );
});

test("a changed bound is rejected", () => {
  const data = clone(fixture());
  data.limits.maxOperations = 128;
  assert.ok(checkBundle(data).some((error) => error.includes("limits.maxOperations")));
});

test("a non-atomic execution claim is rejected", () => {
  const data = clone(fixture());
  data.execution["prepare-all-before-apply"] = false;
  data.execution.commit = "BEST_EFFORT";
  data.execution["duplicate-targets"] = "ALLOWED";
  data.execution["host-resolution-required"] = false;
  const errors = checkBundle(data);
  assert.ok(errors.some((error) => error.includes("prepare-all-before-apply")));
  assert.ok(errors.some((error) => error.includes("execution.commit")));
  assert.ok(errors.some((error) => error.includes("duplicate-targets")));
  assert.ok(errors.some((error) => error.includes("host-resolution-required")));
});

test("a partial or unordered rollback is rejected", () => {
  const data = clone(fixture());
  data.rollback["partial-rollback"] = "ALLOWED";
  data.rollback.order = "OPERATION_ORDER";
  data.rollback["per-operation-snapshot"] = "OPTIONAL";
  const errors = checkBundle(data);
  assert.ok(errors.some((error) => error.includes("rollback.partial-rollback")));
  assert.ok(errors.some((error) => error.includes("rollback.order")));
  assert.ok(errors.some((error) => error.includes("rollback.per-operation-snapshot")));
});

test("an unauthenticated upload or missing consumer is rejected", () => {
  const data = clone(fixture());
  data.upload.authentication = "OPTIONAL";
  data.upload.consumers = ["CLI"];
  const errors = checkBundle(data);
  assert.ok(errors.some((error) => error.includes("upload.authentication")));
  assert.ok(errors.some((error) => error.includes("missing GITHUB_ACTION")));
});

test("an unknown implementation status or an unimplemented claim is rejected", () => {
  const data = clone(fixture());
  data.implementation.manifest = "PARTIAL";
  data.implementation.cli = "IMPLEMENTED";
  data.implementation["health-checks"] = "IMPLEMENTED";
  const errors = checkBundle(data);
  assert.ok(errors.some((error) => error.includes("implementation.manifest")));
  assert.ok(errors.some((error) => error.includes("implementation.cli")));
  assert.ok(errors.some((error) => error.includes("implementation.health-checks")));
});
