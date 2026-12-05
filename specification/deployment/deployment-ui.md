# WP-5.8 Deployment UI contract

> **Status: WP-5.8 normative contract (2026-12-05).** Design contract only; no WP-5.8 UI implementation,
> deployment REST/WebSocket product wiring, real server, browser, E2E, in-game, or support-tier claim.
> [`state-machine.md`](state-machine.md) remains normative; 19 states/29 transitions unchanged. WP-5.1..WP-5.7 unchanged.

## Scope and invariants

Deployment UI is Web/React adapter over existing `core.deploy`, `core.bundle`, `core.staging`, `core.snapshot`,
`core.diff`, `core.validation`, `core.verification`, `core.rollback`, `core.restart`, `core.console`, `core.audit`, `core.rbac`.
No raw request path, unauthenticated endpoint, no NMS/server internals, no target write in browser, no secrets/raw exception,
no `Closes #79` before final evidence. All UI strings EN/JA. Unknown/backend unavailable => `UNKNOWN`, `NOT_IMPLEMENTED`,
`NOT_RUN`, or `SAFE_STATE`, never success. `UNKNOWN`, `NOT_RUN`, `NOT_IMPLEMENTED`, `TIMEOUT`, `FAILED`,
`ROLLBACK_FAILED`, `RESTARTING`, `RESTART_PENDING`, `RESTORED`, `VERIFYING`, `STABLE`, `ROLLED_BACK`, `SUCCEEDED`
are not interchangeable. Only existing semantics make `SUCCEEDED`/`ROLLED_BACK`/`PASSED`/`STABLE`.
`SAFE_STATE` no auto action. `ROLLBACK_FAILED` no auto retry. No automatic rollback on WP-5.6 `FAILED` inside WP-5.6;
WP-5.7 controls automatic rollback.

## Required UI units

1. **Drag-and-drop JAR/bundle area.** Bounded local file read + progress/cancel; sandbox-safe upload; `.jar`, `.zip`,
   `deploymc-bundle.json`, explicit artifact choice; no raw host paths; `deployments.create`, `deployments.create.jar`,
   `files.upload`, `files.write` server authorization. `core.jar` validation report `PASS`/`FAIL`/`WARN`/`NOT_RUN`/
   `NOT_IMPLEMENTED`/`UNKNOWN`; no upload-only trust.
2. **Validation report display.** stable localized `jar.*`, `validation.*`, `verification.*`, `safe-state.*`,
   `rollback.*`, `restart.*`, `recovery.*`, `UNKNOWN`/`NOT_RUN`/`NOT_IMPLEMENTED`; no raw output; no secrets;
   no `PASSED` without complete evidence; no hidden `NOT_IMPLEMENTED`.
3. **Plan preview.** “these files will change”; canonical sandbox-relative paths; operation kind; create/replace/delete/
   rename/directory; artifact digest; per-operation snapshot; restart requirement; protected/data-folder denied;
   `RollbackPlan` preview; original `VerificationCheck`s; `maxRollbackAttempts=0..10`, `maxRestartAttempts=0..10`;
   no partial-apply promise unless backend proves atomic; `NOT_IMPLEMENTED` explicit.
4. **Confirm dialog.** separate explicit user confirmation; restart options `RestartMode=none|shutdown-only|
   `spigot-restart-script`; `mode=none` no restart; `shutdown-only` external supervisor; `spigot-restart-script`
   host boundary; countdown/save-all/prechecks where backend supports; `server.restart` + `deployments.*` RBAC;
   no `maxRestartAttempts=0` fake restart; no restart in `SAFE_STATE`.
5. **Live progress timeline.** closed `DeploymentState` 19 + `RollbackStatus`; ordered events; `deployment.state`
   AsyncAPI `from`,`to`,`reasonCode`,`deploymentId`; reconnect/backoff; bounded buffer; replay gap => `UNKNOWN`;
   no event-only `PASSED`; `RESTARTING`/`RESTART_PENDING`/`RESTORED`/`VERIFYING` not success; `NOT_RUN` no success;
   no automatic retry; server remains authoritative; WebSocket no token in URL/subprotocol.
6. **Deployment history.** `deployments.read`, `snapshots.read`, `audit.read`; bounded pagination/cursor; filter/search;
   `UNKNOWN` record no safe rendering; no secrets; no local-only fake data as real; `listfiles` irrelevant.
7. **Detail view.** state/reason/snapshots/progress/verification; logs via `core.console` auth + bounds; diffs WP-2.4
   `core.diff`, snapshots `core.snapshot`, history WP-4.5; no raw `UNKNOWN`; no target writes from UI; no unauthenticated.
8. **Rollback button.** `deployments.rollback`, explicit confirmation, `SafeStateService.acknowledge` human non-system
   non-requester + audit separate; no `UNKNOWN`; no clearing `SAFE_STATE`; no auto restart; no `ROLLED_BACK` until
   WP-5.7 all checks; offline `tools/recovery` separate; `RollbackRestart NOT_IMPLEMENTED` visible.
9. **Cancellation.** `deployments.cancel`, only legal pre-target-write transitions per `DeploymentState`, requester/admin;
   no cancel in `ROLLING_BACK`, `SAFE_STATE`, `ROLLED_BACK`, `ROLLBACK_FAILED`, `UNKNOWN`; no rollback claim on cancel;
   pending/`UNKNOWN` not success; no cancel after target writes.

## Backend readiness and evidence

WP-5.8 cannot claim product wiring if `deployment REST` is `NOT_IMPLEMENTED`, `deployment` event publisher `NOT_IMPLEMENTED`,
`RollbackRestart NOT_IMPLEMENTED`, `SafeStateService` not transport-wired, `SnapshotStore` not platform-wired,
`VerificationProbes` not product-wired, `CommandProbe`/`COMMAND_OUTPUT` unavailable, `LocalHttpProbe` unavailable,
real WebSocket publisher unavailable, restart `D-001`, supervisor unavailable, platform capability `UNKNOWN`, `D-002`.
UI must show those states. Server-free jsdom tests only until real Paper/browser evidence. No release `v0.6.0`, D-001/D-002 unchanged.
Intermediate PR `Refs #79`; no status-page edits intermediate; final evidence PR updates status + `Closes #79`, runs commitlint,
`node tools/build/verify-all.cjs`, Spotless, `git diff --check`, spec/i18n/security, Web tests/build, PR + post-merge CI/CodeQL/Scorecard,
Japanese comments. `listfiles.txt` untouched. `NOT RUN` not `PASS`. no claim WP-5.9.
