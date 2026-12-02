# Multi-file deployment bundle contract

> **Status: WP-5.4 normative contract (2026-12-02) with Java 8 `core.bundle` evidence.** This
> document defines the `deploymc-bundle.json` manifest, the all-or-nothing application phases,
> per-operation snapshot linking, unified rollback, and the reserved bundle upload path. A
> server-free Java 8 `BundleDeployer` implements `manifest`, `atomic-apply`, `snapshot-link`, and
> `rollback` for the non-restart boundary; `UPDATE_FOLDER_PLUGIN` returns `RESTART_PENDING`, no
> health-check execution exists, and no REST route, CLI command, GitHub Action, running server, or
> product consumer exists yet. The deployment state machine is normative in
> [`state-machine.md`](state-machine.md), staging and application decisions are normative in
> [`staging.md`](staging.md), and this document wins when the narrative architecture disagrees.
> Source: master specification WP-5.4 and glossary section 31.4.

## 1. Scope and non-goals

- A bundle is one deployment transaction that applies two or more file operations, or one
  operation, as a single atomic unit. It uses the existing WP-5.2 states and WP-5.3 staging
  boundary; it does not define a second state machine.
- This contract defines manifest syntax, ordering, phase gates, snapshot linkage, and rollback
  scope. It does not define restart countdowns, player notifications, health-check execution,
  UI screens, or transport response shapes.
- Every target is supplied as a sandbox-relative string and MUST be resolved through the host's
  `SandboxResolver` before any file is read, staged, snapshotted, or written. Raw manifest text is
  never converted into a file path.
- A bundle never writes a plugin data folder, DeployMC's protected data, or a target whose load
  state or capability cannot be answered authoritatively by the host.
- Semantically, "atomic" means no observer may see a partially applied bundle and a failed apply
  is always followed by a unified rollback. It does not claim filesystem-level multi-file
  transactions, which operating systems do not provide. Durability comes from the persisted
  deployment record, snapshots, and state transitions.

## 2. Closed vocabulary

| Concept | Closed values |
|---|---|
| Manifest file name | `deploymc-bundle.json` |
| Hash algorithm | `sha256` only, represented as 64 lowercase hexadecimal characters |
| Operation kind | `CREATE_FILE`, `REPLACE_FILE`, `UPDATE_FOLDER_PLUGIN`, `DELETE_FILE` |
| Health-check kind | `PLUGIN_ENABLED`, `SERVER_READY`, `NO_ATTRIBUTED_EXCEPTION` |
| Rollback scope | `BUNDLE` only |
| Rollback order | `REVERSE_OPERATION_ORDER` only |
| Commit mode | `ALL_OR_NOTHING` only |
| Upload consumer | `CLI`, `GITHUB_ACTION` |

Additional operation kinds, health-check kinds, or rollback scopes require a new manifest version
and a specification change. Absence of a health-check result is never success.

## 3. Manifest format

The manifest is strict canonical JSON: sorted object keys, no insignificant whitespace, strict
UTF-8, no BOM, integers only, and no duplicate keys. It must be parsed with a depth no greater
than `maxManifestDepth`, bounded total bytes, and bounded string and array lengths before any
validation or resolver call.

Required top-level keys are `version`, `deploymentId`, `createdAt`, `operations`, and
`healthChecks`. `version` is `1`; `deploymentId` matches `[A-Za-z0-9_-]{1,128}`; `createdAt` is an
ISO-8601 UTC instant with zero offset. `operations` is a non-empty array no longer than
`maxOperations`, and `healthChecks` may be empty but no longer than `maxHealthChecks`.

Each operation has `index`, `kind`, and `target`. `index` is a non-negative decimal integer below
`maxOperations` and operations must be in ascending index order without gaps. `target` is a
sandbox-relative path of at most `maxRelativePathBytes` bytes and is resolved by the host. A
`CREATE_FILE`, `REPLACE_FILE`, or `UPDATE_FOLDER_PLUGIN` operation also carries `declaredSha256`
and `byteCount`. A `DELETE_FILE` operation carries neither. `REPLACE_FILE` and `DELETE_FILE` may
carry `expectedRevision`; a mismatch is a conflict, never an overwrite.

