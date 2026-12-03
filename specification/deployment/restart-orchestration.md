# Restart orchestration contract

> **Status: WP-5.5 normative contract and core implementation (2026-12-03).** Contract PR #286 and
> implementation PR #287 are merged. Java 8 `core.restart` provides closed modes, bounded real-time
> countdown, localized notifications, restart events, confirmed `save-all` with timeout, pre-restart
> checks, `RestartController`/`ServerController`, persisted `RESTART_PENDING` transitions, and
> `RESTARTING -> VERIFYING` startup recovery. Bukkit provides platform-scheduled confirmed save-all
> and localized legacy-compatible notifications. Web provides `/readyz` reconnect backoff/progress
> with no bearer in URL. No restart command, REST restart route, real supervisor or Spigot restart
> execution, real WebSocket wiring, running server, WP-5.6 verification execution, WP-5.7 rollback,
> or release is claimed. The deployment state machine remains [`state-machine.md`](state-machine.md).

## 1. Restart modes

Closed `restart.mode` values: `shutdown-only`, `spigot-restart-script`, `none`.
- `shutdown-only`: shut down; an external supervisor (systemd/Docker/Pterodactyl/service wrapper)
  must restart. Never claim a restart will happen.
- `spigot-restart-script`: shut down and invoke the host-configured Spigot restart script boundary.
- `none`: do not restart. A restart request is refused with a clear message and alternatives; the
  record must not transition `RESTART_PENDING -> RESTARTING`.
Restart viability is feature-detected, not inferred from platform name.

## 2. Countdown and notifications

- `restart.countdownSeconds`, default `30`, configurable, bounded `0..3600`.
- Notifications are user-facing and go through i18n catalogs; legacy-compatible chat strings are
  provided; no hard-coded prose.
- Notifications emit deployment events/WebSocket; no notification claims success before shutdown
  or verified restart.

## 3. save-all

- `restart.saveAll.timeoutSeconds`, bounded `1..600`. `save-all` must complete successfully before
  shutdown. On timeout/failure, do not shut down; transition failure path (`restart-rejected`) and
  report. `save-all` must run on the platform-correct thread/scheduler.
- `mode=none` refuses before `save-all`.

## 4. Pre-restart checks

Optional `restart.preChecks`. Closed checks: `no-critical-tasks`, `minimum-interval`. No unknown
checks. `minimum-interval`, default `300` seconds between restarts. A failed pre-check refuses
restart before `save-all`. Critical-task detection uses host-supplied state, not guessed internals.

## 5. Post-restart reconnection

Web UI after `RESTARTING` polls `/readyz`/health with bounded exponential backoff and maximum
elapsed time; shows progress; does not require bearer in URL. Reconnect is separate from WP-5.6
health-check execution and WP-5.7 rollback/safe-state. No success claim until persisted transaction
is `VERIFYING`/`SUCCEEDED`.

## 6. Boundary

No hot reload, no NMS, no unsafe default restart, no pretending a supervisor exists. `DeployMC`
stays reachable in safe state on restart failure; automatic restart is refused until WP-5.7
human acknowledgment.
