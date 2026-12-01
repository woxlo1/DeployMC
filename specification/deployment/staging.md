# Deployment staging and application strategy contract

> **Status: WP-5.3 normative contract (2026-11-30).** This document defines the staging layout,
> hash chain, closed application decision table, and compatibility evidence requirements. A
> server-free Java 8 `core.staging` boundary implements the staging, manifest, verification, and
> decision parts of this contract. It does not claim that a host apply mechanism, restart mechanism,
> platform application path, REST route, or real loaded-JAR runtime evidence exists. The narrative
> design is in
> [`docs/architecture/deployment-state-machine.md`](../../docs/architecture/deployment-state-machine.md);
> this document wins when the two disagree. Source: master specification WP-5.3 and Part 9.4.

## 1. Scope and non-goals

- This contract covers the interval between a committed upload and the moment an applied artifact
  is observed. It does not define REST resource shapes, restart countdowns, health checks, or
  rollback execution.
- The staging boundary consumes only host-resolved `SandboxPath` values and immutable, bounded
  host observations. It never converts an untrusted request string into a file path.
- It never loads a JAR, reflects on server internals, uses NMS, infers capabilities from a plugin
  descriptor, or treats absence of evidence as capability.
- It never touches a plugin data folder implicitly. Data-folder migration is a separate, explicit
  transaction with its own snapshot and approval; this contract refuses any target inside a
  host-declared data-folder root.
- A successfully staged artifact is not an applied artifact. Success may be reported only after the
  host supplies an applied-state observation whose digest matches the staged digest.

## 2. Closed vocabulary

| Concept | Closed values |
|---|---|
| Hash algorithm | `sha256` only, represented as 64 lowercase hexadecimal characters |
| Strategy | `UPDATE_FOLDER`, `RESTART_TIME_SWAP`, `DIRECT_UNLOADED`, `REFUSE` |
| Target load state | `LOADED`, `UNLOADED`, `UNKNOWN` |
| Capability state | `AVAILABLE`, `UNAVAILABLE`, `UNKNOWN` |
| Platform | `PAPER`, `FOLIA`, `SPIGOT`, `CRAFTBUKKIT`, `BUNGEE`, `WATERFALL`, `VELOCITY`, `STANDALONE` |

`UNKNOWN` capabilities and an `UNKNOWN` load state MUST NOT enable a direct write. A host that
cannot answer authoritatively must fail closed.

## 3. Staging layout and bounds

The staging root is host-controlled and lies under the protected DeployMC data directory. Request
input may select a deployment id and artifact index, but may not choose the root, an absolute path,
a parent segment, or a file name containing a path separator.

| Item | Shape |
|---|---|
| Staging root | `.deploymc/staging` |
| Transaction directory | `deployments/{deploymentId}` |
| Artifact file | `artifacts/{artifactIndex}-{safeTargetName}` |
| Temporary file | same directory plus `.part` |
| Manifest | `manifest.json` at the transaction directory root |

- `deploymentId` matches `[A-Za-z0-9_-]{1,128}` and comes from the deployment record.
- `artifactIndex` is a non-negative decimal integer below `maxArtifacts`.
- `safeTargetName` is derived from the host-resolved target's terminal name, normalized to NFC,
  and matches `[A-Za-z0-9._-]{1,255}`. It must not be `.` or `..`. Any other name is rejected;
  the request's original text is never used as a file name.
- A staging path is created only after its parent has been resolved through the same resolver as
  the staging root. A path whose root identity differs from the staging root identity is rejected.
- Writes use a same-directory `.part` file, flush and force it, revalidate the destination, then
  commit with an atomic move and a best-effort parent directory flush. A failed commit leaves no
  partially written artifact visible under its final name.

Host configuration owns all bounds. A caller cannot raise them. The defaults are normative for v1:

| Bound | Default |
|---|---:|
| `maxArtifactBytes` | 268,435,456 (256 MiB) |
| `maxArtifacts` | 64 |
| `maxManifestBytes` | 1,048,576 |
| `maxRelativePathBytes` | 4,096 |
| `maxDeploymentIdBytes` | 128 |
| `maxTargetNameBytes` | 255 |