Each health check has `kind` and `timeoutSeconds`, bounded by `maxHealthCheckTimeoutSeconds`.
Check execution belongs to WP-5.6; this contract only fixes the closed vocabulary and the fact
that a declared check must be reported as `NOT_RUN` until that implementation exists.

## 4. Atomic application phases

| Phase | State boundary | Allowed effect | Gate to continue |
|---|---|---|---|
| PARSE | `UPLOADING` | Read and bound the manifest | Canonical JSON, closed vocabulary, all bounds pass |
| RESOLVE | `VALIDATING` | Resolve every target through the host resolver | No duplicate target, protected target, data-folder target, or unresolved path |
| STAGE | `UPLOADING` to `STAGED` | Verify upload digests and stage artifacts | Every `declaredSha256` equals the full-byte upload digest and staged digest |
| SNAPSHOT | `SNAPSHOTTING` | Capture previous bytes or deletion markers for every operation | Every snapshot id is committed to the transaction record |
| APPLY | `APPLYING` | Apply all resolved operations | Every operation reports an applied observation with a matching digest or deletion marker |
| VERIFY | `VERIFYING` | Run declared health checks | Every required check reports success; WP-5.6 execution is not implemented |
| ROLLBACK | `ROLLING_BACK` | Restore every snapshot in reverse order | Every restored path matches its snapshot digest or deletion marker |

No target file may be written before PARSE, RESOLVE, STAGE, and SNAPSHOT all pass. A failure in
APPLY or VERIFY transitions to `FAILED` and then `ROLLING_BACK` under the WP-5.2 state machine.
A client may not request a partial bundle, skip an operation, or suppress a declared health check.
The host MUST record the exact operation order and every applied observation in the deployment
record so a restart can recover without guessing.

## 5. Per-operation snapshots and unified rollback

Before the first target write, the host captures a snapshot for every operation through the
`core.snapshot` boundary. A path that did not exist is recorded as a deletion marker, not as an
absent snapshot. Snapshot ids are written into the transaction record before `APPLYING` is
entered. The host MUST NOT reuse a snapshot from a different deployment or sandbox root.

Rollback is `BUNDLE`-scoped and uses `REVERSE_OPERATION_ORDER`. It restores all operations or
none; a partial rollback is forbidden and reported as `deployments.rollback-incomplete`, followed
by `ROLLBACK_FAILED` and `SAFE_STATE` when the attempt limit is reached. After restoration, every
path is verified against the digest or deletion marker captured in its snapshot. A successful
rollback transitions to `ROLLED_BACK`, never directly to `SUCCEEDED`.

## 6. Upload path and consumers

The reserved upload path is `bundle` under the authenticated deployment API. It accepts one
`deploymc-bundle.json` manifest plus its referenced artifacts in a single request. Authentication
and the `deployments.create` permission are required; a bundle containing JAR content also needs
`deployments.create.jar`. The existing bearer-token gate and RBAC evaluation apply unchanged. The
CLI and GitHub Action are the two intended automation consumers, but no bundle upload command or
Action step exists, and no transport route is added by this contract stage.

The upload boundary records the idempotency key and source (`cli` or `action`) in the deployment
record. It never trusts a client-supplied deployment id to select an existing record, and it
never accepts a manifest that declares a target outside the host's sandbox.

## 7. Compatibility and security impact

Bundles inherit the platform application matrix in
[`docs/compatibility/jar-replacement.md`](../../docs/compatibility/jar-replacement.md): a plugin
JAR operation may only use a strategy the staging contract permits for the observed platform and
load state. This document adds no support tier and changes no platform runtime-evidence row.
Untrusted manifest text is bounded, parsed, and resolved through the same sandbox path boundary as
REST file operations; RBAC, audit, and rate limits are unchanged. A malformed bundle fails closed
before any snapshot or target write.

