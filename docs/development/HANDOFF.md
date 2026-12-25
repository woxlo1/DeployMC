# Handoff

Last updated: 2026-12-24. Read [AGENTS.md](../../AGENTS.md) first, then this file and
[project status](project-status.md).

## What was just done

- WP-7.3 implementation merged in PRs #331, #333, #334, and #335. This final evidence PR updates the status pages and closes issue #89 on merge. Java 8 public extension contracts, registry, Bukkit ServicesManager lifecycle, bounded validator/hook/event pipelines, doclint, a checked-in `javap -public -s` signature gate, and `examples/java-api-plugin/` exist. The signature gate is not japicmp, and Maven Central plumbing/dry-run remains blocked by D-003. Product deployment/host paths do not invoke the pipelines; no running-server, Bukkit-mock, browser, E2E, full-integration, or in-game evidence exists. Next issue in order is #90, subject to owner direction.

- Issue #88 WP-7.2 webhooks is complete with this final evidence PR. PRs #324-#330 added Java 8 `core.webhook` (SSRF-safe target validation, HMAC-SHA256 signatures, bounded event/payload/delivery models, registration model and stores, retry/backoff dispatcher with dead-letter, delivery log, one-hop redelivery, audit callback), signature samples in TypeScript, Python, Java, and Rust with a shared verification guide, and the authenticated `/api/v1/webhooks` REST routes with Bukkit host wiring. All routes require `webhooks.manage`; the signing secret is returned once on create and never listed. Local `node tools/build/verify-all.cjs` 8/8 PASS, Spotless, commitlint, and `git diff --check` passed; Java 1030 tests (0 failures, 0 errors, 4 skipped) and Web 47 files / 345 tests. Server-free: no real webhook receiver, running server, Web UI consumer, browser, or product event source. `WebhookHttpSender` still has a residual DNS-rebinding window because it connects by hostname after validation. D-001/D-002 unchanged.

- Issue #87 WP-7.1 API v1 consolidation is complete with this final evidence PR. The API now has a changelog and Deprecation/Sunset headers, a breaking-change checker against a reviewed baseline, an error-catalog checker, consistent 416 range failures, catalogued deployment error codes with correct status mapping, canonical server.internal, paginated deployment listings, documented 429/rate-limit headers, and no unused Idempotency-Key component. PRs #317-#322 all passed required checks; Java and Web 47 files / 345 tests pass. Server-free: no running server, browser, or WebSocket peer. D-001/D-002 unchanged.

- Issue #86 WP-6.6 load and robustness tests is complete with this final evidence PR. PR #314 rebase-merged four Conventional Commits at `1749cb4`. Server-free smoke tests cover a 50,000-record log flood, 200 always-full slow clients, six malformed WebSocket frames, 30 reconnect cycles under a per-identity cap, a 100,000-entry Web buffer flood, and a 100-cycle Web reconnect storm. The elapsed bounds are documented smoke bounds, not benchmarks. Local `node tools/build/verify-all.cjs` 8/8 PASS, Spotless, commitlint, and `git diff --check` passed; Java 900 tests (0 failures, 0 errors, 2 skipped) and Web 47 files / 344 tests. Post-merge CI `48510995291`, CodeQL `48510995219`, and Scorecard `48510995183` passed. Server-free: no running server, real WebSocket peer, real browser, sustained soak, or profiler; the malformed-frame corpus is fixed, not coverage-guided. D-001/D-002 unchanged.

- Issue #85 WP-6.5 console UI is complete with this final evidence PR. PR #312 rebase-merged at `4d38764`. The console route now has a virtualized log view with ANSI rendering, level/logger/text/regex filters and saved presets, pause/resume, stack-trace folding, copy/export, gap notices, and command input with history, suggestions, and one-time confirmation. Pure helpers live in `web/src/console/`. The Web budget was recalibrated to the measured sizes. Local `node tools/build/verify-all.cjs` 8/8 PASS, Spotless, commitlint, `git diff --check`, and i18n passed; Java 895 tests (0 failures, 0 errors, 2 skipped) and Web 45 files / 340 tests including axe. Post-merge CI `48504892669`, CodeQL `48504892613`, and Scorecard `48504892626` passed. jsdom-only: no real browser, running server, or WebSocket peer; manual screen-reader rows remain NOT RUN. D-001/D-002 unchanged.

- Issue #84 WP-6.4 command execution is complete with this final evidence PR. PR #309 merged the core boundary at `933719a` and PR #310 merged the WebSocket message, Bukkit dispatch result, host wiring, and Web client at `06f4632`. Commands are bounded by host allow/deny/confirm policy, a hard unsafe guard, a per-identity rate limit, and one-time confirmation; every attempt is audited. The console listener requires `console.command` and returns a closed `console.command.result` envelope. Local `node tools/build/verify-all.cjs` 8/8 PASS, Spotless, commitlint, `git diff --check`, and i18n passed; Java 894 tests (0 failures, 0 errors, 2 skipped) and Web 40 files / 250 tests. Post-merge CI `48493302914`, CodeQL `48493302871`, and Scorecard `48493302918` passed. Server-free: no running server, browser, WebSocket peer, or production Paper; the Bukkit primary-thread branch has no real-server evidence.

- Issue #83 WP-6.3 WebSocket console channel is complete with this final evidence PR. PR #307 rebase-merged twelve Conventional Commits at `4e0b470`. The channel supports explicit subscriptions with `filters.expression`, bounded backfill from the ring buffer, one shared per-connection envelope sequence, ping/pong, a writer-idle ping heartbeat with 60-second reader idle, per-identity connection limits, subscription removal before a permission-loss close, AsyncAPI gap envelopes, and `ConsoleRuntime` host wiring that attaches capture on enable and detaches on disable. The Bukkit capability map now advertises log capture and attribution. Local `node tools/build/verify-all.cjs` 8/8 PASS, Spotless, commitlint, and `git diff --check` passed; Java 883 tests (0 failures, 0 errors, 2 skipped) and Web 40 files / 237 tests. Post-merge CI `48280231770`, CodeQL `48280231644`, and Scorecard `48280231565` passed. Server-free: no running server, browser, WebSocket peer, or production Paper. Remaining deviations are recorded in `specification/console/websocket-console.md`.

- Issue #82 WP-6.2 ring buffer and query is complete with this final evidence PR. PR #305 rebase-merged three Conventional Commits at `dac0dac`. `core.console` now has the PART 24.8 filter parser with canonical AST and stable rejection codes, and a bounded indexed `LogRingBuffer` (5,000 records / 8 MiB default) with drop-oldest gap accounting and filter-aware queries. `LogFilterVectorTest` consumes the shared cross-implementation manifest; the inconsistent `level<=INFO` vector was corrected and Java is marked implemented while TypeScript and Rust remain not-implemented. Local `node tools/build/verify-all.cjs` 8/8 PASS, Spotless, commitlint, `git diff --check`, and 7 Python vector tests passed; Java 866 tests (0 failures, 0 errors, 2 skipped) and Web 39 files / 221 tests. Post-merge CI `48257843402`, CodeQL `48257843329`, and Scorecard `48257843406` passed. Server-free: no running server, browser, WebSocket peer, or production Paper, and no CLI/UI consumer of the language yet. D-001/D-002 unchanged.

- Issue #81 WP-6.1 log capture layer is complete with this final evidence PR. PR #303 rebase-merged three Conventional Commits at `a08681e`. `core.log` adds a closed level vocabulary, a bounded structured record, a sink and attach/detach lifecycle, and a recursion guard; `platform.bukkit` adds a real Log4j 2 appender capture with a JUL fallback, selects Log4j only when its core is visible, and fully detaches without leaking plugin references. Log4j 2.20.0 is compile-only and test-only and is never bundled. No host consumer is wired yet, so the log capabilities stay UNAVAILABLE. Local `node tools/build/verify-all.cjs` 8/8 PASS, Spotless, commitlint, and `git diff --check` passed; Java 856 tests (0 failures, 0 errors, 2 skipped) and Web 39 files / 221 tests. Post-merge CI `48250807682`, CodeQL `48250807680`, and Scorecard `48250807671` passed. Evidence is server-free: no running server, browser, WebSocket peer, or production Paper; no cross-version parity while D-001 is open.

- Issue #80 WP-5.9 fault injection and chaos tests is complete with this final evidence PR. PR #301 rebase-merged four Conventional Commits plus a POSIX test fix at `59a0a93`. The deployment state machine now has package-private fault hooks on record commits and idempotency writes, a test-only `FaultInjection` script, full transition coverage with injected failures and simulated kills, and real Windows file-lock, Windows read-only, and POSIX read-only cases. No public API, property, or configuration can enable the hooks. `docs/development/fault-injection.md` records the matrix and the known orphan-reservation limitation. Local `node tools/build/verify-all.cjs` 8/8 PASS, Spotless, commitlint, and `git diff --check` passed; Java 842 tests (0 failures, 0 errors, 2 skipped) and Web 39 files / 221 tests. Post-merge CI `48244158567`, CodeQL `48244158052`, and Scorecard `48244158059` passed. Evidence is server-free: no running server, browser, WebSocket peer, or production Paper; disk-full is simulated. `listfiles.txt` untouched; D-001/D-002 unchanged; no release or support tier.
- Issue #79 WP-5.8 deployment UI is complete. PR #299 was rebase-merged at `89d3086`, and the owner closed issue #79 on 2026-12-08. It wires the deployment REST boundary, the `deployment.state` WebSocket stream, the Web deployment panel, and the Bukkit `DeploymentRuntime`. Evidence is in `docs/development/wp58-evidence.md`; real browser, real Paper server, real WebSocket peer, running-server snapshot storage, and real restart remain NOT RUN or NOT_IMPLEMENTED.

- Issue #78 WP-5.7 automatic rollback, post-rollback verification, boot-loop protection, safe state, human acknowledgment, and manual recovery is complete. Contract PR #292; implementation PR #293 `592ff9c` rebase-merged; this final evidence PR closes #78. Java 8 `core.rollback`. No real restart, external supervisor, Spigot restart, running server, real snapshot/full restoration integration, full integration, E2E, in-game, or release evidence. `UNKNOWN`, `NOT_RUN`, `NOT_IMPLEMENTED`, `TIMEOUT`, `FAILED`, `ROLLBACK_FAILED`, `RESTARTING`, `RESTART_PENDING`, `RESTORED`, `VERIFYING`, `SAFE_STATE` no success. `listfiles.txt` untouched; D-001/D-002 unchanged.
- Issue #77 WP-5.6 verification and health checks is complete. Contract PR #289 `acaf86188cd9329beae908a8d0ce60cdbea93eef`; implementation PR #290 `05648d232233fe88c2b6a154f87ee774aa0cc253` rebase-merged. Java 8 `core.verification`; seven checks; six statuses; only all-`PASSED`; `NOT_RUN`/`NOT_IMPLEMENTED`/`UNKNOWN`/`TIMEOUT`/`FAILED` no success; `VERIFYING -> SUCCEEDED checks-passed` or `FAILED check-failed`; bounded host probes; known complete logs; `CommandProbe` + `COMMAND_OUTPUT`; `HttpProbe` + `LocalHttpProbe` loopback-only no proxy/redirect/credentials; `core.console`; persisted `messageKey`/`code`; EN/JA; WP-5.4 unchanged; no WP-5.7. `CapabilityCatalog` + Bukkit fail closed. Local 8/8 + Spotless + commitlint + diff + core test; PR checks; post-merge `47292574149`, `47292573949`, `47292574020`; contract `47284057250`, `47284057350`, `47284057465`; Japanese comments. Server-free no platform wiring/real evidence; `listfiles.txt` untouched; D-001/D-002 unchanged. Final evidence closes #77.
- Issue #76 WP-5.5 restart orchestration is complete. Contract PR #286 `d57f3420c4b0542425ae09b44da7abde772193a9`; implementation PR #287 `da12f0f68dd3d00737391ed7d734961d44cc0c3d` rebase-merged. Java 8 `core.restart`; Bukkit confirmed save-all + localized notifier; Web `/readyz` bounded reconnect. `RESTART_PENDING -> RESTARTING shutdown-accepted`, `restart-rejected`, `RESTARTING -> VERIFYING startup-recovery`, `mode=none`. 8/8 local, Spotless, commitlint, diff, spec, 15 core + 196 Web; PR checks; post-merge CI `47079538469`, CodeQL `47079538501`, Scorecard `47079538548`; Japanese comments. No restart command/REST/in-game/real supervisor/real Spigot/real Paper/WebSocket/WP-5.6/WP-5.7/release. Final evidence closes #76. D-001/D-002 unchanged.

