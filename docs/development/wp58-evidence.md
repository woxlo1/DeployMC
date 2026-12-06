# WP-5.8 #79 — final evidence table

PR #299 `feat/wp58-finish-79`. No `Closes #79`: **not every item is real PASS.** `NOT_IMPLEMENTED` /
`UNKNOWN` / `NOT RUN` are never success. `NOT_IMPLEMENTED`/`UNKNOWN` from product code are not PASS.

## Phase status

| Phase | Status | Evidence |
|---|---|---|
| 1 | PASS | `PHASE 1 DONE` 7819a88 0; `postCreateSuccessReturns201`, `postRollbackWithStubbedServicesReturnsNon501`, `rbacDeniedReturns403`, `notImplementedReturns501NeverSuccess`, `invalidTransitionReturns409` |
| 2 | PASS (backend) / NOT RUN (real restoration) | `PHASE 2 DONE` 2326d89 0; `RollbackPlanFactoryTest`; `RollbackService`+`SafeStateService`+`RollbackRestart`+`VerificationEngine` constructor injection; `SnapshotStore`; `RollbackPlan`; real restoration NOT RUN |
| 3 | NOT RUN | `DeploymentPanel` `NOT_IMPLEMENTED` skeleton; `ApiClient` (not `RestClient`); no `core.jar`/`core.validation`/`core.bundle`→manifest; no generated `createDeployment` consumer; no browser |
| 4 | NOT RUN | `DeploymentEventPublisher` exists; no product event source; no real `deployment.state` WS in `DeploymentPanel`; no reconnect/UNKNOWN/history/detail; no browser WS |
| 5 | NOT RUN | rollback `NOT_IMPLEMENTED` backend without `SnapshotStore`/`RollbackRestart`/`VerificationEngine`+snapshots; `SafeStateService` not constructed; cancellation-legal UI absent; EN/JA new keys absent |
| 6 | PASS (checks) / NOT RUN (real envs) | below; no Closes #79 |

## Checks actually run (exact command → result, exit code)

- `npm --prefix tools/spec run lint` → valid OpenAPI/AsyncAPI; `generated client is current`; `generated event constants are current`; exit 0. (Required `npm --prefix tools/spec run generate:web-client` first.)
- `node tools/i18n/check` → `i18n check passed: 0 error(s), 0 warning(s)`; exit 0.
- `node tools/build/verify-all.cjs` → `PASS web / java / cli / python / spec / i18n / compat / e2e`; exit 0. **e2e `browser not run`.** CLI `CARGO_INCREMENTAL` warnings only. NPM audit `2 high severity vulnerabilities` in `tools/spec` (not a check failure; not fixed here).
- `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` → `BUILD SUCCESSFUL`; exit 0.
- `.\gradlew.bat spotlessCheck build --console=plain --no-configuration-cache` → `BUILD SUCCESSFUL`; `verifyJava8`; `Plugin JAR verification passed ... max common bytecode 52`; exit 0. (via ASCII junction `C:\Users\satos\AppData\Local\Temp\deploymc-ascii`; `spotlessCheck` from real path.)
- `.\gradlew.bat test spotlessCheck ...` full Java suite → `BUILD SUCCESSFUL`; exit 0.
- `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` → exit 0.

## NOT RUN (user-run procedure)

Real **Paper** (not production), real **browser**, real **WebSocket**, real **E2E**, real **restoration**
are NOT RUN. They are not PASS. To run:

1. Build: `node tools/build/verify-all.cjs`.
2. Start a **test** Paper server (not production) on loopback; `auth.mode` token/local-onetime; grant `deployments.*` to a test role; no real secrets in repo.
3. `POST /api/v1/deployments` create; verify `CREATED`; upload a **test** artifact via sandbox path; `POST .../cancel` only pre-target-write.
4. Real rollback requires `SnapshotStore` + `RollbackService` + `RollbackRestart` + `VerificationEngine` + persisted `preDeploymentSnapshotIds` + `RestartMode` + `VerificationCheck`; `POST .../rollback`; `SAFE_STATE`→`deployments.rollback` human ack `POST .../safe-state/acknowledge` with `evidenceDigest`; `UNKNOWN`/`NOT_IMPLEMENTED`/`ROLLBACK_FAILED` ≠ `ROLLED_BACK`.
5. Browser: `pnpm --prefix web test`, `pnpm --prefix web build`, open `DeploymentPanel`, verify drag-drop/upload/plan/RestartMode/timeline/reconnect/UNKNOWN/history/detail/rollback-confirm/cancel; `node tools/i18n/check`; EN+JA.
6. Real WebSocket `deployment.state` + reconnect + `UNKNOWN`; real E2E (`tests/e2e`, Playwright; browser not run here).

## Closes

`Closes #79` **not added** (not every item real PASS). `Closes #78` only for WP-5.7. No push to `main`. No production Paper.
`listfiles.txt`, `data/`, `data/minecraft/...` untouched. NOT_IMPLEMENTED/UNKNOWN/NOT_RUN never success.