## 8. Normative data block

The block between the markers is normative and machine-readable. The checker in
`tools/spec/check-bundle.cjs` rejects any drift from these closed values and bounds.

<!-- bundle-data:begin -->
```yaml
version: 1
manifest:
  file: deploymc-bundle.json
  canonical-json: true
  allowed-keys:
    - version
    - deploymentId
    - createdAt
    - operations
    - healthChecks
  required-keys:
    - version
    - deploymentId
    - createdAt
    - operations
    - healthChecks
operation-kinds:
  - id: CREATE_FILE
    direct-write: true
    requires-staging: true
    requires-snapshot: true
    requires-restart: false
    data-folder-target: FORBIDDEN
  - id: REPLACE_FILE
    direct-write: true
    requires-staging: true
    requires-snapshot: true
    requires-restart: false
    data-folder-target: FORBIDDEN
  - id: UPDATE_FOLDER_PLUGIN
    direct-write: false
    requires-staging: true
    requires-snapshot: true
    requires-restart: true
    data-folder-target: FORBIDDEN
  - id: DELETE_FILE
    direct-write: true
    requires-staging: false
    requires-snapshot: true
    requires-restart: false
    data-folder-target: FORBIDDEN
health-check-kinds:
  - PLUGIN_ENABLED
  - SERVER_READY
  - NO_ATTRIBUTED_EXCEPTION
limits:
  maxOperations: 64
  maxArtifactBytes: 268435456
  maxManifestBytes: 1048576
  maxManifestDepth: 32
  maxHealthChecks: 16
  maxHealthCheckTimeoutSeconds: 600
  maxRelativePathBytes: 4096
  maxDeploymentIdBytes: 128
execution:
  prepare-all-before-apply: true
  commit: ALL_OR_NOTHING
  duplicate-targets: FORBIDDEN
  protected-targets: FORBIDDEN
  host-resolution-required: true
rollback:
  scope: BUNDLE
  per-operation-snapshot: REQUIRED
  order: REVERSE_OPERATION_ORDER
  partial-rollback: FORBIDDEN
  verify-after-rollback: REQUIRED
upload:
  path: bundle
  authentication: REQUIRED
  consumers:
    - CLI
    - GITHUB_ACTION
implementation:
  manifest: IMPLEMENTED
  atomic-apply: IMPLEMENTED
  snapshot-link: IMPLEMENTED
  rollback: IMPLEMENTED
  health-checks: NOT_IMPLEMENTED
  rest-route: NOT_IMPLEMENTED
  cli: NOT_IMPLEMENTED
  github-action: NOT_IMPLEMENTED
```
<!-- bundle-data:end -->

## 9. Contract status

`manifest`, `atomic-apply`, `snapshot-link`, and `rollback` are `IMPLEMENTED` by the server-free
Java 8 `core.bundle.BundleManifest` / `BundleDeployer` boundary with `BundleDeployerTest` evidence.
`health-checks`, `rest-route`, `cli`, and `github-action` remain `NOT_IMPLEMENTED`. Declared health
checks are `NOT_RUN`; a non-restart bundle that declares one fails closed and rolls back. A
`UPDATE_FOLDER_PLUGIN` operation records a staged observation and returns `RESTART_PENDING`, not an
applied-success claim; restart orchestration and post-restart verification remain unimplemented.
`manifest`, `atomic-apply`, `snapshot-link`, and `rollback` `IMPLEMENTED` values are evidenced by
`node tools/build/verify-all.cjs`, `.\gradlew.bat spotlessCheck`, `node tools/spec/check-bundle.cjs`,
and `npm --prefix tools/spec run lint:bundle`. No user-facing string is introduced here, so no i18n
catalog change is required. The stable codes catalogued in [`api/errors.md`](../api/errors.md) are
produced for bundle failures by `DeploymentException`, but no transport route is claimed.
