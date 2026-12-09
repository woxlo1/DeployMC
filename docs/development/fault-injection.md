# Fault injection and chaos testing (WP-5.9)

This page records the WP-5.9 fault-injection framework for the deployment
state machine. All evidence is server-free: no running server, browser,
WebSocket peer, or production Paper installation was used.

## Production guard

The injection seams are package-private types in `core.deploy`:

- `DeploymentRecordStore.CommitHook` with `CommitStage` (`VALIDATE`, `TEMP_CREATE`, `WRITE`,
  `FORCE`, `MOVE`, `AFTER_MOVE`).
- `IdempotencyStore.EntryHook` with `EntryStage` (`TEMP_CREATE`, `WRITE`, `FORCE`, `MOVE`,
  `AFTER_MOVE`, `DELETE`).
- `DeploymentCoordinator.openForTest(...)`, which is package-private and accepts both hooks.

Production always uses the `NOOP` hooks. There is no system property, configuration key, REST
route, command, or public API that installs a hook, and `faultHooksAreNotPartOfThePublicApi`
asserts that no public `DeploymentCoordinator` method accepts either hook type. The fault script
(`FaultInjection`) lives only in test sources, so release builds do not contain it.

## Injection matrix

| Scenario | Injection point | Expected outcome |
|---|---|---|
| Every transition (29) x every record stage (6) | `CommitHook` throws `IOException` | Fail-closed `deployments.recovery-blocked`; persisted record is the source or target state; reopen and retry succeed |
| Every transition (29) x simulated kill | `Error` at `WRITE` and at `AFTER_MOVE` | No success is returned; record is source or target state; retry or recovery plan after reopen |
| Idempotency reservation (5 stages) x `IOException` and kill | `EntryHook` | No record and no reservation before `MOVE`; after `MOVE` the reservation is durable and the same key fails closed until the orphan entry is released |
| Idempotency release | `EntryHook` at `DELETE` | Entry stays readable; retry deletes it |
| Disk-full and access-denied | `CommitHook` at `TEMP_CREATE`, `WRITE`, `FORCE`, `MOVE`, `AFTER_MOVE` | Fail-closed; record readable; retry succeeds |
| Windows read-only record | Real DOS read-only attribute | Fail-closed; attribute cleared; retry succeeds |
| Windows file lock | Real exclusive `FileLock` held between read and atomic replace | Fail-closed; lock released; retry succeeds |
| POSIX read-only transactions directory | Real `r-xr-xr-x` permissions | Fail-closed; permissions restored; retry succeeds |

Every injected case asserts that the persisted record still parses, that its state is exactly the
pre-transition or post-transition state (never a third value), that `RecoveryPlanner.plan` returns a
plan after reopening, and that the transition can be retried when the record was not committed.

## What is real and what is simulated

- Real: Windows file locking and the DOS read-only attribute; POSIX directory permissions (runs on
  Ubuntu CI, skipped on Windows); atomic record replacement on the local file system.
- Simulated: disk-full (`FileSystemException` with `No space left on device`) and generic
  access-denied at the commit stages. Filling a real disk is destructive and is not done in tests.
- A "kill" is a thrown `Error` followed by closing the coordinator, which releases the process
  lock as process death would. It is not an OS-level kill of the JVM.

## Known limitation

If a process dies after the idempotency reservation is committed but before the deployment record
is created, the reservation is durable and the same key fails closed with
`deployments.record-corrupt`. Recovery is manual: release the orphan entry, then begin again. The
chaos test performs that recovery. Automatic reconciliation of orphan reservations is not
implemented.

## Running the suites

```powershell
cd Q:\
.\gradlew.bat :core:test --tests "*DeploymentChaosTest" --tests "*DeploymentEnvironmentFailureTest" --console=plain --no-configuration-cache
```

`DeploymentChaosTest` covers the state-machine matrix; `DeploymentEnvironmentFailureTest` covers
the environment failures. The POSIX permission case is skipped on Windows hosts.

## Merge evidence

WP-5.9 merged in PR #301 at `59a0a93` (rebase merge). All required PR checks passed, including both
Java jobs; the first Ubuntu run exposed the POSIX case failing at coordinator open, and the fix
pre-created the lock and idempotency state so the denial hits the record commit. Post-merge CI
`48244158567`, CodeQL `48244158052`, and Scorecard `48244158059` succeeded. Java reports 842 tests
with 0 failures, 0 errors, and 2 skipped; Web reports 39 files and 221 tests. No running server,
browser, WebSocket peer, or production Paper was used.