- Issue #75 WP-5.4 multi-file deployment bundle is complete. PR #283 merged the normative contract at
  `0d626a1`; PR #284 rebase-merged the Java 8 `core.bundle` `BundleDeployer` / `BundleResult`
  implementation at `b0c1875`. `specification/deployment/bundle.md` marks `manifest`,
  `atomic-apply`, `snapshot-link`, `rollback` `IMPLEMENTED`; `health-checks`, `rest-route`, `cli`,
  `github-action` remain `NOT_IMPLEMENTED`. This final evidence PR updates status pages and closes
  #75. Evidence: `git fetch origin main`, commitlint, `node tools/build/verify-all.cjs` 8/8 PASS,
  `.\gradlew.bat spotlessCheck`, `git diff --check`, `node tools/spec/check-bundle.cjs`,
  `npm --prefix tools/spec run lint:bundle`, PR #284 checks, post-merge `CI` `46873714921`, `CodeQL`
  `46873714859`, `Scorecard` `46873714856`, and Japanese verification/post-merge comments. No
  health-check execution, restart orchestration, REST/CLI/Action consumer, server-free-only beyond
  tests, running server, full integration, E2E, or in-game command is claimed.
- Issue #74 WP-5.3 staging and application strategy is complete with this final evidence PR. PR #272
  merged the normative contract at `602d2b2` on `2026-11-30T11:10:11Z` with two Conventional Commits,
  PR #273 rebase-merged the Java 8 `core.staging` implementation at `efd6ab9` on
  `2026-11-30T22:13:37Z` with five Conventional Commits, and PR #280 rebase-merged the real
  loaded-JAR runtime harness at `124e372` on `2026-12-01T06:50:56Z` with five Conventional Commits
  (`5d64814`, `2292311`, `33ff6d1`, `7b290be`, `124e372`). Local checks passed: `git fetch origin
  main`, commitlint, `node tools/build/verify-all.cjs` with all eight toolchains `PASS`,
  `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` BUILD SUCCESSFUL, and
  `git diff --check` with no output. Java XML reports 758 tests, 0 failures, and 0 errors; 27 harness
  tests and 5 probe tests pass. All required PR checks and post-merge CI/CodeQL/Scorecard passed.
  CI run [46593641442](https://github.com/woxlo1/DeployMC/actions/runs/46593641442) recorded
  `staging-v1` as `pass` on both Ubuntu and Windows with 15/15 checks true: the loaded fixture logged
  1.0.0, the real `core.staging` boundary refused direct replacement and selected `UPDATE_FOLDER`,
  the active digest stayed unchanged during staging, and the harness-driven `plugins/update/` copy
  plus restart produced 1.1.0 with matching digest and no `.part` leftovers. No product host apply
  path, restart command, REST/Web consumer, CLI, or in-game command consumed the boundary. Paper is
  the only platform row with runtime evidence; all others remain `NOT RUN`. Support tier, release,
  and a `v0.6.0` tag are not claimed while gates #127-#130 remain open; D-001 and D-002 are unchanged.
- Issue #73 WP-5.2 deployment model and persistence is complete with this final evidence PR. PR #269
  merged the normative contract at `dda88f2` on `2026-11-30T09:48:20Z` with two Conventional Commits
  (`b7fd964`, `dda88f2`), and PR #270 rebase-merged the Java 8 `core.deploy` implementation at
  `63b9301` on `2026-11-30T10:30:35Z` with five Conventional Commits preserved on `main` (`cf93ce8`,
  `9ec01f6`, `ae5507c`, `ea52908`, `63b9301`). The model has 19 states, 29 transitions, bounded
  canonical JSON records, fault-injectable atomic commits, hashed idempotency, a single-active lock,
  cancellation and approval boundaries, a pure recovery planner, and a host-controlled coordinator.
  Local checks passed: `git fetch origin main`, commitlint,
  `node tools/build/verify-all.cjs` with all eight toolchains `PASS`,
  `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` BUILD SUCCESSFUL, and
  `git diff --check` with no output. Java XML reports 732 tests, 0 failures, 0 errors, and 1 skipped;
  the 32 deployment-model targeted tests and the product model conformance test pass. Both PRs had
  18/18 required and 21/21 listed checks pass, with Japanese verification and post-merge comments;
  a correction comment on PR #270 records eight passing toolchains, not seven. Post-merge CI,
  CodeQL, and Scorecard passed at both `dda88f2` and `63b9301`. Evidence is server-free: no staging,
  target writes, restart orchestration, plugin verification, rollback execution, REST/Web consumer,
  platform host, running server, Bukkit mock, browser, E2E run, full integration suite, or in-game
  command exercised it. Support tier, release, and a `v0.6.0` tag are not claimed while gates
  #127-#130 remain open; D-001 and D-002 are unchanged.
- Issue #72 WP-5.1 JAR inspection and validation is complete. PR #266
  merged the normative contract at `a5472ef` on `2026-11-30T08:08:18Z` with two Conventional Commits
  (`6b9d849`, `a5472ef`), and PR #267 rebase-merged the Java 8 `core.jar` implementation at `1f8a564`
  on `2026-11-30T08:51:57Z` with seven Conventional Commits preserved on `main` (`e05392b`,
  `74716c4`, `ed052b3`, `c46a141`, `820c355`, `9cf9619`, `1f8a564`). The validator reads ZIP
  central-directory metadata without extraction, checks four descriptor families, returns bounded
  deterministic localized `jar.*` findings, and fails closed when a required signature has no
  host-supplied verifier. All six PART 35 hostile archive fixtures pass through the real validator
  with manifest `current.reader` values unchanged. Local checks passed: `git fetch origin main`,
  commitlint, `node tools/build/verify-all.cjs` with all eight toolchains `PASS`,
  `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` BUILD SUCCESSFUL, and
  `git diff --check` with no output. Java XML reports 700 tests, 0 failures, 0 errors, and 1 skipped;
  the JAR tests contribute 23 validator and 7 hostile-fixture tests. Both PRs had 18/18 required and
  21/21 listed checks pass, with Japanese verification and post-merge comments. Post-merge CI,
  CodeQL, and Scorecard passed at both `a5472ef` and `1f8a564`. Evidence is server-free: no
  deployment engine, REST route, Web UI, running server, Bukkit mock, browser, E2E run, full
  integration suite, or in-game command consumed it. Full configuration-bound wiring,
  hash-policy file parsing, verifier budget, malware detection, support tier, and release are not
  claimed. D-001 and D-002 are unchanged, and no `v0.6.0` tag is claimed while gates #127-#130
  remain open.
- Issue #71 WP-4.9 real Paper Web E2E and documentation assets is complete with this final evidence
  PR. PR #262 merged the contract at `3ef916d`, PR #263 merged the harness and Playwright suite at
  `c3ecaf9`, and PR #264 rebase-merged at `9e1e8e9` on `2026-11-30T07:25:38Z`, preserving eleven
  Conventional Commits (`0b9e27e`, `f475b30`, `5cbd65b`, `6635f47`, `adff1ba`, `024a7ad`, `1995521`,
  `563a35c`, `b6ef981`, `d8958b5`, `9e1e8e9`). The required Ubuntu `compat` CI job starts Paper
  `26.3` build `256`, passes a short-lived token only through `DEPLOYMC_E2E_TOKEN` to Chromium, runs
  10 passing authenticated UI tests, and records 4 `NOT IMPLEMENTED` skips. `e2e-v1.json` is `pass`
  with all 13 checks true, `playwrightExitCode: 0`, and `assetExitCode: 0`. The CI artifact
  `wp49-docs-assets` contains 12 PNGs and 2 GIFs; all 14 were checked for format, 1280x800 size,
  bytes, SHA-256, and six 250 ms GIF frames, then committed under `assets/` with a manifest. Both
  READMEs link them with explicit structural-inspection and no-tier wording. Local checks passed:
  `git fetch origin main`, commitlint exit 0, `node tools/build/verify-all.cjs` with all eight
  toolchains `PASS`, `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache`
  BUILD SUCCESSFUL, `git diff --check` exit 0, 21 compatibility-harness tests OK, and the E2E
  structural check. All PR checks and post-merge CI `46373632185`, CodeQL `46373632146`, and
  Scorecard `46373632176` passed. Local real-Paper E2E and browser capture remain `NOT RUN`; visual
  review and OCR of the assets were not performed. No support tier, release, full integration suite,
  in-game command, or real Cloudflare environment is claimed. D-001 and D-002 are unchanged, and no
  `v0.5.0` tag or release is claimed while gates #127-#130 remain open.
- Issue #70 WP-4.8 Embedding and size budget is complete with its final evidence PR. PR #260
  rebase-merged seven Conventional Commits at `aa906a2` on `2026-11-29T06:07:40Z`, preserving
  `4207183`, `d968c94`, `6cef3db`, `12f6748`, `f036f1c`, `4c69c94`, and `aa906a2` on `main`. Root Gradle
  installs pinned pnpm dependencies, builds and verifies `web/dist`, and embeds it in a reproducible
  plugin JAR. Vite emits a `react-vendor` chunk, disables production source maps by default, and writes
  a deterministic local bundle report; `web/budget.json` holds the thresholds enforced in the `java`
  CI job. CodeQL Java autobuild now prepares pnpm/Node because `gradlew testClasses` reaches the Web
  build tasks. All 35 Web test files / 189 tests pass; all seven toolchains, 18/18 required PR checks,
  and post-merge CI/CodeQL/Scorecard passed. Measured budgets are 96,602 bytes of Web JS gzip, a
  45,640-byte largest chunk, and a 4,981,517-byte JAR; 16 Web artifact hashes and the JAR hash were
  stable across repeated builds. Evidence is local, deterministic, and server-free: no browser,
  running server, real WebSocket endpoint, E2E, full integration suite, in-game command, or screen
  reader exercised it. No new dependency or user-facing string was added, so i18n catalogs are
  unchanged. Budgets are regression thresholds, not performance, support-tier, or release claims.
  D-001 and D-002 are unchanged, and no `v0.5.0` tag or release is claimed while gates #127-#130 remain
  open.
- Issue #69 WP-4.7 Accessibility and quality is complete with its final evidence PR. PR #258
  rebase-merged eight Conventional Commits at `272989e` on `2026-11-29T05:10:03Z`, preserving
  `8a8189d`, `00ee4b4`, `afdc6d1`, `205f313`, `4160200`, `788b2b5`, `a99bed4`, and `272989e` on
  `main`. Dialogs share a focus trap with opener restore and Escape close; the file tree has ARIA
  tree semantics, roving focus, and keyboard actions including a keyboard-reachable move destination
  picker. Diff row kinds and upload progress bars have catalog-backed names. `axe-core` checks all
  11 routes in three preview states and the dark theme in jsdom with only `color-contrast` and
  `label-content-name-mismatch` disabled; token ratios and reduced motion are checked separately.
  All 34 Web test files / 186 tests pass; `docs/i18n/STATUS.md` reports 397 keys per catalog with 0
  missing and 0 structural errors; all seven toolchains, 18/18 required PR checks, and post-merge
  CI/CodeQL/Scorecard passed. Evidence is server-free with jsdom, axe-core, and fetch mocks only: no
  browser, screen reader, running server, real WebSocket endpoint, E2E, full integration suite, or
  in-game command exercised it. Every manual row in `docs/development/accessibility-smoke.md` is
  `NOT RUN`; this is not a conformance audit. The `?state=loading|empty|error` preview contract is
  preserved and Japanese strings are an AI-assisted draft. D-001 and D-002 are unchanged, and no
  `v0.5.0` tag or release is claimed while gates #127-#130 remain open.
- Issue #68 WP-4.6 Localization of the UI is complete with its final evidence PR. PR #256
  rebase-merged four Conventional Commits at `8325797` on `2026-11-29T04:11:38Z`, preserving `97cada3`,
  `1d9080f`, `30001fb`, and `8325797` on `main`. English is bundled as the fail-closed catalog, Japanese
  is loaded as a separate lazy chunk, ICU date/time/number/relative directives use UTC `Intl`, the
  selected locale is persisted, and RTL `document.documentElement.dir` is exercised with a test-only
  locale. Pseudo and RTL catalogs are hidden from the language switcher; missing keys fall back through
  English to a cataloged generic message with development-only warnings. A local ESLint rule rejects
  hard-coded JSX prose. All 30 Web test files / 171 tests pass; `docs/i18n/STATUS.md` reports 384 keys
  per catalog with 0 missing and 0 structural errors; all seven toolchains, 18/18 required PR checks,
  and post-merge CI/CodeQL/Scorecard passed. Evidence is server-free with jsdom/fetch mocks only: no
  browser, running server, real WebSocket endpoint, E2E, full integration suite, or in-game command
  exercised it. The `?state=loading|empty|error` preview contract is preserved and Japanese strings
  are an AI-assisted draft. D-001 and D-002 are unchanged, and no `v0.5.0` tag or release is claimed
  while gates #127-#130 remain open.
- Issue #67 WP-4.5 History and diff UI is complete. Its final evidence PR #255 closed the issue. PR
  #254 rebase-merged three Conventional Commits at `08284b5` on `2026-11-29T02:55:15Z`, preserving
  `27da005`, `e5e9a8f`, and `08284b5` on `main`. The `snapshots` route now hosts a sandbox-relative
  per-file timeline, any-two comparison with side-by-side or inline diff, semantic and JAR metadata
  views, and confirmed restore. The bounded API validates ids, paths, diff modes, page and timeline
  limits, and the 2 MiB total diff budget; restore checks the live revision before sending `If-Match`
  and fails closed on unproven absence. All 29 Web test files / 163 tests pass; all seven toolchains,
  20/20 required PR checks, and post-merge CI/CodeQL/Scorecard passed. Evidence is server-free and
  jsdom/fetch-mock only: no browser, running server, real WebSocket endpoint, E2E, full integration
  suite, or in-game command exercised it. The `?state=loading|empty|error` preview contract is
  preserved, all decisions remain server-authoritative, and Japanese strings are an AI-assisted draft.
- Issue #66 WP-4.4 Editor is complete. Its final evidence PR closed the issue. PR #252 rebase-merged eight
  Conventional Commits at `8b8117b` on `2026-11-29T01:06:44Z`, preserving `a57d50d`, `fdc1390`,
  `635b2d3`, `c24df46`, `5040571`, `bbfed26`, `244f974`, and `8b8117b` on `main`. The `files` route
  now hosts a bounded UTF-8 text editor with a CSP-compatible same-origin lint worker, deterministic
  fallback, closed presence counts, server-authoritative validation, revision-checked writes,
  read-only decisions, manual conflict views, and unsaved-change guards. All 150 Web tests in 27
  files pass; all seven toolchains, 18/18 required PR checks, and post-merge CI/CodeQL/Scorecard
  passed. Evidence is server-free with jsdom, fetch mocks, and fake sockets/workers only: no browser,
  running server, real WebSocket endpoint, E2E, full integration suite, or in-game command exercised
  it. The `?state=loading|empty|error` preview contract is preserved, no CodeMirror or Monaco
  dependency was added, ADR-0011 is unchanged, and Japanese strings are an AI-assisted draft.
  D-001 and D-002 are unchanged, and no `v0.5.0` tag or release is claimed while gates #127-#130
  remain open.
- Issue #65 WP-4.3 File explorer is complete; its final evidence PR closed the issue. PR #250
  rebase-merged five Conventional Commits at `8b99a23` on `2026-11-28T06:57:36Z`, preserving
  `c49789f`, `feed420`, `6260f6b`, `87aceec`, and `8b99a23` on `main`. The `files` route now hosts a
  sandbox-relative explorer with a lazy-loaded virtualized tree, breadcrumbs, bounded filename search,
  multi-select, file-type icons, confirmed create/rename/delete, drag-and-drop moves with ETag conflict
  handling, server-explained protected/readonly badges, and cancelable uploads with real local read
  progress. All 121 Web tests in 20 files pass, including 23 focused API/tree/UI tests; all seven
  toolchains, 18/18 required PR checks, and post-merge CI/CodeQL/Scorecard passed. Evidence is
  server-free and jsdom/fetch-mock only: no browser, running server, real WebSocket endpoint, E2E,
  full integration suite, or in-game command exercised it. The `?state=loading|empty|error` preview
  contract is preserved, the UI never builds absolute or traversal paths, and Japanese strings are an
  AI-assisted draft. D-001 and D-002 are unchanged, and no `v0.5.0` tag or release is claimed while
  gates #127-#130 remain open.
- Issue #64 WP-4.2 API client and state is complete; its final evidence PR closed the issue. PR #248
  rebase-merged six Conventional Commits at `eda9ceb` on `2026-11-28T05:52:12Z`, preserving
  `e2e5268`, `8353b4e`, `13c41d7`, `1da3f5d`, `0d116c2`, and `eda9ceb` on `main`. It generates REST
  operations/types from OpenAPI and WebSocket constants from AsyncAPI, enforces drift in spec lint,
  and adds a bounded REST client, strict verified identity display, in-memory-only bearer state with
  401 clearing, an opaque-identity-scoped query cache, a conflict notice, and a WebSocket client with
  envelope validation, id de-duplication, per-connection gap detection, bounded backoff, and
  resubscription. All 98 Web tests in 17 files pass, spec reports 30 passing tests, and all seven
  toolchains, 18/18 required PR checks, and post-merge CI/CodeQL/Scorecard passed. Evidence is
  server-free and jsdom/fake-socket only: no browser, running server, real WebSocket endpoint, E2E,
  full integration suite, or in-game command consumed these surfaces, and no product event publisher
  or live screen consumes the new client. Native browser WebSockets cannot set `Authorization`, so no
  token is put in URLs or subprotocols. New Japanese strings are an AI-assisted draft. D-001 and
  D-002 are unchanged, and no `v0.5.0` tag or release is claimed while gates #127-#130 remain open.
- Issue #63 WP-4.1 Web UI shell is complete. PR #246 rebase-merged three
  Conventional Commits at `1b16590` on `2026-11-28T04:31:45Z`, preserving `f325b68`, `e48f20c`, and
  `1b16590` on `main`. The shell adds hash-compatible routes for all 11 inventory screens with
  `?state=loading|empty|error` previews, a sidebar/header/content/status layout on design tokens,
  light/dark/system themes, a keyboard-shortcut framework with a focus-trapped help dialog,
  catalog-key-only global toasts, and a redacted error boundary with generated `req_…` ids. All 62
  Web tests in 10 files pass; lint, format, build, all seven toolchains, 19/19 PR checks, and
  post-merge CI/CodeQL/Scorecard passed. Evidence is server-free and jsdom-only: no browser, running
  server, E2E, full integration suite, or in-game command rendered or exercised the shell, and only
  the Doctor panel is API-connected. Japanese strings are an AI-assisted draft. D-001 and D-002 are
  unchanged, and no `v0.5.0` tag or release is claimed while gates #127-#130 remain open.
- Issue #62 WP-3.7 Security documentation and guides is complete. PR #244
  rebase-merged five Conventional Commits at `0c6d70b` on `2026-11-28T03:28:41Z`, preserving
  `99c0279`, `db7409d`, `c173f30`, `4ad405c`, and `0c6d70b` on `main`. It adds a normative
  secure-deployment contract, finalizes the v1 threat model, adds a placeholder-only Cloudflare Tunnel
  guide with official sources and an access date, and adds the administrator hardening guide. All
  seven deployment checklist rows are `NOT RUN`; the guide is verified documentation, not verified
  deployment. All 18 required PR checks passed, and post-merge CI, CodeQL, and Scorecard succeeded;
  local verification reported 7/7 toolchains `PASS` and `BUILD SUCCESSFUL` for Spotless. No product
  code, CI gate, runtime string, i18n key, doctor check, Cloudflare account, tunnel, running server,
  browser, E2E run, or full integration suite was used. The master specification targets `v0.4.0`,
  but no tag or GitHub Release exists and release gates #127-#130 remain open. D-001 and D-002 are
  unchanged.
- Issue #61 WP-3.6 Web-facing protections is complete. PR #241 merged the
  normative contract at `1cffb46` as three Conventional Commits, and PR #242 was rebase-merged at
  `d36db83` on `2026-11-27T10:16:41Z` with six Conventional Commits preserved on `main`. The embedded
  transport now resolves an effective peer only from trusted literal IP/CIDR peers, validates exact
  WebSocket Origins, evaluates bounded per-peer/per-identity/auth-failure buckets with redacted rate
  headers, enforces endpoint body and WebSocket limits, and locks out token-mode peers after repeated
  failures with bounded backoff. Role limits may lower but never raise the identity budget. All 18
  required checks passed for PR #242, and post-merge CI, CodeQL, and Scorecard passed at both merge
  commits. The merged tree reports 670 Java tests with 0 failures, 0 errors, and 1 skipped, with all
  seven toolchains passing. Evidence is server-free and embedded-socket only; no running server,
  Bukkit mock, browser, E2E run, full integration suite, or in-game command exercised the protections.
  No Web UI consumes them, the doctor check count is unchanged, and audit `actor.ip` remains null.
  D-001 and D-002 are unchanged.
- Issue #60 WP-3.5 audit log is complete with its final evidence PR. PR #235 merged the normative
  contract at `f4f89a8`; PR #236 merged the Java 8 writer, reader, bounded query, verifier, rotation,
  retention, and deterministic tests at `d6fd2b8`; PR #237 merged the authenticated query/export/
  verify routes, mutation recorder, localized transport messages, and RBAC permissions at `e6538f7`;
  PR #238 replaced generated
  test randomness with `SecureRandom` at `f085782`; and PR #239 was rebase-merged at `f500486` on
  `2026-11-27T07:42:55Z` with four Conventional Commits preserved. Audit v1 commits `pending` before
  a privileged mutation and then `success` or `failed`, uses JCS canonical JSON, `sha256:` chain
  hashes, an integer-only signed 64-bit number profile, a sensitive-detail guard, rotation
  continuations, anchor-covered retention, and daily plus clean-shutdown anchors. The Bukkit host
  opens and closes the store, wraps file/snapshot mutations and automatic snapshots, and records
  console dispatch, reload, token create/revoke, and `deploymc audit verify`. The command requires
  `deploymc.command.audit`, and `actor.ip` is always null. All required PR checks passed; PR #239's
  post-merge CI, CodeQL, and Scorecard runs succeeded. The merged tree reports 642 Java tests with 0
  failures, 0 errors, and 1 skipped, with all seven toolchains passing. Evidence is server-free,
  embedded-socket, generated-descriptor, and handler-level only; no running server, Bukkit mock,
  browser, E2E, full integration suite, or in-game command exercised the audit path. No Web UI
  consumes the audit routes, and there is no off-host anchor. D-001 and D-002 are unchanged.
- Issue #59 WP-3.4 RBAC engine is complete with its final evidence PR. PR #232 merged the normative
  contract at `4bd654b`; PR #233 was rebase-merged at `ca1d070` on `2026-11-26T08:05:25Z` with nine
  Conventional Commits preserved on `main`. WP-3.4 adds a closed 23-permission registry, immutable
  policy snapshots with sandbox-resolved path scopes, owner-derived token scope narrowing, a reserved
  `local-onetime` identity, deny-all on invalid reload, a centralized REST/WebSocket gate with
  authenticated `/api/v1/me`, WebSocket close `4403` on permission loss, a redacted 15th doctor check,
  and console `token create --owner`. Errata E-003 and E-004 clarify explain nullability and remove
  stale no-RBAC wording. All 18 required checks passed after the compatibility fixture was given an
  owner-scoped `server.read` role; post-merge CI, CodeQL, and Scorecard passed at `ca1d070`. The
  merged tree reports 599 Java tests with 0 failures, 0 errors, and 1 skipped, with all seven
  toolchains passing. Local evidence is server-free, embedded-socket, and command-output only; CI
  Paper smoke ran on Ubuntu and Windows, but no local running server, Bukkit mock, browser, E2E,
  full integration suite, or in-game command exercised WP-3.4. Issue #59 was reopened after an
  unintended auto-close at the implementation merge and closed with its final evidence PR.
- Issue #58 WP-3.3 token and one-time-token modes is complete. PR #228 merged the normative contract
  at `72bddd2`, PR #229 merged the core token lifecycle and auth enforcement at `8056492`, and PR
  #230 rebase-merged the host and console wiring at `49c544e` with four Conventional Commits. Tokens
  are stored only as SHA-256 digests of the complete 256-bit secret; records support optional
  declaration-order scopes, revocation checked before expiry, last-used persistence, and fail-closed
  metadata writes. `local-onetime` keeps one token in memory, prints it once, requires loopback unless
  explicitly overridden, bounds TTL and attempts, and burns after repeated wrong credentials. Console
  create/revoke/list commands clamp TTL, validate scopes, complete tab input, and never print a digest
  or raw exception. Scopes were stored and shown but not enforced until WP-3.4 RBAC; WP-3.4 now
  narrows them to the token owner's effective permissions. All 18 required checks passed on each
  stage; post-merge CI/CodeQL/Scorecard passed at all three merge commits. The merged tree reports
  544 Java tests with 0 failures, 0 errors, and 1 skipped. PR #231 closed #58. Evidence is server-free
  and embedded-socket only; no running server, Bukkit mock, browser, E2E run, full integration suite,
  or in-game command exercised WP-3.3.
- Issue #57 WP-3.2 Cloudflare Access JWT verifier is complete. PR #224 merged the core verifier at
  `d4a1576`; PR #226 merged the host, transport, doctor, configuration, Web, and CI wiring at
  `d075646`. The verifier accepts only RS256 with a required `kid`, reads only
  `Cf-Access-Jwt-Assertion`, validates issuer/audience/expiry/not-before/issued-at with bounded skew,
  uses a bounded HTTPS-only JWKS cache with ETag revalidation and bounded stale-while-error, and fails
  closed when JWKS is unavailable. Diagnostics expose only closed rejection codes and counts. All 11
  JWT vectors pass through the product verifier; the merged tree at that stage reported 516 Java tests
  with 0 failures, 0 errors, and 1 skipped. Required PR checks and post-merge CI/CodeQL/Scorecard
  passed at both merge commits; Japanese verification and evidence comments are recorded on both PRs.
  Its final evidence PR closed #57. No running server, Bukkit mock, browser, E2E, full integration
  suite, or in-game command exercised WP-3.2, and real Cloudflare compatibility remains unclaimed
  until D-002 is resolved. WP-3.4 RBAC still does not make Cloudflare JWT identities
  admin-equivalent, so the REST doctor route stays host-only.
- Issue #56 WP-3.1 auth framework merged its implementation in PR #222 as two Conventional Commits:
  `41b6fee` added the final core request/authentication boundary and `1ba834b` wired the explicit
  `AuthContext` and uniform 401/403 failures through the transport. All 18 required PR checks passed,
  Japanese verification and post-merge evidence were posted, and post-merge CI/CodeQL/Scorecard passed
  at `1ba834b`. `node tools/build/verify-all.cjs` reported all seven toolchains `PASS`; the merged tree
  has 495 Java tests with 0 failures, 0 errors, and 1 skipped. No running server, Bukkit mock, browser,
  E2E, full integration suite, or in-game command exercised WP-3.1, and no RBAC engine existed at
  that stage. Issue #56 closed through its own final evidence PR; WP-3.2 later added the Cloudflare
  verifier and WP-3.4 added RBAC.
- Issue #118 PART 40.3 early spikes are recorded in PR #210. Seven documents under
  `docs/research/spikes/` separate `OBSERVED`, `SOURCE-VERIFIED`, `LOCAL-ONLY`, and `NOT RUN`; ADRs
  link to the evidence without changing decisions. The Windows replacement probe observed
  HResult `0x80070020` without `FILE_SHARE_DELETE` and success with it. The 6 log-corpus tests, Web
  and Java size subsets, full `verify-all.cjs`, Spotless check, commitlint, and `git diff --check`
  passed locally. No real server, supervisor, Folia, browser, editor benchmark, E2E, or in-game
  command was run; D-001 still blocks restart evidence.
- Issue #119 PART 41 quality reporting merged in PR #211 at `e0f6ddb`. It adds
  `tools/quality/check.cjs`, a deterministic report, five report tests, and documentation. It
  enforces only the two budgets derived from #118 and marks the other 11 areas `NOT MEASURED`. The
  5 tests, quality check, full `verify-all.cjs`, Spotless, commitlint, and `git diff --check` passed
  locally; post-merge CI, CodeQL, and Scorecard also passed. Issue #119 closed at
  `2026-11-23T11:25:53Z`.
- Issue #120 PART 39 specification change control merged in PR #212 at `d068990`. It adds
  `spec-errata.md` with seed `E-001`, the reviewed `spec/` branch workflow, explicit owner approval
  rules, and a mandatory milestone consistency audit. The 20 required checks and post-merge CI,
  CodeQL, and Scorecard passed; issue #120 closed at `2026-11-23T11:43:16Z`.
- Issue #123 PART 40.4 dependency policy merged in PR #213 at `671a702`. It adds
  `dependency-policy.md` and links it from the CI guide, documenting selection, pinning, review,
  updates, exemptions, advisory verification, severity response, and release-branch security fixes
  with recorded gaps. Issue #123 closed at `2026-11-24T07:29:03Z`.
- Issue #121 PART 40.5 triage records all 17 open Dependabot PRs (#23-#39) in
  `docs/development/dependabot-triage.md`. It identifies 3 rebase-then-merge candidates, 2
  breaking-change reviews, 12 failing PRs that stay open, and 2 close candidates awaiting owner
  decision. PR #215 merged its final evidence at `267d690`; issue #121 closed at
  `2026-11-24T07:55:44Z`. No dependency PR was changed.
- Issue #122 advisory remediation merged PR #217 at `9be2fa0`, was reopened at
  `2026-11-24T08:42:28Z` after 3 alerts remained, and then merged PR #218 at `ba22d03`. PR #218
  upgraded Web Vite to 6.4.5 and replaced `@asyncapi/cli` with direct `@asyncapi/parser` validation,
  removing the bundled `npm` tree and its `minimatch` alert. Post-merge CI, CodeQL, and Scorecard
  passed, the final Security-tab recheck found 0 open alerts, and issue #122 closed at
  `2026-11-24T09:04:02Z`. `docs/development/advisory-remediation.md` records all unique GHSA records,
  official sources, verification, and final state. The owner approved the full remediation attempt;
  existing Dependabot PRs #23-#39 were not touched.
- Issue #117 PART 36 observability baseline merged in five stages: PR #203 (`072feda`) added the
  normative doctor, logging, metrics, and self-protection contract; PR #204 (`2f3abfc`) added the
  Web doctor panel; PR #205 (`7555c3d`) added `core.doctor`; PR #206 (`d42f5d2`) added transport
  observability and the watchdog fix; and PR #207 (`b882f95`) wired the Bukkit host. PR #207 was
  rebase-merged so its five Conventional Commits remain individually on `main`, following the
  owner's rule that large work be split into reviewable commits. Issue #117 was reopened after PR
  #205 and kept open through all implementation stages; this final evidence PR closes it after
  merge. All five PRs have Japanese verification and post-merge evidence comments, with passing
  post-merge CI, CodeQL, and Scorecard. Local `node tools/build/verify-all.cjs` reported `PASS` for
  all seven toolchains with 473 Java tests (0 failures, 0 errors, 1 skipped). No running server,
  Bukkit mock, browser, E2E, full integration suite, or in-game command exercised the PART 36 paths.
- Issue #116 PART 33 algorithm regression suites merged in PR #199 (`0b83150`), PR #200
  (`98b6b79`), and PR #201 (`5d279c6`): 60 dedicated tests covering file safety, runtime limits,
  and auth/RBAC. Implemented boundaries are tested against real code; algorithms without a product
  implementation remain specification and fixture contracts with gaps recorded as `NOT IMPLEMENTED`.
  No product code, CI, build files, documentation, or user-facing strings changed in those PRs.

- WP-0.2 (issue #2) was completed in PR #131: `docs/research/` now contains the naming check,
  competitive analysis, and license comparison. All 15 required checks passed before merge.
- WP-0.7 (issue #7) was verified as already delivered by PR #18 and closed. Its failure probes and
  green runs are documented on the issue and PR.
- WP-0.10 (issue #10) adds this tracking document set: project, compatibility, i18n, quality,
  risks, v1 checklist, and handoff.
- WP-1.1 (issue #41) adds `CapabilityCatalog` and `CapabilityDefinition` in `core`, plus a
  `FakePlatformAdapter` test double and 16 new tests. `.\gradlew.bat build verifyJava8` passed on
  2026-11-18 through the ASCII junction: 48 Java tests, 0 failures, Java 8 bytecode check passed.
- WP-1.2 (issue #42) was completed in PR #134 and merged at `34e94f5`. Added `platform/bukkit`:
  generated `plugin.yml` (`api-version: '1.13'`, no `folia-supported`), `DeployMCPlugin`,
  `BukkitPlatformAdapter`, localized startup banner/messages, capability map, and task cleanup.
  Verified with `.\gradlew.bat build verifyJava8 --console=plain` through the ASCII junction:
  70 Java tests, 0 failures, Java 8 bytecode check passed. `node tools/build/verify-all.cjs`
  reported `PASS` for `java`, `web`, `cli`, `python`, `spec`, and `i18n`. Real Paper load and
  clean-disable thread dumps were not performed at that stage; the pinned WP-1.8 smoke entry later
  covered both.
- WP-1.3 (issue #43) was completed in PR #135 and merged at `dbb32ae`; the issue closed. ADR-0003
  accepted Netty 4.1.141.Final after the recorded spike, and `transport/` now has internal
  interfaces, `NettyTransportServer`, config/policy/logging types, and 9 integration tests. The
  Shadow JAR relocates Netty and excludes the unused BlockHound service file. Verified with
  `.\gradlew.bat build verifyJava8 --console=plain` through the ASCII junction: 79 Java tests,
  0 failures, Java 8 bytecode check passed. `node tools/build/verify-all.cjs` reported `PASS`
  for all six toolchains. Post-merge `main` CI, CodeQL, and Scorecard runs all passed. No Minecraft
  server was started and no product routes are registered.
- WP-1.4 (issue #44) was completed in PR #137 and merged at `4548b4b`; the issue closed. `StaticAssetHandler`
  serves only `deploymc-web/` classpath resources with safe decoding, traversal rejection, SPA fallback
  that never shadows `/api`, correct content types, hashed-asset immutable caching, worker-capable HTML
  CSP, and precompressed `.br`/`.gz` variants. The Web build now generates those variants, the plugin
  build packages `web/dist` under `deploymc-web/`, and CI plus `verify-all.cjs` build Web before Java.
  Verified locally with `gradlew build verifyJava8 --console=plain` (93 Java tests, 0 failures),
  `pnpm test` (14 tests), `node tools/build/verify-all.cjs` (all six toolchains `PASS`), and JAR entry
  inspection. All 17 pull-request checks and the post-merge `main` CI, CodeQL, and Scorecard runs
  passed. No browser, real server, or product route was tested.
- WP-1.5 (issue #45) is complete and the issue is closed. Its first stage merged in PR #139 at
  `5fc04a1`: a hardened SnakeYAML loader (2.9 at the time, 2.7 after WP-1.7), schema validation
  with localized 1-based diagnostics, default generation, timestamped migration backups, atomic
  writes, immutable `ConfigView`, safe
  reload, and a 250-case deterministic fail-closed property test. SnakeYAML is relocated in the Shadow
  JAR. Verified on 2026-11-18 through the ASCII junction with `gradlew spotlessApply :core:test` (53
  core tests), `gradlew build verifyJava8` (121 Java tests, 0 failures, Java 8 check passed), and JAR
  inspection (254 relocated, 0 unrelocated SnakeYAML classes). All 16 required PR checks and the
  post-merge `main` CI, CodeQL, and Scorecard runs passed. The second stage merged in PR #141 at
  `f853136`: config-driven Bukkit startup, `/deploymc status|reload|doctor|token`, five operator-only
  permission nodes, localized English/Japanese command catalogs, a server-free `ConfigCommandHandler`,
  and tab completion. Verified on 2026-11-19 with `gradlew spotlessApply :platform:bukkit:test` (42
  Bukkit tests), `gradlew spotlessApply build verifyJava8` (133 Java tests, 0 failures, Java 8 check
  passed), `node tools/i18n/check`, and JAR descriptor inspection. `doctor` reports only implemented
  checks and explicitly disclaims a support-tier verdict; `token` is console-only and creates nothing.
  All required PR checks passed. Post-merge CI and Scorecard passed; the first CodeQL post-merge
  autobuild failed on plugin dependency resolution from `plugins.gradle.org`, and a rerun passed all
  three language analyses. Evidence PR #142 merged at `682e32d`, its required checks and post-merge
  CI, CodeQL, and Scorecard runs passed, and issue #45 was closed. No real server load or in-game
  command execution was performed.
- WP-1.6 (issue #46) is complete and the issue is closed. PR #144 merged at `d38217f`: a manual
  `.properties` loader with per-key sender/server-default/English fallback, named placeholders,
  catalog diagnostics, reflective sender locale detection, and legacy color translation only at the
  Bukkit send boundary. Verified on 2026-11-19 through the ASCII junction with
  `gradlew spotlessApply :platform:bukkit:test build verifyJava8` (50 Bukkit tests; 143 total Java
  tests, 0 failures, 0 errors, Java 8 check passed), `node tools/i18n/check` (0 errors, 0 warnings),
  and `git diff --check`. No new user-facing strings were added. All required PR checks passed after
  a Java CodeQL autobuild dependency-resolution failure and successful rerun. Post-merge `main` CI,
  CodeQL, and Scorecard passed. Evidence PR #145 merged at `e812be6`; its required checks and
  post-merge CI, CodeQL, and Scorecard runs passed, and issue #46 was closed. No real server load,
  in-game command execution, browser rendering, or text-component compatibility check was performed.
- WP-1.7 (issue #47) merged in PR #147 at `db3e33a` and the issue is closed. SnakeYAML moved from
  `io.github.snake-yaml:2.9` (major 53, JavaSE 9 manifest) to `org.yaml:snakeyaml:2.7` (major 52,
  JavaSE 1.8 manifest). Shadow relocates Netty and SnakeYAML under
  `io.github.woxlo1.deploymc.lib.*`, excludes `module-info.class` and `META-INF/versions/**`, and
  records relocation/exclusion inputs. `buildSrc` hosts `PluginJarVerifierTask`, `PluginJarSizeTask`,
  and `PluginJarFixturesTask`; the verifier is wired into `check` and rejects out-of-namespace
  classes, malformed multi-release entries, missing versioned bases, duplicate entries/classes,
  out-of-namespace service files/providers, and common-path bytecode above major 52. Verified with
  `gradlew spotlessApply build verifyJava8` (143 Java tests, 0 failures, Java 8 check passed),
  `gradlew :plugin:reportPluginJarSize` (4,268,456 bytes / 4.07 MiB), 12 fixture JARs (3 pass, 9
  intentional failures generated by `:plugin:generatePluginJarFixtures`), `git diff --check`, and
  `node tools/build/verify-all.cjs` (`PASS` for all six toolchains). The final JAR has 230 relocated
  SnakeYAML classes, 0 unrelocated Netty/YAML classes, 0 multi-release entries, 0 service files, and
  0 duplicate names. All 18 PR checks passed (16 required); post-merge CI, CodeQL, and Scorecard
  runs also passed. No real server, browser, conflicting-library classloader, or text-component
  check was performed.
- WP-1.9 (issue #49) merged in PR #149 at `3244680` and the issue is closed. `core/auth` now loads
  host-controlled `plugins/DeployMC/tokens.d/*.json` records with SHA-256 hashes, rejects invalid or
  duplicate records at startup, verifies bearer tokens with `MessageDigest.isEqual()`, enforces
  expiry, and provides a one-time creation API. `NettyTransportServer` authenticates every HTTP and
  WebSocket request before handling it, leaves only `/healthz` and `/readyz` public, returns
  localized RFC 9457 `401` responses with `WWW-Authenticate: Bearer`, and never logs Authorization
  values. With no authenticator supplied the gate denies access. `auth.mode: token` is the default;
  `cloudflare` and `local-onetime` refuse startup. Bukkit startup creates the authentication runtime
  with localized failure messages, and `/deploymc token create [label]` is console-only and prints
  the secret once. English and Japanese catalogs, the README admin-equivalent warning, the token
  record specification, and implemented-status markers in the API specifications were updated.
  Verified on 2026-11-19 through the ASCII junction with `gradlew :platform:bukkit:test` (51 tests),
  `gradlew spotlessApply`, `gradlew build verifyJava8` (159 Java tests, 0 failures, Java 8 check
  passed, JAR verifier passed at 4,297,968 bytes / 2,510 classes), spec lint/test (14 tests), i18n
  checks (0 errors, 0 warnings; 7 checker tests), `node tools/build/verify-all.cjs` (all six
  toolchains `PASS`), and `git diff --check`. The new route-enumeration test covers every OpenAPI
  method and path and the AsyncAPI `/api/v1/ws` bearer declaration. All 18 pull-request checks
  passed (16 required); the first Windows Java failure was a thread-termination timing assertion,
  fixed by `18eb9f7` before the passing rerun. Post-merge CI, CodeQL, and Scorecard runs passed, and
  issue #49 closed at 2026-11-20T07:17:29Z. No real server, in-game command, browser,
  conflicting-library classloader, or text-component check was performed.
- WP-1.8 (issue #48) merged in PR #151 at `839b789ae8483f83dcb4b430641b7f0eafccb303`; the issue
  closed as completed at 2026-11-20T08:42:28Z. It adds the official-API Paper harness, host-provisioned
  token smoke test against `/api/v1/server`, a conflicting Netty fixture plugin, and
  before/after-disable thread dumps. All PR checks passed after the Windows Java-path fix
  `9dd87ed`; post-merge CI [44704690836](https://github.com/woxlo1/DeployMC/actions/runs/44704690836),
  CodeQL [44704690767](https://github.com/woxlo1/DeployMC/actions/runs/44704690767), and Scorecard
  [44704690925](https://github.com/woxlo1/DeployMC/actions/runs/44704690925) passed. CI artifacts
  rendered passing Linux and Windows rows into the [support matrix](../compatibility/support-matrix.md).
  No support tier is claimed.
- WP-2.1 (issue #50) merged in PR #153 at `748bbc8adda99e1aae9eeaca600863b44ff2f2ab`; the issue
  closed as completed at 2026-11-20T10:06:27Z. It adds a pure `SandboxResolver`, resolver-only
  `SandboxPath`, host-controlled `SandboxPolicy`, Windows name rules on every host, default
  reparse-point rejection, root revalidation on each resolve, post-open file-key checks,
  protected/deny globs, and localized English/Japanese rejection codes. The deterministic corpus
  contains 2,736 reject payloads and 29 allowed paths, with seeded fuzz coverage and a scheduled
  Ubuntu/Windows fuzz workflow. On 2026-11-20,
  `python tests/security/sandbox/generate_corpus.py` reported `reject=2736 allow=29`;
  `.\gradlew.bat spotlessApply :core:test --tests '*Sandbox*' --console=plain
  --no-configuration-cache` completed 16 tests (15 passed, 1 skipped); and
  `$env:DEPLOYMC_JAVA_ROOT = "C:\Users\satos\AppData\Local\Temp\opencode\dmc-ascii";
  node tools/build/verify-all.cjs` reported `PASS` for all seven toolchains. The skipped test needs
  symlink privileges unavailable on this host. The explicit PR comment is at
  <https://github.com/woxlo1/DeployMC/pull/153#issuecomment-7036766443>. All PR checks passed at
  `9d52a85`; post-merge `main`
  CI [44716375506](https://github.com/woxlo1/DeployMC/actions/runs/44716375506),
  CodeQL [44716375542](https://github.com/woxlo1/DeployMC/actions/runs/44716375542), and Scorecard
  [44716375486](https://github.com/woxlo1/DeployMC/actions/runs/44716375486) passed. The feature
  branch was deleted locally and remotely. No running-server validation or file-API integration is
  claimed.
- WP-2.2 (issue #51) merged in PR #155 at `017c2abd1549e6c3aa8f947f6324df9da97ccb59`; the issue
  closed as completed at 2026-11-20T10:59:33Z. It adds `core.files`: sandboxed
  list/stat/read/range/download/create/mkdir/write/upload/move/delete with `sha256:` full-file
  revisions, same-directory temporary writes and a single atomic commit, revision and file-identity
  conflict detection, host-controlled limits, explicit recursive-delete confirmation, and
  fail-closed overwrite/move/delete behind `SnapshotHook`. English and Japanese diagnostic catalogs,
  stable error codes, and a normative file-operations specification were added. On 2026-11-20,
  `.\gradlew.bat spotlessApply :core:test --tests '*File*' --console=plain
  --no-configuration-cache` completed 26 tests (24 new WP-2.2 tests plus 2 existing matching tests)
  with no failures; `.\gradlew.bat build verifyJava8` ran 205 Java tests with 0 failures, 0 errors,
  and 1 skipped symlink test; `node tools/i18n/check`, `git diff --check`, and
  `node tools/build/verify-all.cjs` passed with all seven toolchains reporting `PASS`. PR comments
  recorded implementation, CI investigation, and post-merge evidence at
  <https://github.com/woxlo1/DeployMC/pull/155#issuecomment-7037691314>,
  <https://github.com/woxlo1/DeployMC/pull/155#issuecomment-7037772338>, and
  <https://github.com/woxlo1/DeployMC/pull/155#issuecomment-7054409687>. All required checks passed
  at PR head `595fde0`; post-merge `main` CI
  [44723836623](https://github.com/woxlo1/DeployMC/actions/runs/44723836623), CodeQL
  [44723836580](https://github.com/woxlo1/DeployMC/actions/runs/44723836580), and Scorecard
  [44723836649](https://github.com/woxlo1/DeployMC/actions/runs/44723836649) passed. The local and
  remote `feature/wp-2.2-file-operations` branches were deleted. No REST endpoint, transport
  handler, running server, or UI consumes the service; WP-2.3 later added the snapshot store.
- WP-2.3 first stage merged in PR #158 at `879bdc5acd2abea4af9a14dd3ea9bd2b79d374ef` on
  2026-11-21; issue #52 was later closed by the implementation stage. It adds the normative
  [`specification/snapshot/snapshot-store.md`](../../specification/snapshot/snapshot-store.md):
  `.deploymc/history/` layout, format 1, immutable uncompressed SHA-256 blobs, atomic JSON
  metadata/index writes, `snap_[0-9a-z]{26}` ids, restore-first reversibility, 50/90-day/2 GiB
  retention with the newest three protected, a 24 h GC grace period, verify-before-GC, conservative
  repair, and a single-instance `data.lock`. Superseded PR #157 was closed with an explanation; no
  force push was used. On 2026-11-21, `git diff --check` was clean, `npm run lint` passed in
  `tools/spec`, `npm test` in `tools/spec` ran 14 tests with 0 failures, and post-merge CI
  [44849766505](https://github.com/woxlo1/DeployMC/actions/runs/44849766505), CodeQL
  [44849766469](https://github.com/woxlo1/DeployMC/actions/runs/44849766469), and Scorecard
  [44849766325](https://github.com/woxlo1/DeployMC/actions/runs/44849766325) passed. PR comments
  are at <https://github.com/woxlo1/DeployMC/pull/158#issuecomment-7054994035> and
  <https://github.com/woxlo1/DeployMC/pull/158#issuecomment-7055098742>. The temporary spec branch
  was deleted locally and remotely. That stage added no store code.
- WP-2.3 implementation merged in PR #159 at `0425c814018091543929444042dcd6d885bd75d5` on
  2026-11-21; issue #52 closed as completed at 2026-11-21T02:11:54Z. It adds Java 8 `core.snapshot`:
  format-1 JSON records, immutable SHA-256 blobs under `objects/ab/`, snapshot and per-path indexes,
  root-validated `SnapshotHook.capture`, restore-first reversibility for files and deletion markers,
  retention, verify/repair, conservative GC, and a single-instance `data.lock`. `SnapshotRequest`
  carries actor, deployment id, and deterministic plugin metadata; `FileOperationsService` passes the
  canonical sandbox root to the store. On 2026-11-21, `.\gradlew.bat spotlessApply --console=plain
  --no-configuration-cache` and `node tools/build/verify-all.cjs` passed with all seven toolchains
  reporting `PASS`. The Java build ran 230 tests (0 failures, 0 errors, 1 skipped symlink test),
  including 25 snapshot-store tests. All PR checks passed at head `f0fd908`; post-merge `main`
  CI [44854531337](https://github.com/woxlo1/DeployMC/actions/runs/44854531337), CodeQL
  [44854531422](https://github.com/woxlo1/DeployMC/actions/runs/44854531422), and Scorecard
  [44854531350](https://github.com/woxlo1/DeployMC/actions/runs/44854531350) passed. PR comments are
  at <https://github.com/woxlo1/DeployMC/pull/159#issuecomment-7055673480> and
  <https://github.com/woxlo1/DeployMC/pull/159#issuecomment-7055770391>. The local and remote
  `feature/wp-2.3-snapshot-store` branches were deleted. At that stage no REST endpoint or transport
  handler consumed the store; WP-2.6 later added the snapshot REST adapters, still without a running
  server, UI, or in-game command.
- WP-2.4 first stage merged in PR #162 at `2a4e7f8d0d038a7e4175dc6912df460a1a1a5b22`; it adds the
  normative diff contract, ADR-0015, and `diff.*` error codes. The implementation stage adds Java 8
  `core.diff`: bounded Myers line/word diffs, hardened YAML/JSON semantic diffs with text fallback,
  metadata-only ZIP/JAR descriptor diffs, stable note codes, and inclusive 2 MiB boundary handling.
  On 2026-11-21, the 31 focused `DiffEngineTest` cases passed, `spotlessApply` passed, and
  `node tools/build/verify-all.cjs` reported `PASS` for all seven toolchains with 261 Java tests
  (0 failures, 0 errors, 1 skipped symlink test). The implementation merged in PR #163 at
  `80a3f0b` with issue #53 closed; all PR checks and post-merge CI, CodeQL, and Scorecard passed.
  At that stage no REST endpoint consumed the engine; the WP-2.6 snapshot diff route now does.
- WP-2.5 first stage merged in PR #165 at `6cd6015a141d8a108b7507a9f801b646679698cc`; it defines the
  content validation contract and ADR-0016. The Java 8 implementation merged in PR #166 at
  `9363e0c70c4666558959560fe8ca5fe58f80e920` with issue #54 closed. It adds `core.validation` with
  bounded YAML, JSON, TOML, and properties validators, strict UTF-8 decoding, stable codes and
  pointers, a deterministic registry, a fail-closed `core.files` gate, and a byte-preserving YAML
  scalar editor. On 2026-11-21, 27 focused validation tests passed, JUnit XML totals were 288 tests
  (0 failures, 0 errors, 1 skipped symlink test), and `node tools/build/verify-all.cjs` reported
  `PASS` for all seven toolchains. All required PR checks and post-merge CI, CodeQL, and Scorecard
  passed. D-008 was resolved by the owner on 2026-11-21 in favour of one
  `validation.limit-exceeded` shape for every structural budget. No REST endpoint or running server
  consumes the validators yet.
- WP-2.6 first stage merged the file/validation REST specification in PR #168 at `8970728`, with
  verification and post-merge evidence comments and successful CI, CodeQL, and Scorecard runs; the
  `spec/wp-2.6-file-endpoints` branch was deleted. The adapter stage adds `transport.FileApiHandler`,
  `transport.RequestJson`, RFC 9457 `errors[]` serialization, and Bukkit `FileApiRuntime` wiring
  behind the existing token gate. On 2026-11-21, focused transport (14 tests) and Bukkit (8 tests)
  runs passed, and `build verifyJava8` ran 311 tests with 0 failures, 0 errors, and 1 skipped
  symlink test; i18n and `git diff --check` also passed. A regression test caught and fixed the
  runtime rejecting schema-valid 2048 MiB snapshot and 4096 MiB upload budgets. No running-server
  smoke, E2E, in-game command, or UI check was performed. The adapter merged in PR #169 at `08fe424`
  with verification and post-merge evidence comments, passing CI, CodeQL, and Scorecard, and its
  branch was deleted.
- The WP-2.6 snapshot follow-up defines six authenticated routes in OpenAPI: list, metadata,
  content, bounded diff, reversible restore, and retention prune. It pins opaque ids, quoted ETags,
  inclusive-start/exclusive-end ranges, host-derived restore actors, path-scope notes, and stable
  snapshot/diff error mapping. `npm run lint` and `npm test` in `tools/spec` passed locally on
  2026-11-21. The contract merged in PR #170 at `bf82e26` with verification and post-merge evidence
  comments, passing CI, CodeQL, and Scorecard, and its branch was deleted. The evidence PR #171
  merged at `88a6541`; its branch was also deleted.
- The snapshot adapter stage adds `transport.SnapshotApiHandler` over `SandboxResolver`,
  `SnapshotStore`, and `core.diff`, wired through `FileApiRuntime`, `DeployMCPlugin`, and
  `DeployMCHttpHandler`. It adds a verified `SnapshotStore.readContent` method and a public
  `DiffJson.toSnapshotDiffJson` projection that matches the OpenAPI schema. `HttpRequest` now carries
  the authenticated `Identity` from the Netty channel, never from a client header. Review fixes pin
  absence under the store lock during restore, protect records younger than the minimum age from
  every prune path, clamp oversized `limit` values, honour `Accept-Language` q-values, cap diff input
  before blobs are read, and mark internal failures retryable. On 2026-11-22, focused transport
  (12 tests), snapshot-store (28 tests), gate identity (1 new case), and Bukkit routing/runtime
  assertions passed; the full build ran 328 tests with 0 failures, 0 errors, and 1 skipped symlink
  test. All seven toolchains reported `PASS` through `verify-all.cjs`, i18n reported 0 errors and 0
  warnings, and `git diff --check` was clean. No running-server smoke, full integration suite, E2E
  run, in-game command, or UI check was performed. It merged in PR #172 at `136ce00` with issue #55
  closed as completed. The verification comment is at
  <https://github.com/woxlo1/DeployMC/pull/172#issuecomment-7072665699> and the post-merge evidence
  comment is at <https://github.com/woxlo1/DeployMC/pull/172#issuecomment-7072756119>; post-merge CI,
  CodeQL, and Scorecard passed, and its local and remote feature branches were deleted.

## Recently added fixtures

Stage 1 of issue #115 adds the PART 35 coverage map at `tests/fixtures/README.md` and a source-built
test-only `DeployMCTestA` plugin with stable identity and 1.0.0/1.1.0 JARs. A targeted Gradle clean
build produced both JARs; descriptor/config ZIP entries and Java 8 class major 52 were inspected. No
harness, running server, full integration suite, E2E run, Web UI, or in-game command consumes the
fixtures yet. PR #174 squash-merged this stage at `bdcd64a6a329ce9c3c37a541ee850137d44b30d9` on
`2026-11-22T02:56:30Z`. The verification comment is at
<https://github.com/woxlo1/DeployMC/pull/174#issuecomment-7073079151> and the post-merge evidence
comment is at <https://github.com/woxlo1/DeployMC/pull/174#issuecomment-7073263008>.

Four follow-up PRs were squash-merged with explicit verification and evidence comments:

- PR #175 recorded the stage-1 evidence at `a5ca87345b213838f0aa7f39135390f1d4ac4d81` on
  `2026-11-22T03:12:22Z`; [verification](https://github.com/woxlo1/DeployMC/pull/175#issuecomment-7073361203)
  and [evidence](https://github.com/woxlo1/DeployMC/pull/175#issuecomment-7073504322).
- PR #176 added the source-built `DeployMCTestBrokenEnable` fixture at
  `7c2100e5663c68becc31110d1f4c645939241e60` on `2026-11-22T03:33:06Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/176#issuecomment-7073565824) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/176#issuecomment-7073646436).
- PR #177 added the source-built `DeployMCTestBrokenDescriptor` fixture at
  `250804358a3c99a8a623bc339423201ccfa7d09c` on `2026-11-22T03:44:09Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/177#issuecomment-7073702671) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/177#issuecomment-7073790173).
- PR #178 added the source-built `DeployMCTestSlowEnable` fixture at
  `a034352bed3b8a47d4daf5f15aaf896223ad10d0` on `2026-11-22T03:56:16Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/178#issuecomment-7073841525) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/178#issuecomment-7073916898).

Four more follow-up PRs were squash-merged with explicit verification and evidence comments:

- PR #179 recorded merged-stage evidence at `a8868d4bb5e0d9496e9bc2569cc2964da8d04e57` on
  `2026-11-22T04:07:25Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/179#issuecomment-7073956949) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/179#issuecomment-7074018596).
- PR #180 added the source-built `DeployMCTestDependency` fixture at
  `4bcf20f47e0fc886f9a1177ee0d11346d0ca6774` on `2026-11-22T04:16:51Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/180#issuecomment-7074056587) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/180#issuecomment-7074122174).
- PR #181 aligned the conflicting-library fixture identity at
  `fd92cd015cd5dcf80e0d1feaa9f5b3bf939a40a6` on `2026-11-22T04:38:11Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/181#issuecomment-7074199434) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/181#issuecomment-7074321603). The initial
  commit-message length failure and a temporary Maven Central 429 during CodeQL were resolved and
  recorded in [CI fix](https://github.com/woxlo1/DeployMC/pull/181#issuecomment-7074235950) and
  [retry](https://github.com/woxlo1/DeployMC/pull/181#issuecomment-7074255497) comments.
- PR #182 added the source-built `DeployMCTestLogNoise` fixture at
  `9b20b366ebf29f361d106d1fa056dd901f344b11` on `2026-11-22T04:50:09Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/182#issuecomment-7074362365) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/182#issuecomment-7074443419).
- PR #183 recorded merged-stage evidence for PRs #179-#182 at
  `9fac5f1a45a14a557717d34bbe749864a06c09aa` on `2026-11-22T05:06:04Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/183#issuecomment-7074479712),
  [commit-message fix](https://github.com/woxlo1/DeployMC/pull/183#issuecomment-7074521401), and
  [evidence](https://github.com/woxlo1/DeployMC/pull/183#issuecomment-7074588509).
- PR #184 added the source-built wrong-platform fixture at
  `4819195bea80322ae0086621a5f62f6622e2173c` on `2026-11-22T05:17:24Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/184#issuecomment-7074637223) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/184#issuecomment-7074691718).
- PR #185 added the versioned per-OS traversal corpus expectations at
  `3b85de8f9249e6049b2c2ea0b742c03600213184` on `2026-11-22T05:35:13Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/185#issuecomment-7074806104) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/185#issuecomment-7074871792). The PR CI
  corpus tests passed on Ubuntu and Windows; no scheduled fuzz run, server, or harness execution
  was performed locally.
- PR #186 recorded merged-stage evidence for PRs #183-#185 at
  `cfd47b6e365dcd74518d5c51093538fac7a17662` on `2026-11-22T05:55:58Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/186#issuecomment-7074948038),
  [commit-message fix](https://github.com/woxlo1/DeployMC/pull/186#issuecomment-7075001061), and
  [evidence](https://github.com/woxlo1/DeployMC/pull/186#issuecomment-7075066136). The initial
  `Commit messages` failure was caused by hash-prefixed body lines parsed as footers; removing the
  prefixes fixed it without changing the tree.
- PR #187 added deterministic JWT vectors and a localhost mock JWKS server at
  `ce4fdc7db3742c17f294813e53961eea98f02583` on `2026-11-22T06:13:36Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/187#issuecomment-7075173934) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/187#issuecomment-7075269244). Five Python tests
  passed locally and in PR CI on Ubuntu and Windows. A post-merge CodeQL autobuild hit a transient
  Maven Central 429; rerunning only the failed job produced a full pass. No product JWT verifier,
  server, or external JWKS endpoint was exercised.
- PR #189 added manifest-pinned hostile archive and YAML generators at
  `49f300af83b4ddee565bad4e57117963f5ac6aaa` on `2026-11-22T06:44:51Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/189#issuecomment-7075468913) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/189#issuecomment-7075543887). Four Python tests
  passed locally and in PR CI on Ubuntu and Windows. Generated binaries stay in ignored or temporary
  output. ZIP current-reader expectations are static source review; no product archive or YAML
  validator, server, harness, or integration consumer was exercised.
- PR #190 recorded docs-only catch-up evidence at
  `49a937516427c5dfae8986503a98aa1de4011f03` on `2026-11-22T09:42:04Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/190#issuecomment-7075562899) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/190#issuecomment-7077351053). All required checks
  and post-merge CI, CodeQL, and Scorecard runs passed.
- PR #191 added manifest-pinned log corpora at
  `2a253a1fbb228729e204bfbfb2bde486dd440e77` on `2026-11-22T09:57:14Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/191#issuecomment-7077440487) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/191#issuecomment-7077518318). Six Python tests
  passed locally and in PR CI on Ubuntu and Windows; full local toolchain verification passed.
  Generated log text stays in ignored or temporary output; no product console consumer, server, Web
  UI, or renderer was exercised.
- PR #192 recorded docs-only catch-up evidence at
  `211e57f54cd00e15fff187bccf29e24dca6399b4` on `2026-11-22T10:06:53Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/192#issuecomment-7077541582) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/192#issuecomment-7077623183). All required checks
  and post-merge CI, CodeQL, and Scorecard runs passed.
- PR #193 added manifest-pinned config corpora at
  `2b6d0f54cf69f32bfaa93b996914c434a53d0531` on `2026-11-22T10:26:30Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/193#issuecomment-7077762217) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/193#issuecomment-7077835172). Four Python tests
  and one Java test passed locally and in PR CI on Ubuntu and Windows; full local toolchain
  verification passed. `ConfigCorpusTest` uses the real `ConfigValidator` and `ConfigManager`, but no
  server, host configuration, network resource, or in-game command was exercised.
- PR #194 recorded docs-only catch-up evidence at
  `706adff74070bfdda38f9555a7bfac421cad5716` on `2026-11-22T10:37:40Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/194#issuecomment-7077872089) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/194#issuecomment-7077950671). All required checks
  and post-merge CI, CodeQL, and Scorecard runs passed.
- PR #195 added generated large directory trees at
  `3087abcaecadbebc197f0e0ef35c3a132b467493` on `2026-11-22T10:51:15Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/195#issuecomment-7078017502) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/195#issuecomment-7078102376). Four Python tests
  passed locally and in PR CI on Ubuntu and Windows; full local toolchain verification passed.
  Generated output stays in ignored or temporary directories; no listing API, benchmark, server, or
  UI was exercised.
- PR #196 recorded docs-only catch-up evidence at
  `289b9a4921378b799c9895963033b65112c35a8c` on `2026-11-22T11:01:31Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/196#issuecomment-7078138567) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/196#issuecomment-7078211932). All required checks
  passed. Post-merge workflows passed: CI
  [45015259954](https://github.com/woxlo1/DeployMC/actions/runs/45015259954), CodeQL
  [45015259957](https://github.com/woxlo1/DeployMC/actions/runs/45015259957), Scorecard
  [45015259900](https://github.com/woxlo1/DeployMC/actions/runs/45015259900).
- PR #197 added cross-implementation filter vectors at
  `9b7b5eecf33a63cc25f77de7316fe67eaa641df2` on `2026-11-22T11:14:35Z`;
  [verification](https://github.com/woxlo1/DeployMC/pull/197#issuecomment-7078276953) and
  [evidence](https://github.com/woxlo1/DeployMC/pull/197#issuecomment-7078352425). Seven Python tests
  passed locally and in PR CI on Ubuntu and Windows; full local toolchain verification passed.
  Post-merge workflows passed: CI
  [45016345367](https://github.com/woxlo1/DeployMC/actions/runs/45016345367), CodeQL
  [45016345462](https://github.com/woxlo1/DeployMC/actions/runs/45016345462), Scorecard
  [45016345537](https://github.com/woxlo1/DeployMC/actions/runs/45016345537). No product filter
  parser consumes the manifest and no cross-implementation parity is claimed.

All merged PART 35 follow-ups had passing pre-merge checks and passing post-merge CI, CodeQL, and
Scorecard runs; the local and remote branches were deleted after evidence was posted. All fixture
and data stages for issue #115 are merged with evidence, so the issue is complete.

## In flight

- This final evidence PR for issue #70 is open. It carries `Closes #70`; the issue closes when the PR
  merges. PR #260 implementation evidence, Japanese verification and post-merge comments, and passing
  PR checks and post-merge CI/CodeQL/Scorecard runs are recorded in the status pages. The
  `feature/wp48-embedding-size-budget-70` branch remains locally and remotely after the rebase merge,
  and `docs/wp48-final-evidence-70` is temporary for this evidence update. PR #259 merged at `0ba086f`
  and closed issue #69. No Dependabot PR was changed by this work.
- Issue #69 was closed by PR #259. The PR #258 body phrase "will close #69" had auto-closed the issue
  when PR #258 merged, so it was reopened so PR #259 owned the close; the
  `feature/wp47-accessibility-quality-69` branch was deleted by that rebase merge.
- No issue #121 PRs remain in flight. PR #215 was rebase-merged at `267d690`; Japanese verification
  and post-merge evidence comments are recorded. All required checks and post-merge CI/CodeQL/
  Scorecard passed, and issue #121 closed at `2026-11-24T07:55:44Z`. No dependency PR was merged or
  closed.
- No PART 36 implementation PRs remain in flight. PRs #203-#207 are merged with Japanese verification
  and post-merge evidence comments; all required checks and post-merge CI/CodeQL/Scorecard passed.
  PR #207 used a rebase merge because the owner requires multiple reviewable commits for large work.
  The `docs/issue-117-final-evidence` branch was temporary for that evidence update. Issue #117
  closed at `83b9107`.
- No PART 33 test PRs remain in flight. PRs #199-#201 merged at `0b83150`, `98b6b79`, and `5d279c6`
  with Japanese verification and post-merge evidence comments; all required checks and post-merge
  CI/CodeQL/Scorecard passed. Their temporary branches were deleted after evidence was posted. The
  `docs/issue-116-evidence-catchup` branch was temporary for the PART 33 final evidence update.
- No WP-2.6 implementation PRs remain in flight. Snapshot routes stay behind the bearer-token gate
  with no bypass; WP-3.4 RBAC now evaluates each token through its owner and scopes, with no implicit
  admin equivalence.
- No WP-2.1-WP-2.5 branches remain, and WP-2.6, all earlier PART 35 feature/evidence branches,
  `test/jwt-vectors-mock-jwks`, `test/hostile-input-fixtures`, `docs/issue-115-evidence-catchup-189`,
  `test/log-corpora-fixtures`, `docs/issue-115-evidence-catchup-191`,
  `test/config-corpora-fixtures`, `docs/issue-115-evidence-catchup-193`,
  `test/large-tree-fixtures`, `docs/issue-115-evidence-catchup-195`, and
  `test/filter-vector-fixtures` were deleted after evidence was posted. The
  `docs/issue-115-evidence-catchup-197` branch was temporary for that final evidence update. The
  `feature/cloudflare-57-wiring` branch was retained until PR #226 merged. The
  `docs/cloudflare-57-evidence` branch was temporary for that final evidence update. The
  `spec/token-58-contract`, `feature/token-58-core`, and `feature/token-58-host` branches were
  retained until their PRs merged. The `docs/token-58-evidence` branch was temporary for the WP-3.3
  final evidence update. The `feature/rbac-59-engine` branch was retained until PR #233 merged;
  `feature/rbac-59-final-evidence` was temporary for that final evidence update.
  `spec/audit-60-contract` and `feature/audit-60-core` remain after PRs #235 and #236;
  `feature/audit-60-transport`, `security/secure-random-tests`, and `feature/audit-60-host` were
  deleted after their merges. `docs/audit-60-final-evidence` was temporary for the WP-3.5 final
  evidence update. `spec/web-protections-61-contract` and `feature/web-protections-61-enforcement`
  were retained until PRs #241 and #242 merged. `docs/web-protections-61-evidence` was temporary for
  the WP-3.6 final evidence update. `spec/security-docs-62-contract` was retained until PR #244
  merged; `docs/security-docs-62-evidence` was temporary for the WP-3.7 final evidence update.
  `feature/web-ui-shell-63-impl` was retained until PR #246 merged;
  `feature/wp41-web-shell-evidence-63` was temporary for the WP-4.1 final evidence update.
  `feature/wp42-api-client-64-impl` was retained until PR #248 merged;
  `docs/wp42-final-evidence-64` was temporary for the WP-4.2 final evidence update.
  `feature/wp43-file-explorer-65` was deleted when PR #250 merged;
  `docs/wp43-final-evidence-65` was temporary for the WP-4.3 final evidence update.
  `feature/wp44-editor-66` remains locally and remotely after PR #252 merged;
  `feature/wp44-evidence-66` was temporary for the WP-4.4 final evidence update.
  `feature/wp45-history-diff-67` remains locally and remotely after PR #254 merged;
  `evidence/wp45-history-diff-67` was temporary for the WP-4.5 final evidence update.
  `feature/wp46-localization-ui-68` remains locally and remotely after PR #256 merged;
  `evidence/wp46-localization-68` was temporary for the WP-4.6 final evidence update.
  `feature/wp47-accessibility-quality-69` was deleted when PR #258 merged;
  `docs/wp47-final-evidence-69` was temporary for the WP-4.7 final evidence update.
  `feature/wp48-embedding-size-budget-70` remains locally and remotely after PR #260 merged;
  `docs/wp48-final-evidence-70` was temporary for the WP-4.8 final evidence update. WP-4.9
  contract, suite, and evidence branches remain from PRs #262-#264.
  `docs/wp51-jar-validation-contract-72` and `feature/wp51-jar-validation-core-72` remain locally and
  remotely after PRs #266 and #267 merged; `docs/wp51-final-evidence-72` was temporary for the WP-5.1
  final evidence update. `spec/wp52-deployment-model-73` and `feat/wp52-deployment-model-73` remain
  locally and remotely after PRs #269 and #270 merged; `docs/wp52-final-evidence-73` is temporary for
  this WP-5.2 final evidence update. Evidence is recorded in the status pages and pull-request
  comments.
- 17 open Dependabot PRs (#23-#39) have been triaged individually; no PR was merged, closed, rebased,
  or approved. Do not merge them in bulk. Owner decision D-009 records the pending dispositions.
- Open issues: 47 immediately before this final evidence PR merges on 2026-12-01; issue #74 closes on
  merge, leaving 46. Milestones `0.1.0` through `0.10.0` exist.

## Blocked

- WP-5.3 is complete, and the next implementation item is WP-5.4 multi-file deployments (issue #75),
  subject to the owner-directed issue order. WP-3.2 through WP-3.7, WP-4.1 through WP-4.9, WP-5.1,
  WP-5.2, and WP-5.3 are complete. D-002 must still be resolved before real Cloudflare Access
  verification or plan-specific guide claims, and release gates #127-#130 block any truthful release
  tag or GitHub Release. Stored token scopes are enforced as a narrowing filter by WP-3.4 RBAC,
  WP-3.5 records privileged mutations and denials without an off-host anchor, WP-3.6 enforces
  transport protections without a running-server consumer, WP-3.7 documents deployment checks that
  have not been run, WP-4.1 renders a shell that no browser has locally exercised, WP-4.2 provides
  client/state modules that no product event publisher consumes, WP-4.3 exercises the file explorer
  only with jsdom/fetch mocks, WP-4.4 exercises the editor only with jsdom, fetch mocks, and fake
  sockets/workers, WP-4.5 exercises the history and diff UI only with jsdom and fetch mocks, WP-4.6
  exercises localization only with jsdom/fetch mocks and test-only pseudo/RTL catalogs, WP-4.7
  exercises accessibility only with jsdom, axe-core, and deterministic token checks with every
  manual row `NOT RUN`, WP-4.8 verifies embedding and budgets only from local deterministic
  artifacts, WP-4.9 E2E evidence is CI-only, and WP-5.1 exercises JAR validation only from
  server-free tests and regenerated fixtures with no deployment, REST, Web, or running-server
  consumer. WP-5.2 exercises the deployment model only from server-free tests; it has no execution
  engine, REST/Web consumer, platform host, or running-server consumer. WP-5.3 has real Paper CI
  evidence for the staging boundary, but no product host apply path, restart command, REST/Web
  consumer, CLI, or in-game command, and non-Paper rows remain `NOT RUN`.
- Owner decisions D-001 through D-007 in [decisions pending](decisions-pending.md) affect later
  compatibility, Cloudflare, distribution, and community work. D-009 preserves the Dependabot PR
  branches #23-#39.

## Exact next steps

1. Merge this final evidence PR, wait for the required post-merge workflows, post the Japanese
   post-merge evidence comment, and confirm issue #74 is closed as completed.
2. Start WP-5.4 multi-file deployments (issue #75) only in the owner-directed order. Do not claim real
   Cloudflare compatibility until D-002 is resolved, and do not tag or publish a release until gates
   #127-#130 are satisfied. Later work may be prepared in parallel but must not merge ahead of an
   earlier open issue without owner approval.
3. Update project status, implementation status, this handoff, and AGENTS.md at the end of each
   session when repository state changes.

## Gotchas

- On this Windows host, the repository path contains non-ASCII characters. Use the ASCII junction
  for Gradle and set `CARGO_TARGET_DIR` to an ASCII path for Cargo; see [environment](environment.md).
  The one-command `node tools/build/verify-all.cjs` handles both. If Spotless reports that a target
  is outside the project dir, stop Gradle and delete the generated `core/build/spotless/spotlessJava`
  and `spotlessMisc` caches created under the previous junction.
- `gh milestone list` is not supported; query `gh api repos/woxlo1/DeployMC/milestones`.
- Split large work into several reviewable Conventional Commits instead of one large commit, and use
  rebase merge so those commits remain on `main`. PR #207 needed a message-only rewrite because
  `Refs #117` and `Co-authored-by` lacked a blank line between footers.
- Conventional Commit body and footer lines must be at most 120 characters; PR #139 needed an amend
  because `Refs #45` was parsed as a footer on an over-long line.
- `gh` commands with `--jq` need careful quoting in PowerShell; prefer `--json` plus
  `ConvertFrom-Json` when a filter fails.
- Paper 26.3 requires Java 25 at runtime. Build with JDK 21 and run only the Paper process with
  Java 25. The server's console has no `disable <plugin>` command; the compatibility fixture
  registers `fixture-disable-deploymc`, which calls the Bukkit API for the harness.
- In Git Bash, prepending a Windows-style `C:\...` path to `PATH` does not make `java` resolve to
  that executable; the first Windows compatibility job silently used Java 21. Pass the native path
  with `--java` and normalize it with `cygpath -w` when `RUNNER_OS=Windows`.
- PowerShell splits a bare `-Pdeploymc.verifyJarFile=...` Gradle argument. Use
  `--project-prop=deploymc.verifyJarFile=...` before the task name when running
  `:plugin:verifyPluginJarFixture`.
- Discussions had zero threads on 2026-11-21. The owner asked for genuine design discussion, not
  activity for its own sake; do not create custom categories, a pinned post, or fake threads.
- The license decision is closed: Apache-2.0, ADR-0013. Do not reopen it without owner approval.
- Never claim originality from the naming check; exact-name GitHub repositories exist.
## Current handoff: WP-7.4 complete

PR #341 is rebase-merged at `e1ea725`. The final evidence records successful local TypeScript checks and the cancelled macOS post-merge job accurately. Next work must follow the issue order after owner direction; do not publish the SDK while D-003 is open.
