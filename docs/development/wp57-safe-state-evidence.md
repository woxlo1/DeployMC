# WP-5.7 automatic rollback and safe-state evidence

Issue #78. Contract PR #292 `17492ed`; implementation PR #293 `592ff9c` `Refs #78`; this final evidence PR `Closes #78`.

## Implemented and verified

- Java 8 `core.rollback`: `RollbackPolicy`, `RollbackPlan`, `RollbackOperation`, `RollbackProgress`, `RollbackService`, `AutomaticRollback`, `RollbackRestart`, `RollbackRestartResult`, `RollbackResult`, `RollbackStatus`, `RollbackRequest`, `RollbackMessages`.
- `FAILED` no-target no rollback; target-written `FAILED -> ROLLING_BACK target-modified` persisted before restore; `ROLLING_BACK`; reverse order; no partial; exact pre-deployment + failed-state snapshots; known current revision; sandbox; atomic restore; `SnapshotStore.verify`; restored state; `RollbackRestart`; original `RestartMode`; original `VerificationCheck`s + timeout; all `PASSED`; `ROLLED_BACK restore-verified`; `ROLLBACK_FAILED`; `ROLLBACK_FAILED -> SAFE_STATE safe-state-entered`.
- `BootLoopGuard`, `BootLoopState`, `BootLoopStatus`, `BootLoopException`; atomic independent persistence; bounded non-overflow `0..Long.MAX_VALUE`; `0..10`/`1..100`; `UNKNOWN`/corrupt `SAFE_STATE`; no auto reset `SERVER_READY`, `readyz`, `VERIFYING`, `UNKNOWN`, `NOT_RUN`; `markStable` full verification.
- `SAFE_STATE`; terminal; target writes unknown; no auto restart/rollback/resume/clear/ack; no outgoing; `SafeStateService.acknowledge`; verified human `deployments.rollback`; RBAC; audit; non-system/non-requester; known record; atomic `SafeStateAcknowledgment`; no restore/transition/restart/`ROLLED_BACK`.
- `docs/guides/recovery.md`, `tools/recovery/recover.sh`, `recover.ps1`; safe stop; preserve `.deploymc`; backup; atomic replace; SHA-256; `UNKNOWN`; no DeployMC/Java/plugin/network/secrets/eval; no auto restart/ack; `SnapshotKind`; `DELETED`; `DIRECTORY`; `SnapshotStore` layout; no full multi-file claim.
- `RollbackMessages` EN/JA; no hardcoded user-facing strings; no new unauthenticated endpoint; no RBAC permission; no NMS; no WP-5.4/WP-5.6 modifications; state machine 19/29 unchanged.
- status `docs/development/implementation-status.md`, `project-status.md`, `HANDOFF.md`.

## Exact commands run

```text
git fetch origin main
git rebase origin/main
npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD
node tools/build/verify-all.cjs                                  # 8/8 PASS
.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache
.\gradlew.bat :core:test --tests io.github.woxlo1.deploymc.core.rollback.* --console=plain --no-configuration-cache
node tools/i18n/check
npm --prefix tools/spec run lint
git diff --check
gh pr checks 293 --watch
gh run watch 47454903731 --exit-status
gh run watch 47454903778 --exit-status
gh run watch 47454903769 --exit-status
```

PR #293 PR checks PASS; post-merge CI `47454903731` success; CodeQL `47454903778` success; Scorecard `47454903769` success. Japanese pre-merge verification added before merge. Japanese post-merge evidence is added after this final evidence PR checks.

## Evidence limits

Server-free/local/jsdom-not-used evidence only. `NOT RUN`: real restart, external supervisor, `shutdown-only` supervisor, `spigot-restart-script`, `RESTARTING`, real Spigot/Paper server, actual target rollback, real snapshot/full multi-file restoration, full integration, browser, WebSocket, in-game command, real Cloudflare, offline script execution against real Minecraft, release. No `Closes #78` on intermediate PR; no release/support tier; D-001/D-002 unchanged; `listfiles.txt` untouched; unrelated untracked `data/minecraft/...` untouched; no secrets. `UNKNOWN`, `NOT_RUN`, `NOT_IMPLEMENTED`, `UNKNOWN_*`, missing evidence, `TIMEOUT`, `FAILED`, `ROLLBACK_FAILED`, `RESTARTING`, `RESTART_PENDING`, `RESTORED`, `VERIFYING`, `SAFE_STATE`, `STABLE` no rollback/safe-state success.
