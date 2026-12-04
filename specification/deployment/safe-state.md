# WP-5.7 automatic rollback, boot-loop protection, and safe-state contract

> **Status: WP-5.7 normative contract (2026-12-04).** Design contract only. No WP-5.7 implementation,
> platform wiring, real restart execution, real server verification, safe-state API, recovery script,
> or support tier is claimed by this commit. [`state-machine.md`](state-machine.md) remains normative;
> its 19 states/29 transitions are unchanged. WP-5.6 `VerificationService` behavior is unchanged.

## 1. Scope and invariants

`core.rollback` coordinates rollback after a `FAILED` deployment. It does not weaken WP-5.2 snapshot,
WP-5.3 staging, WP-5.4 bundle, WP-5.5 restart, WP-5.6 verification, sandbox, auth/RBAC, audit, or
safe-state guarantees. `UNKNOWN`, `NOT_RUN`, `NOT_IMPLEMENTED`, `TIMEOUT`, `UNKNOWN_SNAPSHOT`,
`UNKNOWN_CAPABILITY`, `UNKNOWN_RESTART`, `UNKNOWN_VERIFICATION`, `UNKNOWN_LOCK`, and missing evidence
never become `ROLLED_BACK`, `PASSED`, `RESTARTING`, `VERIFYING`, `SUCCEEDED`, or `STABLE`.
No target file is written unless state `ROLLING_BACK`, all required snapshots are committed, all
writes go through `SandboxResolver` and `SnapshotStore`, and a snapshot of failed current bytes is
committed first. `SAFE_STATE` never resumes automatically and no automatic restart is attempted.
`DeployMC` must remain reachable in `SAFE_STATE`; it refuses automatic restarts/rollbacks until an
authorized human acknowledges, without making target-file correctness a prerequisite for reachability.

## 2. Closed rollback model

- `RollbackPolicy`: `maxRollbackAttempts` `0..10`, default `2` from `deploy.rollback.max-attempts`;
  `maxRestartAttempts` `0..10`, default `2`, bounded independently; `restartWhenOriginalRestarted`
  `true`, no restart otherwise; `verificationTimeoutSeconds` `1..1800`, same checks/timeout;
  `snapshotFailureIsSafeState` `true`. Unknown fields/values are rejected. No `automatic=false` may
  bypass mandatory restoration. `maxRollbackAttempts=0` disables additional attempts, not restoration.
- `RollbackPlan`: immutable `deploymentId`, original `DeploymentState`, original `RestartMode`,
  `restartRequired`, ordered `RollbackOperation`, exact `preDeploymentSnapshotIds`, exact
  `failedStateSnapshotIds`, `verification` (`VerificationCheck` list), `maxRollbackAttempts`,
  `maxRestartAttempts`, `attempt`, `restartAttempt`, `progress`. No raw host paths, request-supplied
  commands, unknown snapshot ids, unknown restart modes, secrets, or extra fields.
- `RollbackOperation`: `targetPath`, `operationIndex`, `preDeploymentSnapshotId`, `kind`, `order`.
  Targets are canonical sandbox-relative paths resolved through `SandboxResolver`, never raw request
  strings. Reverse-order is `operationIndex` descending; no partial rollback; duplicate targets and
  protected/data-folder targets are rejected; `CREATE_FILE`, `REPLACE_FILE`, `UPDATE_FOLDER_PLUGIN`,
  `DELETE_FILE`, renames, and deletions restore exact prior state, including `deleted`.
- `RollbackResult` closed `RESTORING`, `RESTORED`, `RESTARTING`, `RESTART_PENDING`, `VERIFYING`,
  `ROLLED_BACK`, `ROLLBACK_FAILED`, `SAFE_STATE`, `UNKNOWN`. Only `ROLLED_BACK` is rollback success.
  `ROLLBACK_FAILED`, `SAFE_STATE`, `UNKNOWN`, `NOT_RUN`, `NOT_IMPLEMENTED`, `TIMEOUT` cannot succeed.

## 3. Rollback procedure

On `VERIFYING -> FAILED check-failed`, `APPLYING -> FAILED operation-error`, restart rejection,
or a WP-5.6 verification failure, `AutomaticRollback` reads `DeploymentRecord.targetWritesOccurred`.
No target write: no rollback. Target write occurred: `FAILED -> ROLLING_BACK target-modified`, actor
`system`, `attempts=0` initially. `ROLLING_BACK` is persisted before any restoration. `FAILED` before
restore means no success; target writes are allowed only in `ROLLING_BACK`; no target write occurs in
`ROLLBACK_FAILED` or `SAFE_STATE`.

1. Validate record/state/`ROLLBACK` + `SNAPSHOT` + `VERIFY` capabilities and exact schema. Invalid
   record, corrupt snapshot, missing blob, hash mismatch, protected target, unknown capability, or
   unknown current revision fails closed. No guessing or non-atomic fallback.