Exceeding a bound produces `deployments.staging-invalid`; no partial manifest is committed.

## 4. Manifest and hash chain

The staging manifest is strict canonical JSON with sorted object keys, no insignificant whitespace,
strict UTF-8, no BOM, and only integer numbers. Its top-level keys are `version`, `deploymentId`,
`createdAt`, and `artifacts`; each artifact has `index`, `target`, `declaredSha256`,
`stagedSha256`, and `byteCount`. `version` is `1` and `createdAt` is an ISO-8601 UTC instant with
zero offset.

The hash chain has three observations for every artifact:

1. **Upload observation.** The upload boundary computes the digest of the complete received bytes
   before staging and records it as `declaredSha256`.
2. **Staged observation.** After a staged artifact is committed, the staging boundary reads the
   committed bytes and computes `stagedSha256`. It MUST equal `declaredSha256`. The manifest is
   committed only after this check passes.
3. **Applied observation.** The host supplies the digest of the artifact at its target after the
   selected application mechanism has run. It MUST equal `stagedSha256`. A missing, stale, or
   different observation is `deployments.hash-mismatch` and never a success.

A digest is computed over the full byte stream, not a prefix, suffix, or metadata snapshot. An
operation that cannot observe applied bytes must report the check as not run. No UI, API, or log
may translate a staged hash into an applied-success claim.

## 5. Application decision table

The decision input is immutable and host-supplied: target load state, update-folder capability,
restart-time-swap capability, direct-replace capability, and the set of host-declared data-folder
roots. A target whose resolved path is inside or equal to a data-folder root is refused with
`deployments.data-folder-protected` before any strategy is selected.

The block between the markers is normative and machine-readable. The first matching decision wins;
the set of decisions must cover every combination of the four boolean-like inputs. A `true` or
`false` constraint must match exactly; `any` matches either value.

<!-- staging-data:begin -->
```yaml
version: 1
layout:
  root: ".deploymc/staging"
  transaction: "deployments/{deploymentId}"
  artifact: "artifacts/{artifactIndex}-{safeTargetName}"
  temporarySuffix: ".part"
  manifest: "manifest.json"
limits:
  maxArtifactBytes: 268435456
  maxArtifacts: 64
  maxManifestBytes: 1048576
  maxRelativePathBytes: 4096
  maxDeploymentIdBytes: 128
  maxTargetNameBytes: 255
strategies:
  - id: UPDATE_FOLDER
    direct-write: false
    requires-restart: true
    capability: update-folder
  - id: RESTART_TIME_SWAP
    direct-write: false
    requires-restart: true
    capability: restart-time-swap
  - id: DIRECT_UNLOADED
    direct-write: true
    requires-restart: false
    capability: direct-replace
  - id: REFUSE
    direct-write: false
    requires-restart: false
    capability: none
decisions:
  - id: update-folder-first
    when: {loaded: any, update-folder: true, restart-time-swap: any, direct-replace: any}
    strategy: UPDATE_FOLDER
  - id: restart-time-swap
    when: {loaded: any, update-folder: false, restart-time-swap: true, direct-replace: any}
    strategy: RESTART_TIME_SWAP
  - id: direct-unloaded-only
    when: {loaded: false, update-folder: false, restart-time-swap: false, direct-replace: true}
    strategy: DIRECT_UNLOADED
  - id: refuse-unloaded-without-safe-strategy
    when: {loaded: false, update-folder: false, restart-time-swap: false, direct-replace: false}
    strategy: REFUSE
  - id: refuse-loaded-without-safe-strategy
    when: {loaded: true, update-folder: false, restart-time-swap: false, direct-replace: any}
    strategy: REFUSE
platforms:
  - id: PAPER
    update-folder: SOURCE_DOCUMENTED
    direct-replace-loaded: FORBIDDEN
    runtime-evidence:
      status: PASS
      ci-run: "46593641442"
      merged-commit: "124e37273e1b4f18f8ba05c38abc648fed0f66c7"
      operating-systems:
        - ubuntu-latest
        - windows-latest
      server-build: "paper-26.3-256"
      observed-at: "2026-12-01T06:48:14Z"
  - id: FOLIA
    update-folder: UNVERIFIED
    direct-replace-loaded: FORBIDDEN
    runtime-evidence: NOT_RUN
  - id: SPIGOT
    update-folder: UNVERIFIED
    direct-replace-loaded: FORBIDDEN
    runtime-evidence: NOT_RUN
  - id: CRAFTBUKKIT
    update-folder: UNVERIFIED
    direct-replace-loaded: FORBIDDEN
    runtime-evidence: NOT_RUN
  - id: BUNGEE
    update-folder: UNVERIFIED
    direct-replace-loaded: FORBIDDEN
    runtime-evidence: NOT_RUN
  - id: WATERFALL
    update-folder: UNVERIFIED
    direct-replace-loaded: FORBIDDEN
    runtime-evidence: NOT_RUN
  - id: VELOCITY
    update-folder: UNVERIFIED
    direct-replace-loaded: FORBIDDEN
    runtime-evidence: NOT_RUN
  - id: STANDALONE
    update-folder: HOST_CONTROLLED
    direct-replace-loaded: FORBIDDEN
    runtime-evidence: NOT_RUN
```
<!-- staging-data:end -->

