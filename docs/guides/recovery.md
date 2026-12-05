# Manual and out-of-band recovery

Use this guide when DeployMC cannot load, `SAFE_STATE`, `ROLLBACK_FAILED`, `ROLLING_BACK`, corrupt
`DeploymentRecord`, corrupt `BootLoopGuard`, `UNKNOWN`, `NOT_RUN`, `NOT_IMPLEMENTED`, `TIMEOUT`,
`FAILED`, or safe-state reachability is reported. `SAFE_STATE` is not target-file safety; automatic
stabilization has stopped. `ROLLBACK_FAILED` has no automatic retry. Human `deployments.rollback`
RBAC + audit acknowledgment through `SafeStateService.acknowledge` does not restore bytes, clear
`SAFE_STATE`, transition state, restart, or claim `ROLLED_BACK`; a new deployment is separate explicit
authorized action with fresh snapshots. Do not rely on `/readyz`, `SERVER_READY`, `VERIFYING`, or
`UNKNOWN` as stable evidence.

## Safe stop and preservation

1. Stop the server/Minecraft process and every external supervisor that can restart it. Disable
   automatic restarts. Keep DeployMC reachable only if safe; no automatic restart is attempted in
   `SAFE_STATE`.
2. Stop all file-operation/deployment consumers. Preserve `.deploymc`, snapshots, `data.lock`, audit,
   boot-loop, `SAFE_STATE`/`ROLLING_BACK`/`ROLLBACK_FAILED`/corrupt records, and logs. Do not delete
   `.deploymc`, clear locks, rotate away evidence, or cleanup restored targets. Verify no active lock
   owner; `UNKNOWN_LOCK` refuses.
3. Copy `.deploymc` and affected targets to a backup before any out-of-band replacement. Do not use
   secrets in arguments. Do not load DeployMC, Java, or the target plugin for `tools/recovery`.

## SnapshotStore layout

Snapshots live under host-controlled `dataRoot/.deploymc/history/`; `.deploymc` is protected. Content
snapshots are immutable SHA-256 blobs. `SnapshotKind` is `FILE`, `JAR`, `DELETED`, or `DIRECTORY`.
`SnapshotReason.restore` marks pre-restore/failed-state snapshots. `deploymentId`, `capture`, `path`,
`kind`, `hash`, `size`, `mode`, `actor`, `reason`, `parent`, and metadata are recorded; content hash is
`sha256:<lowercase-64-hex>`. `DELETED` means restore removes target; `DIRECTORY` means restore exact
directory; `FILE`/`JAR` restore exact bytes. `RestoreResult.preRestoreSnapshotId` is retained. Unknown
snapshot, missing blob, hash mismatch, protected target, unknown current revision, or `UNKNOWN` refuses.
Reverse-order rollback needs exact multi-file manual inspection; the scripts recover one explicit file
only and do not claim full multi-file recovery.

## Minimal offline recovery scripts

`tools/recovery/recover.sh` and `tools/recovery/recover.ps1` require server stopped, explicit source
file, explicit target, expected SHA-256, backup destination. They need no DeployMC, Java, plugin,
network, secrets, `eval`, or request input. They backup current target, atomic replace where supported,
verify source/target SHA-256, and refuse `UNKNOWN`, missing source, missing target, bad backup, or hash
mismatch. `deleted` restoration is manual: move target to backup only after verification and do not
restore content; verify no target remains. Directory restoration is manual. They never mark safe-state
acknowledged, never restart, and never claim `ROLLED_BACK` or `PASSED`.

Shell example uses placeholders, not secrets:

```sh
sh tools/recovery/recover.sh \
  /backup/snapshot.raw \
  /server/plugins/example.jar \
  0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef \
  /backup/pre-recovery
```

PowerShell example uses `-LiteralPath`, no `Invoke-Expression`, no network:

```powershell
.\tools\recovery\recover.ps1 `
  -SourceFile C:\backup\snapshot.raw `
  -Target C:\server\plugins\example.jar `
  -ExpectedSha256 0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef `
  -BackupDir C:\backup\pre-recovery
```

## Manual recovery procedure

- Inspect sandbox-relative paths only; no raw request target, absolute sandbox escape, symlink, protected
  `.deploymc`, data-folder target, NMS/server internals, or request-supplied command.
- Restore exact pre-deployment bytes, mode, case, rename/deletion/directory state in reverse order;
  preserve failed-state snapshots. No partial rollback. If unknown, stop and report `UNKNOWN`.
- Verify full restored state: SHA-256, size, deleted state, no extra target, `SnapshotStore.verify`,
  protected paths, snapshot ids, exact hash set equals pre-deployment. `RestoreResult` requires atomic
  restore; no non-atomic fallback.
- Original restarted deployment restarts once per bounded attempt with original `RestartMode`;
  `none` no restart; `shutdown-only` external supervisor; `spigot-restart-script` host boundary;
  `maxRestartAttempts=0` disables restart, not mandatory restoration. `RESTARTING`/`RESTART_PENDING`
  not success. Unknown restart/capability/supervisor/readiness `ROLLBACK_FAILED`.
- Run original `VerificationCheck`s with same `timeoutSeconds` using WP-5.6 `VerificationEngine`;
  every required check `PASSED`. `FAILED`, `TIMEOUT`, `NOT_RUN`, `NOT_IMPLEMENTED`, `UNKNOWN`, missing
  `SERVER_READY`, unknown attribution/log/`COMMAND_OUTPUT`, unsafe HTTP, timeout `ROLLBACK_FAILED`.
  No `ROLLBACK_FAILED -> ROLLED_BACK`; `ROLLBACK_FAILED -> SAFE_STATE safe-state-entered`.
- `BootLoopGuard` atomic persisted `STABLE`, `RESTARTING`, `FAILED`, `SAFE_STATE`, `UNKNOWN`; bounded
  non-overflow `0..Long.MAX_VALUE` counters; `maxRestartAttempts=0..10`, `maxConsecutiveFailures=1..100`;
  no auto reset `SERVER_READY`, `readyz`, `VERIFYING`, `UNKNOWN`, `NOT_RUN`; `markStable` needs full
  verification. Corrupt/unknown boot-loop state `SAFE_STATE`. Unknown `DeploymentRecord`, `RestartMode`,
  snapshot, lock, log capture, plugin state `SAFE_STATE`, not restart.
- If DeployMC itself cannot load/start, automatic restart refused; `SAFE_STATE`, `ROLLBACK_FAILED`,
  `ROLLING_BACK`, corrupt records remain. Stop supervisor, preserve `.deploymc`, inspect logs, verify no
  lock owner, manual/out-of-band restore. Restart only after explicit human acknowledgment. D-001 real
  restart evidence/external supervisor remains `NOT RUN`.