2. Re-read and verify every pre-deployment snapshot and every target. Snapshot currently failed
   on-disk bytes (`kind` `file`/`jar`/`deleted`/`directory`, `reason` `restore`, same `deploymentId`)
   for every path before restoring that path; this `failedStateSnapshot` enables reversibility.
3. Restore in reverse operation order with `SnapshotStore.restoreForDeployment` or equivalent
   `RollbackStore`, using expected current revision from immediately before restoration, atomic move,
   and `SnapshotStore.verify`. Restore exact bytes/hash, deleted marker, `mode`, path case, renames;
   no extra new target. Each operation commits `RollbackProgress` before next; crash/process restart
   resumes recorded progress and never starts over or replays completed restores.
4. Verify full restored state: no extra target, every target `SnapshotStore.verify`, exact restored
   hash set equals pre-deployment, `SHA-256`, size, deleted state, protected paths, and snapshot ids.
   No `RESTORED` or `ROLLED_BACK` before this.
5. If original deployment restarted, restart with same `RestartMode` (`shutdown-only`,
   `spigot-restart-script`, `none`) through `RollbackRestart`/`RestartController`, never `none` as a
   fake restart. `shutdown-only` requires external supervisor; `spigot-restart-script` requires
   host-configured boundary; `mode=none` means no restart. `RESTARTING`/`RESTART_PENDING` not success.
   Unknown restart, unknown platform capability, no supervisor, failed save-all, timeout, or no new
   process observation is `ROLLBACK_FAILED`. Persist rollback state before side effects.
6. `ROLLING_BACK` persisted before restart; on new process recovery `RestartRecovery`/`RecoveryPlanner`
   `ROLLING_BACK` resumes recorded progress. `RESTARTING` handling from WP-5.5 is not changed. No
   claim `VERIFYING` or `SUCCEEDED` for rollback restart. Restart attempts bounded `maxRestartAttempts`;
   no unbounded restart.
7. Run WP-5.6 `VerificationEngine` with original `VerificationCheck`s and same `timeoutSeconds`, after
   restoration and after rollback restart when required. `RESTARTING -> VERIFYING` remains forward
   WP-5.5; rollback verification does not reuse forward `VERIFYING` or `VerificationService` transition.
   Every required check must be `PASSED`; `FAILED`, `TIMEOUT`, `NOT_RUN`, `NOT_IMPLEMENTED`, `UNKNOWN`,
   missing `SERVER_READY`, unknown attribution, incomplete logs, missing `COMMAND_OUTPUT`, unsafe HTTP,
   or timeout is `ROLLBACK_FAILED`. No `ROLLED_BACK` on verification failure.
8. Persist rollback `attempts`, `restartAttempts`, `snapshotIds`, `failedStateSnapshotIds`, `progress`,
   `result`, `messageKey`, `code`, `verification` with `DeploymentCoordinator.withRollback` and atomic
   record commits. `ROLLING_BACK -> ROLLED_BACK restore-verified`, guard `previous-state-restored-and-verified`.
   `ROLLED_BACK` is terminal and does not claim original deployment `SUCCEEDED`. On restore/verify/
   restart failure persist `ROLLBACK_FAILED`. On attempt limit, invalid record, no safe recovery,
   `ROLLBACK_FAILED`, or corrupt snapshot enter `SAFE_STATE` via `ROLLBACK_FAILED -> SAFE_STATE
   safe-state-entered`, actor `system`, `attempts`; `ROLLBACK_FAILED` reaches only `SAFE_STATE`.
   No automatic rollback retry after `ROLLBACK_FAILED`, `ROLLED_BACK`, or `SAFE_STATE`.

## 4. Boot-loop protection and safe state

`BootLoopGuard` stores `BootLoopState` atomically in host-controlled data root, independently of a
possibly unreadable `DeploymentRecord`. Closed `BootLoopStatus`: `STABLE`, `RESTARTING`, `FAILED`,
`SAFE_STATE`, `UNKNOWN`. Fields bounded `deploymentId`, `restartGeneration`, `consecutiveFailures`,
`attempts`, `maxRestartAttempts`, `windowStartedAt`, `lastRestartAt`, `lastStableAt`, `lastFailureAt`,
`lastFailureCode`, `acknowledgedAt`, `acknowledgedBy`, `updatedAt`, `state`. Counters are non-negative
`signed-int64` bounded `0..Long.MAX_VALUE`, never reset by untrusted restart/log content. No overflow;
on overflow or unknown/corrupt state enter `SAFE_STATE`. Counter persists across restarts/process
re-execution. `BootLoopGuard.recordRestart` atomically increments before restart, `recordFailure`
atomically increments consecutive failures, `markStable` requires persisted full verification and
only then resets consecutive failure count; `markSafeState` stops automatic restarts. `restart` is
never called if `attempts >= maxRestartAttempts`, `consecutiveFailures >= maxConsecutiveFailures`,
`state=SAFE_STATE`, `UNKNOWN`, or persistence fails. `maxRestartAttempts` `0..10`; `maxConsecutiveFailures`
`1..100`. `maxRestartAttempts=0` means no automatic restart; rollback restoration still mandatory.
No reset on `SERVER_READY`, `VERIFYING`, `readyz`, restart notification, `UNKNOWN`, or `NOT_RUN`.
Unknown `DeploymentRecord`, `RestartMode`, `SnapshotStore`, lock, log capture, plugin state, or
boot-loop record enters `SAFE_STATE`, not restart.