### 5.1 Strategy meaning

- `UPDATE_FOLDER`: staged bytes are copied to a host-resolved, platform-specific update location.
  The active JAR is not opened for replacement while the server is running. Restart is required
  before applied-state verification.
- `RESTART_TIME_SWAP`: staged bytes are retained and a later, host-controlled component installs
  them when the old JAR is no longer loaded. DeployMC does not claim to perform a restart it cannot
  observe.
- `DIRECT_UNLOADED`: staged bytes may replace a target only when the host has authoritatively
  observed that the target is unloaded. Even then the write is snapshot-first and atomic.
- `REFUSE`: no write is attempted. The response names the missing capability or the loaded target
  without exposing a host path. `deployments.application-unsupported` is returned.

`UPDATE_FOLDER` has priority over `RESTART_TIME_SWAP` when both capabilities are available because
the platform-managed location has a clearer replacement boundary. Availability is never inferred
from platform identity alone: it comes from a runtime capability or an explicit host declaration.

## 6. Data folders and migrations

- The host supplies the set of plugin data-folder roots from trusted local state. The staging
  boundary resolves every target and every data-folder root through the same resolver identity.
- A target equal to, inside, or above a declared data-folder root is refused. A symlink that
  resolves into a data folder is also refused; the path is rechecked after opening.
- No automatic copy, delete, rename, permission change, or schema migration is performed inside a
  data folder. A migration must be a separate explicitly approved manifest whose operations are
  snapshotted and verified independently; it is outside WP-5.3.
- Error details use sandbox-relative paths and never include absolute host paths.

## 7. Compatibility evidence requirements

The behavior matrix lives in
[`docs/compatibility/jar-replacement.md`](../../compatibility/jar-replacement.md). A row may move
from `NOT RUN` only after a recorded CI run on that operating system. For a real loaded JAR the
fixture must demonstrate:

1. the versioned JAR is loaded and identifiable from server output before staging;
2. the staged replacement digest matches the fixture digest;
3. the active JAR digest is unchanged while the server is running;
4. a direct replacement is refused rather than half-written when the loaded state is known;
5. shutdown is clean and no partial staging artifact remains under a final name; and
6. a harness-driven restart may observe the replacement, but it is not proof of a DeployMC restart
   mode or a support tier.

Absence of a check is recorded as `NOT RUN`, never as a pass. The support matrix remains empty
unless its separate tier rules are satisfied.

## 8. Stable codes

The following codes are produced by the server-free `core.staging` implementation. Their HTTP
mapping is normative for future REST adapters, but no REST route or running server is claimed:

| Code | HTTP | Retryable | Meaning |
|---|---:|---|---|
| `deployments.staging-invalid` | 422 | no | Staging request, layout, bound, or manifest is invalid |
| `deployments.hash-mismatch` | 409 | no | Upload, staged, or applied digest differs |
| `deployments.application-unsupported` | 409 | no | No safe application strategy is available for the observed target |
| `deployments.data-folder-protected` | 409 | no | Target is in a host-declared plugin data folder or migration was implicit |

Localized messages for these codes are required in both English and Japanese before an
implementation may return them.