`SAFE_STATE` is `DeploymentState.SAFE_STATE`, terminal, `target-writes=unknown`, no outgoing transition.
It does not mean target files are safe; it means automatic stabilization stopped. DeployMC transport
remains available if possible; `/healthz`, `/readyz`, and already-authenticated API remain reachable
without requiring successful target-plugin load. No unauthenticated endpoint is added. `SAFE_STATE`
reports exact `messageKey`, `code`, `safeStateReason`, `attempt`, `restartAttempt`, `snapshotIds`,
`failedStateSnapshotIds`, `hashes`, `UNKNOWN`, `NOT_RUN`, `NOT_IMPLEMENTED`, no secrets. No automatic
restart, rollback, resume, clear, or acknowledgment. Automatic rollback/restart after `SAFE_STATE` is
forbidden. `SafeStateService.acknowledge` requires authorized human `deployments.rollback` + RBAC +
audit, actor not `system`, not requester, no `UNKNOWN`, no invalid record; it appends `SafeStateAcknowledgment`
(`actor`, `at`, `reason`, `scope`, `acknowledgmentId`, `auditRecordId`, `evidenceDigest`) atomically
without changing `SAFE_STATE`, without undoing it, without claiming target restoration or `ROLLED_BACK`,
and without restarting. A new deployment afterward is a separate authorized transaction with fresh
snapshots and explicit user action, never automatic restart. No `SAFE_STATE ->` transition exists.

## 5. DeployMC itself failed to load

If DeployMC cannot load/start or `SAFE_STATE` reachability fails, automatic restart is refused.
Persisted `SAFE_STATE`/`ROLLBACK_FAILED`/`ROLLING_BACK`/corrupt records remain on disk; no cleanup or
auto restore. Operator must stop automatic supervisor restarts, remove no snapshot/data, inspect logs,
preserve `.deploymc`, verify no lock owner, restore manually or use out-of-band recovery, restart only
after explicit acknowledgment. `docs/guides/recovery.md` is administrator manual recovery. `D-001`
real restart evidence and external supervisor behavior remain separate and `NOT RUN` where unverified.

Minimal out-of-band recovery script `tools/recovery/recover.sh` and `recover.ps1`, documented in
`docs/guides/recovery.md`, does not load DeployMC/Java/plugin, no network, no automatic restart, no
unauthenticated action. It requires stopped server, explicit source snapshot/target, backup current
target, atomic replace where supported, verify SHA-256, and exact source bytes; no secrets in args;
no raw request input; `UNKNOWN`/missing source/hash mismatch refuses. Source `SnapshotStore` layout and
`deleted` semantics are documented; no claim full multi-file recovery without product evidence. No
shell/PowerShell injection; no `eval`. `SafeStateService` and script are separate; script cannot mark
acknowledged. Manual restart separately.

## 6. Localization, compatibility, security, evidence

User-facing strings go EN/JA catalogs; no hardcoded prose. Stable `safe-state.*`, `rollback.*`,
`boot-loop.*`, `recovery.*`, `verification.*`, `restart.*` keys; no secrets, raw exception, raw output,
raw logs, credentials, host paths beyond sandbox-relative safe reporting. Java 8 `core.rollback`, no
NMS, no new unauthenticated endpoint, no new RBAC permission, no `Closes #78` except final evidence
PR. `implementation-status.md`/`project-status.md`/`HANDOFF.md` remain intermediate PR unedited.
`listfiles.txt` untouched. No target writes in `SAFE_STATE`, no partial rollback, no auto ack, no
release/support tier. `ROLLBACK_FAILED` + `SAFE_STATE` fail closed. WP-5.7 is not WP-5.4 automatic
flag override. `deploy.verification` + `deploy.rollback.automatic` existing config names remain; no
claim currently consumed. Final evidence must run commitlint, `node tools/build/verify-all.cjs`, Spotless,
`git diff --check`, spec checks, i18n, compatibility/security impact, exact results, Japanese PR comments,
CI/CodeQL/Scorecard, real runtime tests or `NOT RUN`.
