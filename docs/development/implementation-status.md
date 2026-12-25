# Implementation Status

Last updated: 2026-12-05 (Phase 0 WP-0.6/WP-0.2, Phase 1 WP-1.1-WP-1.9, Phase 2 WP-2.1-WP-2.5,
all merged WP-2.6 specification and adapter stages; issues #47-#55 closed. PR #168 merged the
file/validation contract at `8970728`, PR #169 merged its adapters at `08fe424`, PR #170 merged the
snapshot-route contract at `bf82e26`, PR #171 merged its evidence at `88a6541`, and PR #172 merged
the authenticated snapshot adapters at `136ce00`. PART 35 stage 1 merged in PR #174 at `bdcd64a`,
the broken-enable fixture in PR #176 at `7c2100e`, the broken-descriptor fixture in PR #177 at
`2508043`, the slow-enable fixture in PR #178 at `a03435`, the dependency fixture in PR #180 at
`4bcf20f`, the conflicting-library alignment in PR #181 at `fd92cd0`, and the log-noise fixture in
PR #182 at `9b20b36`. PR #183 recorded catch-up evidence at `9fac5f1`, PR #184 added the
source-built wrong-platform fixture at `4819195`, PR #185 added the versioned traversal-corpus
manifest at `3b85de8`, PR #186 recorded catch-up evidence at `cfd47b6`, PR #187 added JWT vectors
with a localhost mock JWKS server at `ce4fdc7`, PR #189 added hostile archive and YAML generators
at `49f300a`, PR #190 recorded catch-up evidence at `49a9375`, PR #191 added log corpora at
`2a253a1`, PR #192 recorded catch-up evidence at `211e57f`, PR #193 added config corpora at
`2b6d0f5`, PR #194 recorded catch-up evidence at `706adff`, PR #195 added generated large trees at
`3087abc`, PR #196 recorded catch-up evidence at `289b9a4`, and PR #197 added cross-implementation
filter vectors at `9b7b5ee`, all with passing post-merge `main` workflows. All PART 35 fixture/data
stages are merged with evidence; issue #115 is complete. PART 33 algorithm regression suites
merged in PR #199 at `0b83150`, PR #200 at `98b6b79`, and PR #201 at `5d279c6`, adding 60
dedicated tests; issue #116 records the final evidence. PART 36 observability baseline stages merged
in PR #203 at `072feda`, PR #204 at `2f3abfc`, PR #205 at `7555c3d`, PR #206 at `d42f5d2`, and PR
#207 at `b882f95`, all with passing post-merge `main` workflows. Consolidated evidence is recorded
here; issue #117 closed at `83b9107`. PART 40.3 early risk-reduction spikes merged in PR #210 at
`a998f7e` with a reproducible Windows replacement probe; issue #118 closed at
`2026-11-23T11:04:06Z`. PART 41 quality reporting merged in PR #211 at `e0f6ddb`; issue #119 closed
at `2026-11-23T11:25:53Z`. PART 39 specification change control merged in PR #212 at `d068990`;
issue #120 closed at `2026-11-23T11:43:16Z`. PART 40.4 dependency policy merged in PR #213 at
`671a702`; issue #123 closed at `2026-11-24T07:29:03Z`. PART 40.5 individual Dependabot triage is
recorded in `docs/development/dependabot-triage.md`; PR #215 merged its final evidence at `267d690`
with passing post-merge CI/CodeQL/Scorecard, and issue #121 closed at
`2026-11-24T07:55:44Z`. WP-3.1 merged in [PR #222](https://github.com/woxlo1/DeployMC/pull/222) as
two Conventional Commits (`41b6fee`, `1ba834b`) with passing required checks and post-merge CI,
CodeQL, and Scorecard; issue #56 closed through its final evidence PR. WP-3.2 merged its core
verifier in [PR #224](https://github.com/woxlo1/DeployMC/pull/224) at `d4a1576` and its host,
transport, doctor, configuration, Web, and CI wiring in
[PR #226](https://github.com/woxlo1/DeployMC/pull/226) at `d075646`, with passing required checks
and post-merge CI, CodeQL, and Scorecard; its final evidence PR closed issue #57. WP-3.3 merged its
normative contract in [PR #228](https://github.com/woxlo1/DeployMC/pull/228) at `72bddd2`, its core
lifecycle implementation in [PR #229](https://github.com/woxlo1/DeployMC/pull/229) at `8056492`, and
its host and console wiring in [PR #230](https://github.com/woxlo1/DeployMC/pull/230) at `49c544e`,
with passing required checks and post-merge CI, CodeQL, and Scorecard; its final evidence PR closed
issue #58. WP-3.4 merged its normative contract in
[PR #232](https://github.com/woxlo1/DeployMC/pull/232) at `4bd654b`, its RBAC implementation in
[PR #233](https://github.com/woxlo1/DeployMC/pull/233) at `ca1d070`, and its final evidence PR closed
issue #59. WP-3.5 merged its contract in [PR #235](https://github.com/woxlo1/DeployMC/pull/235) at
`f4f89a8`, its core implementation in [PR #236](https://github.com/woxlo1/DeployMC/pull/236) at
`d6fd2b8`, its transport implementation in [PR #237](https://github.com/woxlo1/DeployMC/pull/237) at
`e6538f7`, its SecureRandom fixture fix in [PR #238](https://github.com/woxlo1/DeployMC/pull/238) at
`f085782`, and its host wiring in [PR #239](https://github.com/woxlo1/DeployMC/pull/239) at
`f500486`; issue #60 closed through its final evidence PR. WP-3.6 merged its normative contract in
[PR #241](https://github.com/woxlo1/DeployMC/pull/241) at `1cffb46` and its product enforcement in
[PR #242](https://github.com/woxlo1/DeployMC/pull/242) at `d36db83`; its final evidence PR closed
issue #61. WP-3.7 merged its security documentation in
[PR #244](https://github.com/woxlo1/DeployMC/pull/244) at `0c6d70b` with five Conventional Commits;
its final evidence PR closed issue #62. WP-4.1 added the Web UI shell in
[PR #246](https://github.com/woxlo1/DeployMC/pull/246), rebase-merged at `1b16590` with three
Conventional Commits preserved on `main`; its final evidence PR closed issue #63. WP-4.2 added the
API client and state in [PR #248](https://github.com/woxlo1/DeployMC/pull/248), rebase-merged at
`eda9ceb` with six Conventional Commits preserved on `main`; its final evidence PR closed issue #64.
WP-4.3 added the file explorer in [PR #250](https://github.com/woxlo1/DeployMC/pull/250),
rebase-merged at `8b99a23` with five Conventional Commits preserved on `main`; its final evidence PR
closed issue #65. WP-4.4 added the editor in [PR #252](https://github.com/woxlo1/DeployMC/pull/252),
rebase-merged at `8b8117b` with eight Conventional Commits preserved on `main`; its final evidence PR
closed issue #66. WP-4.5 added the history and diff UI in
[PR #254](https://github.com/woxlo1/DeployMC/pull/254), rebase-merged at `08284b5` with three
Conventional Commits preserved on `main`; its final evidence PR closed issue #67. WP-4.6 added UI
localization in [PR #256](https://github.com/woxlo1/DeployMC/pull/256), rebase-merged at `8325797`
with four Conventional Commits preserved on `main`; its final evidence PR closed issue #68. WP-4.7
added accessibility and quality in [PR #258](https://github.com/woxlo1/DeployMC/pull/258),
rebase-merged at `272989e` with eight Conventional Commits preserved on `main`; its final evidence PR
closed issue #69. WP-4.8 added deterministic Web embedding and size budgets in
[PR #260](https://github.com/woxlo1/DeployMC/pull/260), rebase-merged at `aa906a2` with seven
Conventional Commits preserved on `main`; its final evidence PR closed issue #70. WP-4.9 merged its
automation contract in [PR #262](https://github.com/woxlo1/DeployMC/pull/262) at `3ef916d`, its
harness and Playwright suite in [PR #263](https://github.com/woxlo1/DeployMC/pull/263) at `c3ecaf9`,
and its CI wiring and asset generator in
[PR #264](https://github.com/woxlo1/DeployMC/pull/264) at `9e1e8e9`; its final evidence PR closed
issue #71. WP-5.1 merged its normative JAR validation contract in
[PR #266](https://github.com/woxlo1/DeployMC/pull/266) at `a5472ef` with two Conventional Commits
and its Java 8 `core.jar` implementation in
[PR #267](https://github.com/woxlo1/DeployMC/pull/267) at `1f8a564` with seven Conventional Commits
preserved by rebase merge; issue #72 is closed. WP-5.2 merged its normative deployment contract in
[PR #269](https://github.com/woxlo1/DeployMC/pull/269) at `dda88f2` with two Conventional Commits and
its Java 8 core implementation in [PR #270](https://github.com/woxlo1/DeployMC/pull/270) at
`63b9301` with five Conventional Commits preserved by rebase merge; this final evidence PR closes
issue #73.

This page states what exists in the repository and what does not. It is deliberately blunt:
no feature is listed as working unless it was built and exercised. The [roadmap](../../ROADMAP.md)
describes intended phase order; the [master specification](DeployMC_Complete_Master_Development_Specification.md)
is the normative design.

## WP-3.1 auth framework (issue #56)

WP-3.1 completes the request-boundary authentication framework without adding a thread-local identity.
`core.auth` now provides an immutable `AuthenticationRequest`, a final `Authenticator` contract,
a fail-closed `AuthenticationFilter`, an explicit immutable `AuthContext`, bounded `Identity` claims,
and a detail-free `AuthorizationDeniedException` signal. `TokenAuthenticator` consumes the request
boundary instead of a bare header. The transport routes every request except `/healthz` and `/readyz`
through the filter, carries the `AuthContext` into HTTP handlers and WebSocket sessions, and maps
authentication failures to 401 and authorization denials to a uniform 403 `rbac.denied` Problem
Details response. No permission, path, identity, claim, or credential detail is included in that
response. RBAC itself remains a WP-3.4 gap; `AuthorizationDeniedException` only provides the uniform
403 signal.

Implementation PR [#222](https://github.com/woxlo1/DeployMC/pull/222) was rebase-merged at
`2026-11-24T10:19:27Z`. Both Conventional Commits remain individually on `main`:
`41b6fee feat(auth): add request-level authentication framework` and
`1ba834b feat(transport): wire explicit auth context and uniform failures`. All 18 required pull-request
checks passed, along with CodeQL. Japanese verification and post-merge evidence were recorded in
[comment 7128612929](https://github.com/woxlo1/DeployMC/pull/222#issuecomment-7128612929) and
[comment 7128703146](https://github.com/woxlo1/DeployMC/pull/222#issuecomment-7128703146).
Post-merge `main` runs passed at `1ba834b`: CI
[45373691900](https://github.com/woxlo1/DeployMC/actions/runs/45373691900), CodeQL
[45373691771](https://github.com/woxlo1/DeployMC/actions/runs/45373691771), and Scorecard
[45373691760](https://github.com/woxlo1/DeployMC/actions/runs/45373691760).

| Command | Result |
|---|---|
| `git fetch origin main` | Success; base unchanged before merge |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Success, no output |
| `node tools/build/verify-all.cjs` | `PASS web`, `PASS java`, `PASS cli`, `PASS python`, `PASS spec`, `PASS i18n`, `PASS compat`; exit 0 |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL in 1s` |
| `git diff --check` | Success, no output |

The merged tree's JUnit XML reports 495 Java tests, 0 failures, 0 errors, and 1 skipped symlink test;
the prior 473-test baseline therefore rose by 22 net tests. Verified boundaries are the filter's
missing-authenticator and exception paths, request validation, bounded claims and attributes, async-safe
context carrying, 401 mapping, uniform 403 mapping, and EN/JA `rbac.denied` strings. Evidence is
server-free unit and embedded-socket testing only. No running Minecraft server, Bukkit mock, browser,
E2E run, full integration suite, or in-game command exercised these paths, and no RBAC engine was
claimed at that stage. WP-3.2 later added the Cloudflare verifier recorded below.

## WP-3.2 Cloudflare Access JWT verifier (issue #57)

WP-3.2 adds a bounded, fail-closed Cloudflare Access verifier and wires it into the host.
`core.auth.cloudflare` accepts only RS256 assertions with a `kid`, resolves the matching key through a
bounded JWKS client, validates `iss`, `aud`, `exp`, `nbf`, and `iat` with bounded clock skew, and
accepts both user and service-token audience claims. Only `Cf-Access-Jwt-Assertion` is read;
`Cf-Access-Authenticated-User-Email` is never an identity source. Diagnostics expose only closed
rejection codes and counts, never token contents, raw headers, or identity claims.

`HttpJwksClient` permits HTTPS only, except loopback HTTP for local fixtures, and follows no redirects.
It bounds body size, ETag length, and timeout; honors `Cache-Control max-age`; revalidates with
`If-None-Match`; enforces a minimum refresh interval; and allows stale-while-error only within the
configured maximum staleness. JWKS unavailability fails closed as `auth.jwks-unavailable`. The
verifier is built at startup from `auth.cloudflare`: the JWKS endpoint is derived from
`auth.cloudflare.team-domain`, and clock skew, cache, and max-stale settings are restart-only.
`require-shared-secret-header` remains reserved and now rejects non-empty values in both the JSON
schema and the product loader. `auth.mode: cloudflare` starts the verifier and refuses in-game token
provisioning through the existing `COMMAND_TOKEN_UNAVAILABLE` result.

Transport maps `NOT_YET_VALID` to a localized 401 `auth.not-yet-valid` with `retryable: false` and
JWKS unavailability to a localized 503 `auth.jwks-unavailable` with `retryable: true` and
`Retry-After: 5`. The 14th doctor check, `auth.jwt`, aggregates closed rejection counters into five
categories and puts counts only in localized `detail`; it has no evidence keys, passes when
diagnostics exist with zero rejections, warns on any rejection or missing diagnostics, and is
`implemented: false` without a snapshot. The Web parser and OpenAPI now require 14 checks, and
`auth.mode` passes for both `token` and `cloudflare`.

The core verifier merged in [PR #224](https://github.com/woxlo1/DeployMC/pull/224) at `d4a1576` on
2026-11-24T11:16:01Z; the host, transport, doctor, configuration, Web, and CI wiring merged in
[PR #226](https://github.com/woxlo1/DeployMC/pull/226) at `d075646` on 2026-11-25T05:03:37Z. Both
PRs were rebase-merged so their Conventional Commits remain individually on `main`. Japanese
verification and post-merge evidence are in
[comment 7129805112](https://github.com/woxlo1/DeployMC/pull/224#issuecomment-7129805112),
[comment 7152862204](https://github.com/woxlo1/DeployMC/pull/224#issuecomment-7152862204),
[comment 7153406425](https://github.com/woxlo1/DeployMC/pull/226#issuecomment-7153406425), and
[comment 7153474449](https://github.com/woxlo1/DeployMC/pull/226#issuecomment-7153474449).
All required pull-request checks passed: 18/18 for PR #226. Post-merge `main` runs passed at
`d4a1576`: CI [45382604464](https://github.com/woxlo1/DeployMC/actions/runs/45382604464), CodeQL
[45382604197](https://github.com/woxlo1/DeployMC/actions/runs/45382604197), and Scorecard
[45382604232](https://github.com/woxlo1/DeployMC/actions/runs/45382604232). At `d075646`: CI
[45550945517](https://github.com/woxlo1/DeployMC/actions/runs/45550945517), CodeQL
[45550945474](https://github.com/woxlo1/DeployMC/actions/runs/45550945474), and Scorecard
[45550945589](https://github.com/woxlo1/DeployMC/actions/runs/45550945589).

| Command | Result |
|---|---|
| `git fetch origin main` | Success; base unchanged before each merge |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Success, no output |
| `node tools/build/verify-all.cjs` | `PASS web`, `PASS java`, `PASS cli`, `PASS python`, `PASS spec`, `PASS i18n`, `PASS compat`; exit 0 |
| `.\gradlew.bat build verifyJava8 --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL`; Java 8 bytecode check and plugin JAR verification passed |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL` |
| `git diff --check` | Success, no output |

The merged tree's JUnit XML reports 516 Java tests, 0 failures, 0 errors, and 1 skipped symlink test;
the 495-test WP-3.1 baseline therefore rose by 21 net tests. All 11 committed JWT vectors pass through
the product `CloudflareJwtVerifierTest`, including rotation, ETag revalidation, stale-while-error,
JWKS unavailability, and forwarded-header rejection. Evidence is server-free unit, embedded-socket,
and localhost-mock-JWKS only. No running Minecraft server, Bukkit mock, browser, E2E run, full
integration suite, or in-game command exercised these paths. Real Cloudflare compatibility and
plan-specific guidance remain unclaimed until D-002 is resolved. RBAC is unchanged: Cloudflare JWT
identities are not admin-equivalent, so the authenticated REST doctor route remains host-only.

## WP-3.3 full API tokens and one-time-token modes (issue #58)

WP-3.3 completes the token lifecycle and the separate `local-onetime` mode. The normative contract
in `specification/security/token-records.md` records the SHA-256-over-full-token choice, the
`dmc_` 256-bit Base64URL format, optional `scopes`, `revokedAt`, and `lastUsedAt` fields, the
failure ordering, and closed console output that never prints a digest or raw exception. Scopes are
stored and propagated as `token.scopes` in declaration order, omitted when empty. The WP-3.3 contract
intentionally did not enforce them until WP-3.4 RBAC; WP-3.4 now narrows token scopes against the
token owner's effective permissions, and no token is implicitly admin-equivalent.

`core.auth` now persists immutable token records with structural scope validation, revocation
checked before expiry, last-used persistence with retryable `internal.error` on failure, and
fail-closed metadata writes using a temporary file, target re-read/byte comparison, and atomic
replace. New records use a hard link so a filename collision fails closed. Transport maps the
closed `auth.revoked` and internal failures to localized Problem Details and stable metric labels.

`local-onetime` creates one 256-bit in-memory token, prints it once to the console, and holds no
token store. A missing credential does not consume an attempt; a wrong or malformed credential does.
The burned state wins over later credentials and returns the closed `auth.one-time-consumed` code.
The mode is loopback-only unless `bind.allow-non-loopback: true` is explicitly set, which produces a
localized startup warning. There is no fallback between auth modes. The 14th doctor check treats
`local-onetime` as implemented and PASS. Console commands support
`token create [label] [--ttl-days N] [--scopes a,b]`, `token revoke <id>`, and `token list`, with TTL
clamping, scope validation, tab completion, and fixed failure messages. Host token provisioning is
refused in `local-onetime` mode.

The contract merged in [PR #228](https://github.com/woxlo1/DeployMC/pull/228) at `72bddd2` on
2026-11-25T05:48:26Z; the core implementation merged in
[PR #229](https://github.com/woxlo1/DeployMC/pull/229) at `8056492` on 2026-11-25T06:09:48Z; the
host and console wiring was rebase-merged in
[PR #230](https://github.com/woxlo1/DeployMC/pull/230) at `49c544e` on 2026-11-25T06:46:37Z. All
three PRs were rebase-merged so their Conventional Commits remain individually on `main`. Japanese
verification and post-merge evidence are recorded in
[comment 7154152926](https://github.com/woxlo1/DeployMC/pull/228#issuecomment-7154152926),
[comment 7154220471](https://github.com/woxlo1/DeployMC/pull/228#issuecomment-7154220471),
[comment 7154500726](https://github.com/woxlo1/DeployMC/pull/229#issuecomment-7154500726),
[comment 7154588415](https://github.com/woxlo1/DeployMC/pull/229#issuecomment-7154588415),
[comment 7155139976](https://github.com/woxlo1/DeployMC/pull/230#issuecomment-7155139976), and
[comment 7155206157](https://github.com/woxlo1/DeployMC/pull/230#issuecomment-7155206157).
All 18 required pull-request checks passed for each stage. Post-merge `main` runs passed at
`72bddd2`: CI [45556112732](https://github.com/woxlo1/DeployMC/actions/runs/45556112732), CodeQL
[45556112699](https://github.com/woxlo1/DeployMC/actions/runs/45556112699), and Scorecard
[45556112758](https://github.com/woxlo1/DeployMC/actions/runs/45556112758). At `8056492`: CI
[45558568411](https://github.com/woxlo1/DeployMC/actions/runs/45558568411), CodeQL
[45558568270](https://github.com/woxlo1/DeployMC/actions/runs/45558568270), and Scorecard
[45558568259](https://github.com/woxlo1/DeployMC/actions/runs/45558568259). At `49c544e`: CI
[45563118640](https://github.com/woxlo1/DeployMC/actions/runs/45563118640), CodeQL
[45563118631](https://github.com/woxlo1/DeployMC/actions/runs/45563118631), and Scorecard
[45563118649](https://github.com/woxlo1/DeployMC/actions/runs/45563118649).

| Command | Result |
|---|---|
| `git fetch origin main` | Success; base unchanged immediately before each merge |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Success, no output |
| `node tools/build/verify-all.cjs` | `PASS web`, `PASS java`, `PASS cli`, `PASS python`, `PASS spec`, `PASS i18n`, `PASS compat`; exit 0 |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL`, 75 actionable tasks up-to-date |
| `git diff --check` | Success, no output |
| `npm run lint` and `npm test` in `tools/spec` | Success; 19 specification tests, 0 failed |

The merged tree's JUnit XML reports 544 Java tests, 0 failures, 0 errors, and 1 skipped symlink test;
the 516-test WP-3.2 baseline therefore rose by 28 net tests. Evidence is server-free unit,
embedded-socket, and server-free command-output testing only. No running Minecraft server, Bukkit
mock, browser, E2E run, full integration suite, or in-game command exercised these paths. Scope
enforcement and RBAC were delivered in WP-3.4; D-001 and D-002 are unchanged.

## WP-3.4 RBAC engine (issue #59)

WP-3.4 adds a fail-closed RBAC engine and enforces it across the authenticated REST surface,
WebSocket event delivery, doctor, metrics, and console token provisioning. The normative contract in
`specification/security/rbac.md` defines a closed 23-permission registry, role grants with path
scopes, token scopes that only narrow the owner's effective permissions, a reserved `local-onetime`
identity, deny-all on invalid reload, and WebSocket close code `4403` with
`rbac.permission-revoked` on permission loss. `/healthz` and `/readyz` remain the only
unauthenticated endpoints, and no bypass flag exists.

`core.rbac` provides immutable policy snapshots, a deterministic evaluator, stable decision reasons,
redacted explanations, and an atomically swappable policy manager. Requested file paths are always
resolved through the host-controlled `SandboxResolver` before path-scope evaluation. Tokens persist
an optional owner; unknown or absent owners fall back to `default-role`, and token scopes never
grant more than the owner already has. `local-onetime` is an ordinary RBAC identity and is no longer
admin-equivalent.

Transport applies a centralized route gate after authentication and before dispatch. The
authenticated `/api/v1/me` route returns only the caller's own identity kind, opaque id, sorted
roles, and canonical effective permissions, with optional redacted `explain`. Doctor and metrics use
`server.read`; files, validation, and snapshots use their bounded operation permissions; WebSocket
delivery requires `console.read` on every text frame. Stable reason codes map to `rbac.denied`,
`rbac.token-scope-exceeded`, and `rbac.path-denied` Problem Details. Console `token create` accepts
`--owner`, and reload installs a new policy snapshot or explicitly denies all on failure. The doctor
report gained a redacted 15th `rbac` check; the Web panel accepts and displays its bounded evidence
keys. Audit record generation was delivered by WP-3.5 below.

Normative contract: [PR #232](https://github.com/woxlo1/DeployMC/pull/232) merged at `4bd654b`
with all 18 required checks passing. Implementation:
[PR #233](https://github.com/woxlo1/DeployMC/pull/233) was rebase-merged at `ca1d070` on
`2026-11-26T08:05:25Z`; all nine Conventional Commits remain individually on `main`, and all 18
required checks passed. The first implementation run `45778218708` failed both compatibility jobs
because the smoke token had no owner under `default-role: none`; `e948297` scoped the harness token
to a host-controlled `server.read` role and `ca1d070` removed stale no-RBAC wording. The corrected
run passed all checks, including both Paper smoke entries. This final evidence PR records the
consolidated result and closes issue #59.

| Command | Result |
|---|---|
| `git fetch origin main` | PASS; base unchanged at `4bd654b` immediately before the implementation merge |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | PASS |
| `node tools/build/verify-all.cjs` | PASS for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | PASS, `BUILD SUCCESSFUL` |
| `git diff --check` | PASS, no output |
| `node tools/i18n/check` | PASS via `verify-all.cjs`; 0 errors, 0 warnings |

The merged tree's JUnit XML reports 599 Java tests, 0 failures, 0 errors, and 1 skipped symlink test;
the 544-test WP-3.3 baseline therefore rose by 55 net tests. `verifyJava8` and plugin JAR
verification passed, with maximum common bytecode 52. Web reported 39 tests, CLI 4, Python SDK 13,
spec tools 22, i18n checker 7, and all offline compatibility/security/fixture suites passed. Local
evidence is server-free, embedded-socket, and server-free command-output testing only. CI
compatibility jobs did run the pinned Paper smoke on Ubuntu and Windows at the merged commit, but no
local running Minecraft server, Bukkit mock, browser, E2E run, full integration suite, or in-game
command exercised WP-3.4. D-001 and D-002 are unchanged.

Japanese verification and post-merge evidence are recorded in
[comment 7186070388](https://github.com/woxlo1/DeployMC/pull/233#issuecomment-7186070388),
[comment 7186169808](https://github.com/woxlo1/DeployMC/pull/233#issuecomment-7186169808), and
[comment 7186265399](https://github.com/woxlo1/DeployMC/pull/233#issuecomment-7186265399).
Post-merge `main` runs passed at `ca1d070`: CI
[45780247527](https://github.com/woxlo1/DeployMC/actions/runs/45780247527), CodeQL
[45780247623](https://github.com/woxlo1/DeployMC/actions/runs/45780247623), and Scorecard
[45780247530](https://github.com/woxlo1/DeployMC/actions/runs/45780247530).

## WP-3.5 audit log (issue #60)

WP-3.5 adds a fail-closed, append-only audit subsystem. `core.audit` writes JCS-canonical JSON
records with an integer-only signed 64-bit number profile, `sha256:`-prefixed chain hashes, bounded
actor/target/detail fields, and a redaction guard that rejects sensitive detail names or values
before hashing. A privileged mutation commits a `pending` record before the state change and a
`success` or `failed` record afterward; an audit write failure blocks the mutation. Rotation writes
an `audit.rotate` continuation into the new active file, retention deletes only anchor-covered
rotated files, and daily plus clean-shutdown `audit.anchor` records bound the retained chain.
Verification reports stable first-failure codes and warnings without exposing sealed record contents
or absolute host paths. Off-host anchoring is not implemented, so console verification always reports
`audit.limitation.no-offhost-anchor`.

The normative contract merged in [PR #235](https://github.com/woxlo1/DeployMC/pull/235) at `f4f89a8`.
[PR #236](https://github.com/woxlo1/DeployMC/pull/236) at `d6fd2b8` added the Java 8 writer, reader,
bounded query, verifier, rotation, retention, and their deterministic tests.
[PR #237](https://github.com/woxlo1/DeployMC/pull/237) at `e6538f7` added the exact authenticated
routes `GET /api/v1/audit`, `GET /api/v1/audit/export`, and `GET /api/v1/audit/verify`, a bounded
mutation recorder, RBAC `audit.read`/`audit.export` permissions, and denial records.
[PR #238](https://github.com/woxlo1/DeployMC/pull/238) at `f085782` replaced generated test randomness
with `SecureRandom`. [PR #239](https://github.com/woxlo1/DeployMC/pull/239) was rebase-merged at
`f500486` on `2026-11-27T07:42:55Z` with four Conventional Commits (`9577ce0`, `36fd599`, `680d463`,
`f500486`) preserved on `main`. It opens the host-controlled audit store at Bukkit startup, closes it
with a clean-shutdown anchor, wraps file/snapshot mutations and automatic snapshots, decorates
snapshot hooks, and records console dispatch, reload, token create, token revoke, and
`deploymc audit verify`. The console command requires `deploymc.command.audit` and reports only
counts, stable failure codes, and known limitations. `actor.ip` is always null; no unverified proxy
header is accepted. Cloudflare JWT identities remain non-admin-equivalent, and D-001 and D-002 are
unchanged.

| Command or evidence | Result |
|---|---|
| `git fetch origin main` | PASS; final evidence base `951a14a` |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | PASS |
| `node tools/build/verify-all.cjs` | PASS for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | PASS, `BUILD SUCCESSFUL` |
| `git diff --check` | PASS, no output |
| `.\gradlew.bat :platform:bukkit:test --console=plain --no-configuration-cache` | PASS, `BUILD SUCCESSFUL` |
| Merged-tree JUnit XML | 642 Java tests, 0 failures, 0 errors, 1 skipped symlink test; 43 net tests above the 599-test WP-3.4 baseline |
| PR required checks | All required checks passed for PRs #235-#239; PR #239 rollup recorded 20 successes and 0 failures |
| Japanese verification and post-merge evidence | [PR #239 verification](https://github.com/woxlo1/DeployMC/pull/239#issuecomment-7212703892), [all-checks confirmation](https://github.com/woxlo1/DeployMC/pull/239#issuecomment-7212743191), [post-merge evidence](https://github.com/woxlo1/DeployMC/pull/239#issuecomment-7212827252) |
| Post-merge CI at `f500486` | [45960367805](https://github.com/woxlo1/DeployMC/actions/runs/45960367805), success |
| Post-merge CodeQL at `f500486` | [45960367723](https://github.com/woxlo1/DeployMC/actions/runs/45960367723), success |
| Post-merge Scorecard at `f500486` | [45960367672](https://github.com/woxlo1/DeployMC/actions/runs/45960367672), success |

Local evidence is server-free, embedded-socket, generated-descriptor, and handler-level only. No
running Minecraft server, Bukkit mock, browser, E2E run, full integration suite, or in-game command
exercised WP-3.5. The audit REST routes are authenticated but are not consumed by a running server,
Web UI, browser, or in-game command. No off-host anchor or cross-implementation parity claim is made.
This final evidence PR records the consolidated result and closes issue #60.

## WP-3.6 Web-facing protections (issue #61)

WP-3.6 enforces the normative contract in `specification/security/web-protections.md` inside the
embedded transport and host startup. Only a loopback or explicitly configured literal IP/CIDR peer
may contribute an effective client address from `Forwarded`, then `X-Forwarded-For`, then
`CF-Connecting-IP`; malformed values and untrusted peers fall back to the socket peer. The effective
peer is used only for per-IP rate limiting, authentication-failure counting, and token-mode lockout.
It never establishes identity, permits a `Host` or `Origin`, sets audit `actor.ip`, or appears in raw
diagnostics. Three bounded buckets limit requests per effective peer, requests per authenticated
identity, and authentication failures; a role limit may only lower the identity budget. Every
evaluated response carries redacted `RateLimit-*` headers describing the most constraining bucket.
Token mode locks out an effective peer after five failures with bounded doubling backoff; the
`local-onetime` and `cloudflare` modes keep their existing behavior. A WebSocket upgrade must carry
exactly one allowlisted `Origin`; a present-but-disallowed HTTP `Origin` is rejected while an absent
HTTP `Origin` remains valid for bearer clients. Endpoint-specific body limits, WebSocket frame and
queue bounds, and localized `auth.rate-limited`, `auth.locked-out`, `request.origin-rejected`, and
`request.too-large` Problem Details complete the enforcement. V1 has no cookie session or CSRF
token, and no doctor check count changed.

The normative contract merged in [PR #241](https://github.com/woxlo1/DeployMC/pull/241) at `1cffb46`
as three Conventional Commits (`024d9d2`, `b11f2ee`, `1cffb46`).
[PR #242](https://github.com/woxlo1/DeployMC/pull/242) was rebase-merged at `d36db83` on
`2026-11-27T10:16:41Z` with six Conventional Commits (`c515cea`, `ebb039c`, `a39cb92`, `56bf68a`,
`aa25b15`, `d36db83`) preserved on `main`.

| Command or evidence | Result |
|---|---|
| `git fetch origin main` | Success; implementation base `1cffb46`, final evidence base `d36db83` |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Exit 0, no output after message-only rewrites; the first run found over-long body lines |
| `node tools/build/verify-all.cjs` | `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL` |
| `git diff --check` | Exit 0, no output |
| `.\gradlew.bat :core:test :transport:test :platform:bukkit:test --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL` before the implementation PR |
| Merged-tree JUnit XML | 670 Java tests, 0 failures, 0 errors, 1 skipped symlink test; 28 net tests above the 642-test WP-3.5 baseline |
| PR required checks | 18/18 required checks passed for PR #242; PR #241 required checks also passed; no failures or pending checks |
| Japanese verification and post-merge evidence | [PR #241 verification](https://github.com/woxlo1/DeployMC/pull/241#issuecomment-7214690300), [PR #241 checks](https://github.com/woxlo1/DeployMC/pull/241#issuecomment-7214768385), [PR #241 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/241#issuecomment-7214839028), [PR #242 verification](https://github.com/woxlo1/DeployMC/pull/242#issuecomment-7215684505), [PR #242 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/242#issuecomment-7215783210) |
| Post-merge CI at `1cffb46` / `d36db83` | [45974364127](https://github.com/woxlo1/DeployMC/actions/runs/45974364127) and [45980733862](https://github.com/woxlo1/DeployMC/actions/runs/45980733862), both `success` |
| Post-merge CodeQL at `1cffb46` / `d36db83` | [45974364016](https://github.com/woxlo1/DeployMC/actions/runs/45974364016) and [45980733910](https://github.com/woxlo1/DeployMC/actions/runs/45980733910), both `success` |
| Post-merge Scorecard at `1cffb46` / `d36db83` | [45974364095](https://github.com/woxlo1/DeployMC/actions/runs/45974364095) and [45980733847](https://github.com/woxlo1/DeployMC/actions/runs/45980733847), both `success` |

Local evidence is server-free, embedded-socket, generated-descriptor, and handler-level only. No
running Minecraft server, Bukkit mock, browser, E2E run, full integration suite, or in-game command
exercised WP-3.6. No Web UI consumes these protections, the doctor check count is unchanged, and no
running reverse proxy or tunnel was configured. Audit `actor.ip` remains null, Cloudflare JWT
identities remain non-admin-equivalent, and D-001 and D-002 are unchanged. This final evidence PR
records the consolidated result and closes issue #61.

## WP-3.7 Security documentation and guides (issue #62)

WP-3.7 completes the security documentation layer without adding product code. The v1 threat model is
finalized against implemented controls and evidence through WP-3.6, with D-001 and D-002 limits
kept visible. A normative secure-deployment contract defines the deliverables, source rules,
topology, readiness checks, and hardening expectations. The Cloudflare Tunnel example uses only
placeholder hostname and UUID values, records official documentation links with an access date,
gives step-by-step Access application, policy, and CI service-token setup, and requires seven
deployment-specific checks. The administrator hardening guide links these documents and states the
limits of authentication, authorization, snapshots, and audit evidence. No runtime strings, i18n
keys, doctor checks, CI gates, or product behaviors changed.

Implementation PR [#244](https://github.com/woxlo1/DeployMC/pull/244) was rebase-merged at `0c6d70b`
on `2026-11-28T03:28:41Z` with five Conventional Commits preserved on `main`: `99c0279`, `db7409d`,
`c173f30`, `4ad405c`, and `0c6d70b`.

| Command or evidence | Result |
|---|---|
| `git fetch origin main` | Success; implementation base `50dae8f`, final evidence base `0c6d70b` |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Exit 0 after message-only rewrites; the first run found over-long body lines |
| `node tools/build/verify-all.cjs` | `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL` |
| `git diff --check` | Exit 0, no output |
| Merged-tree toolchain detail | Web 39 tests, CLI 4 tests, Python 13 tests, Spec 22 tests, i18n 7 tests, compatibility 15 + 6 + 4 + 6 + 4 + 4 + 7 tests; Java build, `verifyJava8`, and plugin JAR verification passed |
| PR required checks | 18/18 required checks passed for PR #244 at `2026-11-28T03:28:18Z`; CodeQL and `action-semantic-pull-request` also passed |
| Japanese verification and post-merge evidence | [PR #244 verification](https://github.com/woxlo1/DeployMC/pull/244#issuecomment-7233101081) and [PR #244 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/244#issuecomment-7233159973) |
| Post-merge CI at `0c6d70b` | [46103035053](https://github.com/woxlo1/DeployMC/actions/runs/46103035053), `success`; Paper smoke passed on Ubuntu and Windows |
| Post-merge CodeQL at `0c6d70b` | [46103035118](https://github.com/woxlo1/DeployMC/actions/runs/46103035118), `success` |
| Post-merge Scorecard at `0c6d70b` | [46103035150](https://github.com/woxlo1/DeployMC/actions/runs/46103035150), `success` |
| Release status | `git tag --list` and `gh release list --limit 10` returned no output on 2026-11-28; no `v0.4.0` tag or GitHub Release exists |

All seven Cloudflare checklist rows are `NOT RUN`. The guide is verified documentation, not verified
deployment; no Cloudflare account, tunnel, running server, browser, E2E run, or full integration
suite was used. D-001 still blocks hosting-specific restart, update-folder, and version evidence.
D-002 still blocks real Cloudflare compatibility and plan-specific claims. `auth.tunnel` remains
`implemented: false`, Cloudflare JWT identities are not admin-equivalent, and audit `actor.ip`
remains null. The master specification names `v0.4.0` as the WP-3.7 release target, but release
gates #127-#130 remain open, so the WP-3.7 evidence PR did not tag or publish a release.

## WP-4.1 Web UI shell (issue #63)

WP-4.1 adds the Web UI shell to the existing React 18 + TypeScript + Vite skeleton. Hash routes
(`#/<screen>`) cover all 11 screens from the Web UI screen inventory in section 24.14, so static
hosts need no rewrite rules. Every route accepts `?state=loading|empty|error` as a rendering
preview; the default is `empty` and an unknown path produces an explicit invalid-route view rather
than a silent redirect. The layout provides a header, sidebar navigation, content region, and
status bar built on CSS custom-property design tokens. Themes support `light`, `dark`, and `system`
with `prefers-color-scheme` following and a persisted manual override. A closed shortcut registry
drives Alt+digit navigation and `?`/`Escape` help handling, with a focus-trapped dialog that ignores
form fields. Global toasts accept catalog keys only, never free-form strings. The error boundary
and error view display only a generated `req_…` correlation id and a closed machine code, never raw
exception text, host paths, or tokens.

| Command or evidence | Result |
|---|---|
| Implementation PR | [#246](https://github.com/woxlo1/DeployMC/pull/246) rebase-merged at `1b16590` on `2026-11-28T04:31:45Z`; three Conventional Commits remain individually on `main`: `f325b68`, `e48f20c`, `1b16590` |
| `git fetch origin main` | Success; implementation base `fae61ed`, final evidence base `1b16590` |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Exit 0 after message-only rewrites; the first run found over-long body lines |
| `node tools/build/verify-all.cjs` | `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL` |
| `git diff --check` | Exit 0, no output |
| Merged-tree toolchain detail | Web 10 test files / 62 tests, CLI 4 tests, Python 13 tests, Spec 22 tests, i18n 7 tests, compatibility suites; `pnpm lint`, `pnpm format:check`, and `pnpm build` passed; `node tools/i18n/check --write-status` reported 0 errors and 0 warnings |
| PR required checks | 19/19 check-runs passed for PR #246 at `2026-11-28T04:31:17Z`, including CodeQL, dependency review, and the commit/title checks |
| Japanese verification and post-merge evidence | [PR #246 verification](https://github.com/woxlo1/DeployMC/pull/246#issuecomment-7234093987) and [PR #246 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/246#issuecomment-7234131714) |
| Post-merge CI at `1b16590` | [46107969310](https://github.com/woxlo1/DeployMC/actions/runs/46107969310), `success`; all Web, Java, CLI, Python, Spec, i18n, and Compatibility jobs passed on their hosts |
| Post-merge CodeQL at `1b16590` | [46107969337](https://github.com/woxlo1/DeployMC/actions/runs/46107969337), `success` |
| Post-merge Scorecard at `1b16590` | [46107969324](https://github.com/woxlo1/DeployMC/actions/runs/46107969324), `success` |

Evidence is server-free and jsdom-only. No running server, browser, E2E run, full integration suite,
or in-game command exercised the shell. The product API connection remains limited to the existing
authenticated, redacted Doctor panel at `#/doctor`; the other screens are honest shell placeholders
without live data. Japanese shell strings are an AI-assisted draft pending native review. D-001 and
D-002 are unchanged. The master specification targets `v0.5.0` for Phase 4, but no tag or GitHub
Release is claimed and release gates #127-#130 remain open. The WP-4.1 evidence PR closed issue #63.

## WP-4.2 API client and state (issue #64)

WP-4.2 wires the Web client to the normative API contracts without adding a runtime dependency.
`tools/spec/generate-web-client.cjs` generates `web/src/api/generated.ts` from
`specification/api/openapi.yaml`; `tools/spec/generate-web-events.cjs` generates
`web/src/api/generated-events.ts` from `specification/api/asyncapi.yaml`. Both generated files are
checked in, excluded from Prettier, and checked for drift by `npm run check:web-client` in spec lint.
The REST client accepts only generated operation ids, serializes declared parameters, sends the
bearer token only in `Authorization`, handles ETags and conditional responses, and maps failures to
stable reasons without server prose or tokens. Strict `/api/v1/me` parsing exposes only a bounded,
verified identity snapshot. A `401` clears the in-memory token, identity, toast state, and the query
cache for that opaque identity scope; no token material is used as a cache key or persisted to
browser storage. `ConflictNotice` shows only a current ETag and request id with reload, retry, and
dismiss actions and never replays a stale write automatically.

The WebSocket client uses the generated endpoint, protocol version, channels, and event types. It
validates bounded envelopes, de-duplicates ids across reconnects, detects sequence gaps per
connection as the AsyncAPI defines sequence, resubscribes on every successful open, and applies
bounded backoff with a bounded attempt count. Native browser WebSockets cannot set `Authorization`;
the client therefore puts no token in the URL or a subprotocol and exposes a socket-factory hook for
an authenticated host socket. `EventStatus` renders connection state, last event type and sequence,
gap warnings, and invalid-envelope warnings without rendering payload data.

| Command or evidence | Result |
|---|---|
| Implementation PR | [#248](https://github.com/woxlo1/DeployMC/pull/248) rebase-merged at `eda9ceb` on `2026-11-28T05:52:12Z`; six Conventional Commits remain individually on `main`: `e2e5268`, `8353b4e`, `13c41d7`, `1da3f5d`, `0d116c2`, `eda9ceb` |
| `git fetch origin main` | Success; implementation base `0c3d717`, final evidence base `eda9ceb` |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Exit 0 for all six commits after message-only rewrites; the first run found over-long body lines |
| `node tools/build/verify-all.cjs` | `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL in 1s`, 74 tasks up-to-date, exit 0 |
| `git diff --check` | Exit 0, no output |
| Merged-tree toolchain detail | Web 17 test files / 98 tests, spec 30 tests, i18n 7 tests, CLI 4 tests, Python 13 tests, compatibility suites; `pnpm typecheck`, `pnpm lint`, and `pnpm format:check` passed; `npm run lint` confirmed both generated modules current; `node tools/i18n/check` reported 0 errors and 0 warnings with 138 keys |
| Generated source digests | OpenAPI SHA-256 `c8dd943ee5ed2a19df38c299aa5c24cd506e1535e8418c8056a9ed17c95940ab`; AsyncAPI SHA-256 `323d1ae8d5d22d91946b1c59d5ba9725115d3692b6a3c15026a7df4f3a51ef77` |
| PR required checks | 18/18 required check-runs passed at `2026-11-28T05:50:19Z`; CodeQL and `action-semantic-pull-request` also passed; no failed or pending check |
| Japanese verification and post-merge evidence | [PR #248 verification](https://github.com/woxlo1/DeployMC/pull/248#issuecomment-7234921994) and [PR #248 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/248#issuecomment-7234977649) |
| Post-merge CI at `eda9ceb` | [46114032831](https://github.com/woxlo1/DeployMC/actions/runs/46114032831), `success` at `2026-11-28T05:54:41Z`; all Web, Java, CLI, Python, Spec, i18n, and Compatibility jobs passed on their hosts |
| Post-merge CodeQL at `eda9ceb` | [46114032857](https://github.com/woxlo1/DeployMC/actions/runs/46114032857), `success` at `2026-11-28T05:55:14Z` |
| Post-merge Scorecard at `eda9ceb` | [46114032862](https://github.com/woxlo1/DeployMC/actions/runs/46114032862), `success` at `2026-11-28T05:52:48Z` |

Evidence is server-free and jsdom/fake-socket only. No product server event publisher, editor,
deployment screen, running server, browser, real WebSocket endpoint, E2E run, full integration suite,
or in-game command consumed these surfaces. At WP-4.2 the Doctor panel was the only API-connected
screen; WP-4.3 added the file explorer, WP-4.4 added the editor, WP-4.5 added the history and diff UI,
and WP-4.6 added UI localization. WP-4.7 added accessibility verification. WP-4.8 adds deterministic
embedding and budget evidence below. New Japanese catalog strings are an AI-assisted draft pending
native review; WP-4.8 added no user-facing strings and left the catalogs unchanged. D-001 and D-002
are unchanged. The master specification targets `v0.5.0` for Phase 4, but no tag or GitHub Release is
claimed and release gates #127-#130 remain open. The WP-4.2 through WP-4.7 final evidence PRs closed
issues #64-#69, and this WP-4.8 evidence PR closes issue #70.

## WP-4.3 File explorer (issue #65)

WP-4.3 connects the existing `files` route to the generated file REST operations without adding a
new route or bypassing the bearer-token gate. `web/src/api/files.ts` is the only file API boundary:
it validates every user-supplied name and sandbox-relative path, rejects traversal segments,
absolute/drive/backslash forms, control characters, encoded dots, and reserved names, parses each
response before it reaches React state, and caches directory reads under the opaque identity scope.
`FileExplorer` remains mounted inside `PlaceholderView`, so the shared
`?state=loading|empty|error` preview contract is preserved.

Directories load lazily one level at a time; `buildTreeRows` produces a cycle-safe deterministic row
order and `virtualWindow` limits mounted rows. Filename search reads at most the first four directory
levels and keeps the first 200 matching basenames. Selection supports click, Ctrl/Cmd-click, and
Shift-click ranges. Context actions create, rename, delete, and move entries after explicit dialogs;
rename and move send the current ETag as `If-Match` and route stale writes through `ConflictNotice`.
Delete confirms first and reads a bounded entry count before recursive directory deletion. Because
`FileEntry` carries no restriction flags, protected/readonly badges and closed reason codes come from
the server-authoritative `GET /api/v1/me?explain=` decision; the server still authorizes every
mutation. Uploads use the toolbar or a drop onto a directory, validate names before constructing a
path, show a real local `FileReader` percentage followed by an indeterminate sending phase, and can
be canceled.

| Command or evidence | Result |
|---|---|
| Implementation PR | [#250](https://github.com/woxlo1/DeployMC/pull/250) rebase-merged at `8b99a23` on `2026-11-28T06:57:36Z`; five Conventional Commits remain individually on `main`: `c49789f`, `feed420`, `6260f6b`, `87aceec`, `8b99a23` |
| `git fetch origin main` | Success; implementation base `0951a53`, final evidence base `8b99a23`; `main` had not advanced before merge |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Exit 0 for all five commits after message-only rewrites; the first run found over-long body lines |
| `node tools/build/verify-all.cjs` | `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL`, exit 0 |
| `git diff --check` | Exit 0, no output |
| Merged-tree toolchain detail | Web 20 test files / 121 tests, including 23 focused API/tree/UI tests; `pnpm lint`, `pnpm format:check`, and `pnpm typecheck` passed; `node tools/i18n/check` reported 0 errors and 0 warnings with 214 keys |
| PR required checks | 18/18 required check-runs passed at `2026-11-28T06:56:59Z`; CodeQL and `action-semantic-pull-request` also passed; no failed or pending check; PR was `MERGEABLE` / `CLEAN` |
| Japanese verification and post-merge evidence | [PR #250 verification](https://github.com/woxlo1/DeployMC/pull/250#issuecomment-7235621511) and [PR #250 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/250#issuecomment-7235675892) |
| Post-merge CI at `8b99a23` | [46118980338](https://github.com/woxlo1/DeployMC/actions/runs/46118980338), `success` at `2026-11-28T07:00:01Z`; all Web, Java, CLI, Python, Spec, i18n, and Compatibility jobs passed on their hosts |
| Post-merge CodeQL at `8b99a23` | [46118980310](https://github.com/woxlo1/DeployMC/actions/runs/46118980310), `success` at `2026-11-28T07:01:41Z` |
| Post-merge Scorecard at `8b99a23` | [46118980329](https://github.com/woxlo1/DeployMC/actions/runs/46118980329), `success` at `2026-11-28T06:58:15Z` |

Evidence is server-free and jsdom/fetch-mock only. No browser, running server, real WebSocket endpoint,
E2E run, full integration suite, or in-game command exercised the explorer. Upload progress is local
`FileReader` progress plus an indeterminate sending phase; native `fetch` exposes no upload percentage,
so no network percentage is invented. The doctor and file explorer screens are API-connected, but the
packaged UI has not been rendered in a browser. New Japanese catalog strings are an AI-assisted draft
pending native review. D-001 and D-002 are unchanged. The master specification targets `v0.5.0` for
Phase 4, but no tag or GitHub Release is claimed and release gates #127-#130 remain open. Its final
evidence PR recorded the consolidated evidence and closed issue #65.

## WP-4.4 Editor (issue #66)

WP-4.4 keeps the editor inside the authenticated `files` route and preserves the shared
`?state=loading|empty|error` preview contract. `web/src/api/editor.ts` is the only editor content
boundary: it checks sandbox-relative paths, reads raw bytes with strict UTF-8 decoding, caps content
at 2 MiB / 1,000,000 code points / 50,000 lines, parses validation findings under a 200-finding
limit, rejects token echo, and writes UTF-8 bytes with the read revision as the unquoted
`If-Match`. The server remains authoritative for validation and concurrency.

The UI uses a plain `textarea` with no CodeMirror or Monaco dependency. Language mode is a closed
set of `auto`, `yaml`, `json`, `toml`, `properties`, and `text`; wrap and font size are local
preferences. A same-origin module worker produces bounded local hints with a deterministic fallback
when `Worker` is unavailable; those hints never override the server validator, and ERROR findings
block saving. There is no save-despite-errors action. A stale write opens yours/theirs/merged text
areas for manual resolution without automatic merge or blind overwrite. Read/write capability comes
from the server's `/api/v1/me?explain=` decision, so protected or out-of-scope files open read-only.
Unsaved changes are confirmed before switching files, leaving the files screen by sidebar or hash
navigation, or unloading the page. `presence.changed` payloads are parsed before React state; only
bounded viewing/editing/idle counts are rendered and display names or raw event text are discarded.

| Command or evidence | Result |
|---|---|
| Implementation PR | [#252](https://github.com/woxlo1/DeployMC/pull/252) rebase-merged at `8b8117b` on `2026-11-29T01:06:44Z`; eight Conventional Commits remain individually on `main`: `a57d50d`, `fdc1390`, `635b2d3`, `c24df46`, `5040571`, `bbfed26`, `244f974`, `8b8117b` |
| `git fetch origin main` | Success; implementation base `06a805b`, final evidence base `8b8117b`; `main` had not advanced before merge |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Exit 0 for all eight commits after message-only rewrites; the first run found over-long body lines |
| `node tools/build/verify-all.cjs` | `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL`, exit 0 |
| `git diff --check` | Exit 0, no output |
| Merged-tree toolchain detail | Web 27 test files / 150 tests; `pnpm lint`, `pnpm format:check`, and `pnpm typecheck` passed; `node tools/i18n/check` reported 0 errors, 0 warnings, and 271 keys; production build emitted `assets/editorLint.worker-8hv-9P6L.js` and precompressed gzip/Brotli assets |
| PR required checks | 18/18 required check-runs passed for PR #252 at `2026-11-29T01:06:09Z`; no failed or pending required check; PR was `MERGEABLE` / `CLEAN` |
| Japanese verification and post-merge evidence | [PR #252 verification](https://github.com/woxlo1/DeployMC/pull/252#issuecomment-7248565363) and [PR #252 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/252#issuecomment-7248618116) |
| Post-merge CI at `8b8117b` | [46209625993](https://github.com/woxlo1/DeployMC/actions/runs/46209625993), `success` at `2026-11-29T01:08:48Z`; all Web, Java, CLI, Python, Spec, i18n, and Compatibility jobs passed on their hosts |
| Post-merge CodeQL at `8b8117b` | [46209625973](https://github.com/woxlo1/DeployMC/actions/runs/46209625973), `success` at `2026-11-29T01:10:30Z` |
| Post-merge Scorecard at `8b8117b` | [46209625980](https://github.com/woxlo1/DeployMC/actions/runs/46209625980), `success` at `2026-11-29T01:07:25Z` |

Evidence is server-free with jsdom, fetch mocks, and fake sockets/workers only. No browser, running
server, real WebSocket endpoint, E2E run, full integration suite, or in-game command exercised the
editor. The doctor, file explorer, and editor screens are API-connected, but the packaged UI has not
been rendered in a browser. Japanese catalog strings are an AI-assisted draft pending native review.
ADR-0011 still records no benchmark and no editor selection. D-001 and D-002 are unchanged. The
master specification targets `v0.5.0` for Phase 4, but no tag or GitHub Release is claimed and release
gates #127-#130 remain open. Its final evidence PR records the consolidated evidence and closed
issue #66.

## WP-4.5 History and diff UI (issue #67)

WP-4.5 connects the authenticated `snapshots` route to the generated snapshot, diff, and restore
operations without changing OpenAPI or bypassing the bearer-token gate. `web/src/api/history.ts` is
the only API boundary: it requires sandbox-relative paths and `snap_[0-9a-z]{26}` ids, closes diff
modes to `auto`, `text`, `yaml`, `json`, and `jar`, caps pages at 50 records and the timeline at 500
records, enforces a 2 MiB total diff-text budget, parses every response before React state, and
normalizes quoted ETags before sending an unquoted `If-Match`. Restore resolves the live file entry
revision through bounded listing calls; an unreadable parent or unproven absence fails closed, and an
absent target omits `If-Match`.

The UI shows a per-file timeline with actor, time, reason, and captured metadata; compares any two
snapshots through closed selects in side-by-side or inline mode; renders semantic and JAR metadata
views; and confirms restore in a dialog. Every read and restore decision stays server-authoritative:
there is no local `snapshots.read` or `snapshots.restore` impersonation or bypass. The shared
`?state=loading|empty|error` preview contract is preserved.

| Command or evidence | Result |
|---|---|
| Implementation PR | [#254](https://github.com/woxlo1/DeployMC/pull/254) rebase-merged at `08284b5` on `2026-11-29T02:55:15Z`; three Conventional Commits remain individually on `main`: `27da005`, `e5e9a8f`, `08284b5` |
| Final evidence PR | [#255](https://github.com/woxlo1/DeployMC/pull/255) carries `Closes #67` and owns the status-page updates |
| `git fetch origin main` | Success; implementation base `4931b34`, final evidence base `08284b5`; `main` had not advanced before merge |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Exit 0 for the three implementation commits; no commit-message output |
| `node tools/build/verify-all.cjs` | `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL in 2s`, 74 actionable tasks up-to-date, exit 0 |
| `git diff --check` | Exit 0, no output |
| Merged-tree toolchain detail | Web 29 test files / 163 tests, including 6 API-boundary and 7 UI tests; `pnpm typecheck`, `pnpm lint`, `pnpm format:check`, and `pnpm build` passed; `node tools/i18n/check` reported 0 errors, 0 warnings, and 378 keys; `node --test tools/i18n/test/check.test.cjs` passed 7 tests |
| PR required checks | 20/20 required check-runs passed before merge on `2026-11-29`; no failed or pending check; PR was `MERGEABLE` / `CLEAN` |
| Japanese verification and post-merge evidence | [PR #254 verification](https://github.com/woxlo1/DeployMC/pull/254#issuecomment-7249725674) and [PR #254 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/254#issuecomment-7249781000) |
| Post-merge CI at `08284b5` | [46217985510](https://github.com/woxlo1/DeployMC/actions/runs/46217985510), `success` at `2026-11-29T02:57:32Z`; all Web, Java, CLI, Python, Spec, i18n, and Compatibility jobs passed on their hosts |
| Post-merge CodeQL at `08284b5` | [46217985542](https://github.com/woxlo1/DeployMC/actions/runs/46217985542), `success` at `2026-11-29T02:58:12Z` |
| Post-merge Scorecard at `08284b5` | [46217985523](https://github.com/woxlo1/DeployMC/actions/runs/46217985523), `success` at `2026-11-29T02:55:53Z` |

Evidence is server-free and jsdom/fetch-mock only. No browser, running server, real WebSocket endpoint,
E2E run, full integration suite, or in-game command exercised the history and diff UI. The doctor,
file explorer, editor, and snapshots screens are API-connected, but the packaged UI has not been
rendered in a browser. New Japanese catalog strings are an AI-assisted draft pending native review.
D-001 and D-002 are unchanged. The master specification targets `v0.5.0` for Phase 4, but no tag or
GitHub Release is claimed and release gates #127-#130 remain open. Its final evidence PR recorded the
consolidated evidence and closed issue #67.

## WP-4.6 Localization of the UI (issue #68)

WP-4.6 closes the WP-4.6 tasks without changing the REST, WebSocket, configuration, or Java surfaces.
English remains the bundled fail-closed catalog; Japanese is loaded on demand through a separate Vite
chunk. `pseudo` and `rtl` are derived test catalogs accepted from storage for verification only and are
not exposed in the user-facing language switcher. `createTranslator` handles the existing placeholders
and plural branches plus `date`, `time`, `number`, and `relative` directives through `Intl` with UTC
time zones. A missing key falls back to English and then to the cataloged `format.missingMessage`, with
a `console.warn` only in development builds. `App` loads the catalog before switching the active
translator, persists `deploymc.locale`, and sets `document.documentElement.dir` to `rtl` for the test
locale. Doctor timestamps and snapshot record dates and sizes render through catalog formatters
instead of raw strings. A local flat-config ESLint rule rejects sentence-like JSX text and
user-facing attributes, with test files exempt. The shared `?state=loading|empty|error` preview
contract is preserved.

| Command or evidence | Result |
|---|---|
| Implementation PR | [#256](https://github.com/woxlo1/DeployMC/pull/256) rebase-merged at `8325797` on `2026-11-29T04:11:38Z`; four Conventional Commits remain individually on `main`: `97cada3`, `1d9080f`, `30001fb`, `8325797` |
| Final evidence PR | This PR carries `Closes #68` and owns the status-page updates |
| `git fetch origin main` | Success; implementation base `83ea2e1`, final evidence base `8325797`; `main` had not advanced before the implementation merge |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Exit 0 for the four implementation commits; no commit-message output |
| `node tools/build/verify-all.cjs` | `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL`, exit 0 |
| `git diff --check` | Exit 0, no output |
| Merged-tree toolchain detail | Web 30 test files / 171 tests; `pnpm typecheck`, `pnpm lint`, `pnpm format:check`, and `pnpm build` passed; the build emitted `assets/ja--Dh42d5m.js` as a separate lazy catalog chunk; `node tools/i18n/check` reported 0 errors, 0 warnings, and 384 keys for each catalog; `node --test tools/i18n/test/check.test.cjs` passed 8 tests with 0 failures |
| PR required checks | 18/18 required check-runs passed at `2026-11-29T04:11:02Z`; all 21 listed checks passed; no failed or pending check; PR was `MERGEABLE` / `CLEAN` |
| Japanese verification and post-merge evidence | [PR #256 verification](https://github.com/woxlo1/DeployMC/pull/256#issuecomment-7250502329) and [PR #256 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/256#issuecomment-7250540644) |
| Post-merge CI at `8325797` | [46223709006](https://github.com/woxlo1/DeployMC/actions/runs/46223709006), `success` at `2026-11-29T04:13:53Z`; all Web, Java, CLI, Python, Spec, i18n, and Compatibility jobs passed on their hosts |
| Post-merge CodeQL at `8325797` | [46223709056](https://github.com/woxlo1/DeployMC/actions/runs/46223709056), `success` at `2026-11-29T04:14:31Z` |
| Post-merge Scorecard at `8325797` | [46223709008](https://github.com/woxlo1/DeployMC/actions/runs/46223709008), `success` at `2026-11-29T04:12:16Z` |

Evidence is server-free with jsdom and fetch mocks only. No browser, running server, real WebSocket
endpoint, E2E run, full integration suite, or in-game command exercised localization. The pseudo and
RTL catalogs are test-only verification paths, not translated production locales. The doctor, file
explorer, editor, and snapshots screens are API-connected, but the packaged UI has not been rendered
in a browser. Japanese catalog strings are an AI-assisted draft pending native review. D-001 and
D-002 are unchanged. The master specification targets `v0.5.0` for Phase 4, but no tag or GitHub
Release is claimed and release gates #127-#130 remain open. This final evidence PR records the
consolidated evidence and closes issue #68.

## WP-4.7 Accessibility and quality (issue #69)

WP-4.7 adds accessibility behavior and server-free verification to the existing Web UI without
changing the REST, WebSocket, configuration, or Java surfaces. `useModalFocus` centralizes opener
restore, initial focus, Tab/Shift+Tab trapping, and Escape close for dialogs. The file tree has ARIA
tree semantics, roving `tabIndex`, arrow/Home/End/Enter/Space/Shift+F10 actions, a keyboard context
menu, and a keyboard-reachable move destination picker as an alternative to drag-and-drop. Added,
removed, and unchanged diff rows and upload progress bars have catalog-backed accessible names.
`axe-core@4.14.1` is pinned as a devDependency and runs against all 11 hash routes in each of the
three `?state=loading|empty|error` preview states plus the explicit dark theme. Only `color-contrast`
and `label-content-name-mismatch` are disabled because jsdom has no layout or canvas rendering;
those rules are not claimed as passed. Deterministic token assertions cover WCAG AA text (4.5:1) and
focus (3:1) ratios in both themes and the reduced-motion CSS block. The shared preview contract is
preserved.

| Command or evidence | Result |
|---|---|
| Implementation PR | [#258](https://github.com/woxlo1/DeployMC/pull/258) rebase-merged at `272989e` on `2026-11-29T05:10:03Z`; eight Conventional Commits remain individually on `main`: `8a8189d`, `00ee4b4`, `afdc6d1`, `205f313`, `4160200`, `788b2b5`, `a99bed4`, `272989e` |
| Final evidence PR | This PR carries `Closes #69` and owns the status-page updates |
| `git fetch origin main` | Success; implementation base `e4c5db8`, final evidence base `272989e`; `main` had not advanced before the implementation merge |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Exit 0 for the eight implementation commits after a message-only rebase; no output |
| `node tools/build/verify-all.cjs` | `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 on the final rerun |
| `.\\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL in 1s` (74 actionable tasks, all up-to-date), exit 0 |
| `git diff --check` | Exit 0, no output |
| Implementation-branch toolchain detail (the same commits were rebase-merged) | Web 34 test files / 186 tests; `pnpm typecheck`, `pnpm lint`, `pnpm format:check`, and `pnpm build` passed; `pnpm test -- src/a11y.test.tsx` 2 tests, `pnpm test -- src/themeAccessibility.test.ts` 4 tests, `pnpm test -- src/components/FileExplorer.test.tsx` 10 tests, and `pnpm test -- src/components/SnapshotHistory.test.tsx` 7 tests passed; `node tools/i18n/check` reported 0 errors, 0 warnings, and 397 keys per catalog; `node --test tools/i18n/test/check.test.cjs` passed 8 tests with 0 failures |
| PR required checks | 18/18 required check-runs passed at `2026-11-29T05:09:34Z`; no failed or pending check; PR was `MERGEABLE` / `CLEAN` |
| Japanese verification and post-merge evidence | [PR #258 verification](https://github.com/woxlo1/DeployMC/pull/258#issuecomment-7251088236) and [PR #258 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/258#issuecomment-7251134542) |
| Post-merge CI at `272989e` | [46227945797](https://github.com/woxlo1/DeployMC/actions/runs/46227945797), `success` at `2026-11-29T05:12:04Z` |
| Post-merge CodeQL at `272989e` | [46227945785](https://github.com/woxlo1/DeployMC/actions/runs/46227945785), `success` at `2026-11-29T05:12:51Z` |
| Post-merge Scorecard at `272989e` | [46227945775](https://github.com/woxlo1/DeployMC/actions/runs/46227945775), `success` at `2026-11-29T05:10:38Z` |

Evidence is server-free with jsdom, axe-core, fetch mocks, and deterministic token checks only. No
browser, screen reader, running server, real WebSocket endpoint, E2E run, full integration suite, or
in-game command exercised accessibility behavior. Every manual assistive-technology row in the
[accessibility verification record](accessibility-smoke.md) is `NOT RUN`; this is not a conformance
audit. The two disabled axe rules are not claimed as passed. New Japanese catalog strings are an
AI-assisted draft pending native review. D-001 and D-002 are unchanged. The master specification
targets `v0.5.0` for Phase 4, but no tag or GitHub Release is claimed and release gates #127-#130
remain open. The WP-4.7 final evidence PR closed issue #69.

## WP-4.8 Embedding and size budget (issue #70)

WP-4.8 makes the Web build a reproducible part of the root Gradle build without changing the REST,
WebSocket, configuration, or Java API surfaces. `installWebDependencies` and `buildWeb` install the
pinned pnpm lockfile and produce `web/dist`; `copyWebDist` and `verifyWebDist` depend on them, and all
`Jar` tasks are reproducible. Vite produces a separate `react-vendor` chunk, disables production
source maps by default with a `DEPLOYMC_SOURCEMAPS=1` override, and writes a deterministic local
bundle-analysis report. `web/budget.json` is the single source for the enforced thresholds; the
quality checker validates the artifact signatures, fails closed on missing or malformed input, and
runs in the `java` CI job with an uploaded report. The CodeQL Java autobuild now prepares pinned pnpm
and Node.js because `gradlew testClasses` reaches the Web build tasks. The two full-app axe sweeps
have explicit 20 s / 10 s timeouts for parallel Vitest runs; their assertions are unchanged.

| Command or evidence | Result |
|---|---|
| Implementation PR | [#260](https://github.com/woxlo1/DeployMC/pull/260) rebase-merged at `aa906a2` on `2026-11-29T06:07:40Z`; seven Conventional Commits remain individually on `main`: `4207183`, `d968c94`, `6cef3db`, `12f6748`, `f036f1c`, `4c69c94`, `aa906a2` |
| Final evidence PR | This PR carries `Closes #70` and owns the status-page updates |
| `git fetch origin main` | Success; implementation base `0ba086f`, final evidence base `aa906a2`; `main` had not advanced before the implementation merge |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Exit 0 for the seven implementation commits; no output |
| `node tools/build/verify-all.cjs` | `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`; exit 0 on two consecutive runs after the axe timeout fix (35 Web files / 189 tests) |
| `.\\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL`, exit 0 |
| `git diff --check` | Exit 0, no output |
| Budget and determinism detail | `node tools/quality/check.cjs` reported all three budgets `PASS` with exit 0: Web JS gzip total 96,602 bytes (limit 110,000), largest chunk 45,640 bytes (limit 60,000), plugin JAR 4,981,517 bytes (limit 5,500,000). `node --test tools/quality/test/report.test.cjs` passed 8/8 tests. Sixteen Web artifact SHA-256 values matched across clean rebuilds; the plugin JAR hash `28F32B03DAA8AD0E8670DF72CF05844004B9004E837A773DAB62A51F76E9D83E` and 4,981,517-byte size were stable across repeated packaging. |
| PR required checks | 18/18 required check-runs passed at `2026-11-29T06:07:01Z`; no failed or pending check; PR was `MERGEABLE` / `CLEAN`. The first CI run's CodeQL Java autobuild failed because `pnpm` was absent; the added pnpm/Node setup resolved the observed cause and the rerun passed. |
| Japanese verification and post-merge evidence | [PR #260 verification](https://github.com/woxlo1/DeployMC/pull/260#issuecomment-7251661483) and [PR #260 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/260#issuecomment-7251700903) |
| Post-merge CI at `aa906a2` | [46232091592](https://github.com/woxlo1/DeployMC/actions/runs/46232091592), `success` at `2026-11-29T06:10:33Z` |
| Post-merge CodeQL at `aa906a2` | [46232091517](https://github.com/woxlo1/DeployMC/actions/runs/46232091517), `success` at `2026-11-29T06:10:49Z` |
| Post-merge Scorecard at `aa906a2` | [46232091578](https://github.com/woxlo1/DeployMC/actions/runs/46232091578), `success` at `2026-11-29T06:08:16Z` |

Evidence is local, deterministic, and server-free: no browser, running server, Bukkit mock, real
WebSocket endpoint, E2E run, full integration suite, in-game command, or screen reader exercised the
embedding or budget paths. An earlier `verify-all.cjs` run hit the 5-second Vitest default in two a11y
sweeps under parallel load; the explicit timeouts allow the same assertions to finish. No new runtime
or build dependency was added, and no user-facing string changed, so i18n catalogs are unchanged. The
`?state=loading|empty|error` preview contract is preserved. Budgets are regression thresholds for
deterministic local artifacts, not performance, support-tier, compatibility, or release claims.
D-001 and D-002 are unchanged. The master specification targets `v0.5.0` for Phase 4, but no tag or
GitHub Release is claimed and release gates #127-#130 remain open. This final evidence PR records the
consolidated evidence and closes issue #70.

## WP-4.9 real Paper Web E2E and documentation assets (issue #71)

WP-4.9 runs the packaged Web UI against a real Paper server with Playwright inside the existing,
required Ubuntu `compat` CI job. The harness provisions a short-lived token from the host filesystem,
starts Paper with the plugin in `plugins/DeployMC.jar`, seeds a sample outside the protected
`DeployMC/**` tree, waits for the authenticated API, runs the suite, generates documentation assets,
and stops the server. The token is passed only through `DEPLOYMC_E2E_TOKEN` in the Playwright child
process; it is never stored in the context file, result JSON, logs, screenshots, or GIFs. Traces stay
disabled because they would record the `Authorization` header. Four product surfaces that do not
exist yet are declared `NOT IMPLEMENTED` skips rather than false passes.

| Command or evidence | Result |
|---|---|
| Contract PR | [#262](https://github.com/woxlo1/DeployMC/pull/262) merged at `3ef916d` on `2026-11-29T06:51:21Z` |
| Harness and suite PR | [#263](https://github.com/woxlo1/DeployMC/pull/263) merged at `c3ecaf9` on `2026-11-29T07:03:09Z` |
| CI and asset PR | [#264](https://github.com/woxlo1/DeployMC/pull/264) rebase-merged at `9e1e8e9` on `2026-11-30T07:25:38Z`; eleven Conventional Commits remain individually on `main`: `0b9e27e`, `f475b30`, `5cbd65b`, `6635f47`, `adff1ba`, `024a7ad`, `1995521`, `563a35c`, `b6ef981`, `d8958b5`, `9e1e8e9` |
| Final evidence PR | This PR carries `Closes #71` and owns the status-page updates |
| `git fetch origin main` | Success; implementation base `c3ecaf9`, final evidence base `9e1e8e9`; `main` had not advanced before the implementation merge |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Exit 0 for all implementation commits; no output |
| `node tools/build/verify-all.cjs` | `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, `compat`, and `e2e`; exit 0 on repeated runs |
| `.\\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL`, exit 0 |
| `git diff --check` | Exit 0, no output |
| Additional offline checks | `python -m unittest discover -s tests/compat-matrix -p 'test_*.py'`: 21 tests OK; `node tests/e2e/scripts/check-manifest.mjs`: `10 scenarios, 4 declared skips, 11 routes, 14 assets; browser not run` |
| PR required checks | All reported checks passed at `2026-11-30T07:25Z`, including Ubuntu `compat` job `141271649401` (2m20s), Windows `compat`, CodeQL, and all build/lint/spec/i18n jobs. Five earlier CI attempts exposed the sample-path check, anonymous fetch, and shutdown-ordering defects; each fix was rechecked before the green run `46239105583` |
| E2E result | [`e2e-v1.json`](https://github.com/woxlo1/DeployMC/actions/runs/46239105583): `status: pass`, all 13 checks `true`, `playwrightExitCode: 0`, `assetExitCode: 0`; Paper `26.3` build `256`, SHA-256 `c86baf83b1fb0eb0d572f39484c242210896c6adf9cc9342d5c16c4de70c9bdc`, Java `25.0.5.1` |
| Playwright result | `10 passed`, `4 skipped`; the skips are edit/save lint error, deploy JAR, rollback, and console filter, all `NOT IMPLEMENTED` |
| Documentation assets | [`wp49-docs-assets`](https://github.com/woxlo1/DeployMC/actions/runs/46239105583/artifacts/15300653660), 1,536,722 bytes; 12 PNGs and 2 GIFs were downloaded and checked for format, 1280x800 dimensions, size, SHA-256, and six 250 ms GIF frames. See [`assets/README.md`](../../assets/README.md) |
| Japanese pre-merge verification | [PR #264 verification](https://github.com/woxlo1/DeployMC/pull/264#issuecomment-7271718989) |
| Japanese post-merge evidence | [PR #264 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/264#issuecomment-7271811990) |
| Post-merge CI at `9e1e8e9` | [46373632185](https://github.com/woxlo1/DeployMC/actions/runs/46373632185), `success`; both `compat` jobs passed |
| Post-merge CodeQL at `9e1e8e9` | [46373632146](https://github.com/woxlo1/DeployMC/actions/runs/46373632146), `success` |
| Post-merge Scorecard at `9e1e8e9` | [46373632176](https://github.com/woxlo1/DeployMC/actions/runs/46373632176), `success` |

Local real-Paper E2E and browser capture remain `NOT RUN`; successful E2E evidence comes only from
CI. Image visual review and OCR were not performed, so asset claims are structural and cryptographic.
The `_e2e` structural check in `verify-all.cjs` never claims that a browser ran. No support tier,
release, full integration suite, in-game command, or real Cloudflare environment is claimed. The
`?state=loading|empty|error` preview contract is preserved, Japanese strings in the UI remain an
AI-assisted draft, D-001 and D-002 are unchanged, and release gates #127-#130 remain open.

## WP-5.1 JAR inspection and validation (issue #72)

WP-5.1 adds a pure Java 8 validation boundary over an in-memory plugin archive. It reads ZIP
central-directory metadata without extraction, recognizes the four closed descriptor families,
checks platform and API compatibility, installed versions, dependencies, hashes, and optional
signatures, and returns bounded deterministic findings. `jar.*` codes stay inside `errors[]` and
have English and Japanese catalog messages. Signature verification requires a host-supplied
verifier; without one the validator fails closed. No built-in verifier or key material is included.

| Command or evidence | Result |
|---|---|
| Contract PR | [#266](https://github.com/woxlo1/DeployMC/pull/266) merged at `a5472ef` on `2026-11-30T08:08:18Z`; two Conventional Commits (`6b9d849`, `a5472ef`) remain on `main` |
| Implementation PR | [#267](https://github.com/woxlo1/DeployMC/pull/267) rebase-merged at `1f8a564` on `2026-11-30T08:51:57Z`; seven Conventional Commits remain individually on `main`: `e05392b`, `74716c4`, `ed052b3`, `c46a141`, `820c355`, `9cf9619`, `1f8a564` |
| Final evidence PR | This PR carries `Closes #72` and owns the status-page updates |
| `git fetch origin main` | Success; contract and implementation bases were current at each push; final evidence branch created from `1f8a564` |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Pass with no violations after a message-only rewrite to wrap over-long commit body lines |
| `node tools/build/verify-all.cjs` | Exit 0; `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, `compat`, and `e2e` |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL` |
| `git diff --check` | Exit 0, no output |
| Java test totals | 700 tests, 0 failures, 0 errors, 1 skipped across api, core, bukkit, standalone, and transport; `JarValidatorTest` 23 tests and `JarValidatorHostileFixturesTest` 7 tests pass |
| Hostile archive evidence | The committed PART 35 corpus is regenerated by `tests/security/hostile-inputs/generate_hostile_inputs.py`, checked against manifest version, count, SHA-256, and byte counts, then fed through the real validator for `zip-slip`, `zip-bomb`, `duplicate-entries`, `duplicate-descriptor`, `encrypted-entry`, and `symlink-entry`; `current.reader` values are not rewritten |
| Contract PR checks | 18/18 required and 21/21 listed checks passed; no failed or pending required check |
| Implementation PR checks | 18/18 required and 21/21 listed checks passed at `2026-11-30T08:51:31Z`; no failed or pending required check |
| Japanese pre-merge verification | [PR #266 verification](https://github.com/woxlo1/DeployMC/pull/266#issuecomment-7272522463); [PR #267 verification](https://github.com/woxlo1/DeployMC/pull/267#issuecomment-7273437716) |
| Japanese post-merge evidence | [PR #266 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/266#issuecomment-7272602886); [PR #267 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/267#issuecomment-7273516661) |
| Post-merge CI at `a5472ef` / `1f8a564` | [46379124180](https://github.com/woxlo1/DeployMC/actions/runs/46379124180) / [46385359026](https://github.com/woxlo1/DeployMC/actions/runs/46385359026), both `success` |
| Post-merge CodeQL at `a5472ef` / `1f8a564` | [46379124387](https://github.com/woxlo1/DeployMC/actions/runs/46379124387) / [46385358959](https://github.com/woxlo1/DeployMC/actions/runs/46385358959), both `success` |
| Post-merge Scorecard at `a5472ef` / `1f8a564` | [46379124772](https://github.com/woxlo1/DeployMC/actions/runs/46379124772) / [46385358969](https://github.com/woxlo1/DeployMC/actions/runs/46385358969), both `success` |

The validator is a core boundary only. Evidence is server-free and fixture-driven: no deployment
engine, REST route, Web UI, running server, Bukkit mock, browser, E2E run, full integration suite,
or in-game command consumed it. The host must supply immutable context and an optional verifier;
full configuration-bound wiring into `ConfigManager`, hash-policy file parsing, and verifier budget
are not implemented. No malware detection, support tier, release, or `v0.6.0` tag is claimed, and
D-001 and D-002 are unchanged.

## WP-5.2 deployment model and persistence (issue #73)

WP-5.2 adds the Java 8 `core.deploy` transaction boundary defined by
`specification/deployment/state-machine.md`. The product model has 19 closed states and 29 closed
transitions with stable reason codes and localized diagnostics. Immutable records serialize to
strict canonical JSON under 1 MiB, reject external control characters and non-integer numbers, and
accept manifest paths only from the sandbox resolver. The record store commits through fault-
injectable atomic writes, idempotency keys are stored only as hashes, and one advisory lock prevents
a second active deployment. A pure recovery planner maps persisted records and bounded observations
to closed plan values without executing side effects. The host-controlled coordinator begins and
reuses deployments, rejects busy and conflicting requests, records validation/snapshots/target
writes, enforces approval and cancellation boundaries, bounds rollback attempts, and persists the
planner decision in history.

| Command or evidence | Result |
|---|---|
| Contract PR | [#269](https://github.com/woxlo1/DeployMC/pull/269) merged at `dda88f2` on `2026-11-30T09:48:20Z`; two Conventional Commits (`b7fd964`, `dda88f2`) remain on `main` |
| Implementation PR | [#270](https://github.com/woxlo1/DeployMC/pull/270) rebase-merged at `63b9301` on `2026-11-30T10:30:35Z`; five Conventional Commits remain on `main`: `cf93ce8`, `9ec01f6`, `ae5507c`, `ea52908`, `63b9301` |
| Final evidence PR | This PR carries `Closes #73` and owns the status-page updates |
| `git fetch origin main` | Success; contract and implementation bases were current at each push; final evidence branch created from `63b9301` |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Pass after a message-only rewrite to wrap over-long commit body lines |
| `node tools/build/verify-all.cjs` | Exit 0; `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, `compat`, and `e2e` |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL` |
| `git diff --check` | Exit 0, no output |
| Java test totals | 732 tests, 0 failures, 0 errors, 1 skipped across the Java modules; state/transition 4, JSON/record 6, persistence 4, recovery planner 7, and coordinator 11 targeted tests pass, and the product model conformance test passes |
| Contract PR checks | 18/18 required and 21/21 listed checks passed; no failed or pending required check |
| Implementation PR checks | 18/18 required and 21/21 listed checks passed at `2026-11-30T10:30:01Z`; no failed or pending required check |
| Japanese pre-merge verification | [PR #269 verification](https://github.com/woxlo1/DeployMC/pull/269#issuecomment-7274705346); [PR #270 verification](https://github.com/woxlo1/DeployMC/pull/270#issuecomment-7275688869) |
| Japanese post-merge evidence | [PR #269 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/269#issuecomment-7274795397); [PR #270 post-merge evidence](https://github.com/woxlo1/DeployMC/pull/270#issuecomment-7275779799) |
| Japanese correction | [PR #270 toolchain-count correction](https://github.com/woxlo1/DeployMC/pull/270#issuecomment-7275816492) records that `verify-all.cjs` listed eight passing toolchains, not seven |
| Post-merge CI at `dda88f2` / `63b9301` | [46394007980](https://github.com/woxlo1/DeployMC/actions/runs/46394007980) / [46400667201](https://github.com/woxlo1/DeployMC/actions/runs/46400667201), both `success` |
| Post-merge CodeQL at `dda88f2` / `63b9301` | [46394008024](https://github.com/woxlo1/DeployMC/actions/runs/46394008024) / [46400667162](https://github.com/woxlo1/DeployMC/actions/runs/46400667162), both `success` |
| Post-merge Scorecard at `dda88f2` / `63b9301` | [46394007999](https://github.com/woxlo1/DeployMC/actions/runs/46394007999) / [46400667160](https://github.com/woxlo1/DeployMC/actions/runs/46400667160), both `success` |

The first implementation-wide run failed one Windows-specific persistence assertion that read the
locked owner-token file while the lock was held. The assertion moved after lock release, and both the
targeted rerun and the subsequent complete verification passed. This is a modeled boundary only:
no staging, target writes, restart orchestration, plugin verification, rollback execution, REST/Web
consumer, platform host, running server, Bukkit mock, browser, E2E run, full integration suite, or
in-game command exercised the model. No support tier, release, or `v0.6.0` tag is claimed, and
D-001 and D-002 are unchanged.

## WP-5.3 staging and application strategy (issue #74)

WP-5.3 adds the Java 8 `core.staging` boundary and records real loaded-JAR runtime evidence on
Paper. Staging resolves a host-supplied request through `SandboxResolver`, verifies the full upload
digest before writing a bounded artifact into a private staging root, atomically commits a canonical
manifest, revalidates the created `.part` before use, and never writes the active target. Application
is a closed four-strategy decision table: `UPDATE_FOLDER`, `RESTART_TIME_SWAP`, `DIRECT_UNLOADED`
only for an authoritatively unloaded target, and `REFUSE`. Data folders are resolved separately and
never touched implicitly.

| Command or evidence | Result |
|---|---|
| Contract PR | [#272](https://github.com/woxlo1/DeployMC/pull/272) rebase-merged at `602d2b2` on `2026-11-30T11:10:11Z`; two Conventional Commits remain on `main` |
| Implementation PR | [#273](https://github.com/woxlo1/DeployMC/pull/273) rebase-merged at `efd6ab9` on `2026-11-30T22:13:37Z`; five Conventional Commits remain individually on `main` |
| Runtime-harness PR | [#280](https://github.com/woxlo1/DeployMC/pull/280) rebase-merged at `124e372` on `2026-12-01T06:50:56Z`; five Conventional Commits remain individually on `main` (`5d64814`, `2292311`, `33ff6d1`, `7b290be`, `124e372`) |
| Final evidence PR | This PR carries `Closes #74` and owns the status-page updates |
| `git fetch origin main` | Success; each implementation branch was current at push, and the final evidence branch was created from `124e372` |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | Exit 0; commit bodies were wrapped to the 120-character limit before push |
| `node tools/build/verify-all.cjs` | Exit 0; `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`, `compat`, and `e2e` |
| `.\\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL` |
| `git diff --check` | Exit 0, no output |
| Java test totals | 758 tests, 0 failures, 0 errors across the Java modules; 21 `core.staging` tests and 5 staging-probe tests pass |
| Offline harness tests | `python -m unittest discover -s tests/compat-matrix -p 'test_*.py'` - 27 tests, `OK` |
| Initial CI failure and fix | Both OS runs first failed with `NoSuchFileException`; the probe ran from its installed distribution while the upload path was relative to the repository. The harness now canonicalizes every probe path and the probe records missing input paths and `IOException` details. No check was weakened; the rerun passed on both OS |
| Real loaded-JAR evidence | [CI 46593641442](https://github.com/woxlo1/DeployMC/actions/runs/46593641442) at `124e372`, `ubuntu-latest` and `windows-latest`, Paper 26.3 build 256, `2026-12-01T06:48:14Z`; both `staging-v1` results were `status=pass` with all 15 checks `true` |
| Contract PR checks | 18/18 required and 21/21 listed checks passed; no failed or pending required check |
| Implementation PR checks | 18/18 required and 21/21 listed checks passed; no failed or pending required check |
| Runtime-harness PR checks | 20/20 listed checks passed after the path fix; no failed or pending required check |
| Japanese pre-merge verification | [PR #272](https://github.com/woxlo1/DeployMC/pull/272#issuecomment-7276630441); [PR #273](https://github.com/woxlo1/DeployMC/pull/273#issuecomment-7293541307); [PR #280](https://github.com/woxlo1/DeployMC/pull/280#issuecomment-7303258618) |
| Japanese post-merge evidence | [PR #272](https://github.com/woxlo1/DeployMC/pull/272#issuecomment-7276757234); [PR #273](https://github.com/woxlo1/DeployMC/pull/273#issuecomment-7293822391); [PR #280](https://github.com/woxlo1/DeployMC/pull/280#issuecomment-7303449576) |
| Post-merge CI at `602d2b2` / `efd6ab9` / `124e372` | [46406777764](https://github.com/woxlo1/DeployMC/actions/runs/46406777764) / [46524923000](https://github.com/woxlo1/DeployMC/actions/runs/46524923000) / [46593641442](https://github.com/woxlo1/DeployMC/actions/runs/46593641442), all `success` |
| Post-merge CodeQL at `602d2b2` / `efd6ab9` / `124e372` | [46406777569](https://github.com/woxlo1/DeployMC/actions/runs/46406777569) / [46524922774](https://github.com/woxlo1/DeployMC/actions/runs/46524922774) / [46593641479](https://github.com/woxlo1/DeployMC/actions/runs/46593641479), all `success` |
| Post-merge Scorecard at `602d2b2` / `efd6ab9` / `124e372` | [46406777791](https://github.com/woxlo1/DeployMC/actions/runs/46406777791) / [46524922859](https://github.com/woxlo1/DeployMC/actions/runs/46524922859) / [46593641603](https://github.com/woxlo1/DeployMC/actions/runs/46593641603), all `success` |

The loaded plugin logged `version=1.0.0` before staging. The real `core.staging` boundary refused a
loaded target advertised as direct-replace-only with `deployments.application-unsupported`, selected
`UPDATE_FOLDER` when the harness declared that capability, and preserved the active digest
`sha256:bd4f60e69505505b1a18916623285d491d3e2048027ec5c89b93cf1a3823eb17`. The harness, not a
DeployMC product path, copied the staged 1.1.0 bytes into `plugins/update/`, cleanly restarted Paper,
observed `version=1.1.0`, confirmed the active digest matched the staged upload, and found no `.part`
leftovers before or after the restart. `inPlaceWriteOpen=allowed` on both OS is a sharing
observation, not a direct-replace claim. No product host apply path, restart command, REST route,
Web UI, CLI command, or in-game command consumed the staging boundary. Folia and all other platform
rows remain `NOT RUN`. No support tier, release, or `v0.6.0` tag is claimed, and D-001 and D-002 are
unchanged.

## PART 40.3 early risk-reduction spikes (issue #118)

The seven spikes required by PART 40.3 are recorded in
[`docs/research/spikes/`](../../docs/research/spikes/README.md). Each record separates observed local
output, source-verified external facts, and work that was not run. Existing ADRs link to the relevant
records without changing their decisions. No spike promotes a platform to a support tier.

Observed local evidence on 2026-11-23:

| Command | Result |
|---|---|
| `powershell -NoProfile -ExecutionPolicy Bypass -File tests/spikes/windows-jar-replacement.ps1` | `replace-open-without-share-delete=fail: MethodInvocationException inner=IOException hresult=0x80070020`; `replace-open-with-share-delete=pass`; target and backup content confirmed; `dotnet=4.0.30319.42000` |
| `python -m unittest discover -s tests/fixtures/log-corpora -p "test_*.py"` | `Ran 6 tests`, `OK` |
| `.\gradlew.bat :transport:test --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL in 4s`; the `FROM-CACHE` marker is recorded as a cached pass, not a newly executed test run |
| `node tools/build/verify-all.cjs --only=web` | `PASS web`; main JS 155,810 bytes, gzip 50,632 bytes, Brotli 44,342 bytes, source map 380,370 bytes |
| `node tools/build/verify-all.cjs --only=java` | `PASS java`; final JAR 4,721,584 bytes, 2,706 classes, max common bytecode 52 |
| `node tools/build/verify-all.cjs` | `PASS web`, `PASS java`, `PASS cli`, `PASS python`, `PASS spec`, `PASS i18n`, `PASS compat` |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL` |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | exit 0 |
| `git diff --check` | exit 0 |

Untested claims remain explicit: no real server opened a JAR, no update-folder swap or proxy install
was run, no Folia scheduler call was compiled or executed, no browser loaded the Web assets, no
Monaco/CodeMirror benchmark ran, and D-001 blocks the supervisor restart test. Official Paper,
Microsoft, and Velocity sources were read with a 2026-11-23 access date in the spike records.

## PART 41 quality reporting (issue #119)

Issue #119 adds [`tools/quality/check.cjs`](../../tools/quality/check.cjs) and
[`docs/development/quality.md`](quality.md). The tool reads existing `web/dist/assets/*.js.gz` and
`plugin/build/libs/DeployMC-0.1.0-SNAPSHOT.jar` artifacts only. It does not build, test, call the
network, or read CI results. All twelve PART 41 areas appear in the deterministic Markdown report;
unmeasured areas are always `NOT MEASURED`. Missing, ambiguous, unreadable, invalid, or over-budget
artifacts fail closed, and `--report <path>` only writes the generated report.

| Command | Result |
|---|---|
| `node --test tools/quality/test/report.test.cjs` | `tests 5`, `pass 5`, `fail 0` |
| `node tools/quality/check.cjs` | exit 0; Web main JS gzip `50632 bytes <= 60000 bytes` PASS; plugin JAR `4721584 bytes <= 5500000 bytes` PASS; `Unmeasured PART 41 areas: 11` |
| `node tools/build/verify-all.cjs` | `PASS web`, `PASS java`, `PASS cli`, `PASS python`, `PASS spec`, `PASS i18n`, `PASS compat` |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL` |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | exit 0 |
| `git diff --check` | exit 0 |

Only the two budgets derived from the #118 local measurements are enforced. No coverage report, E2E
result, static-analysis baseline, startup or idle profile, API breaking-change check, docs link/key
checker, i18n gate result, flakiness history, CI regression gate, product code, user-facing string,
or required-check change was added by this issue.

## PART 39 specification change control (issue #120)

Issue #120 adds [`docs/development/spec-errata.md`](spec-errata.md). It seeds `E-001` for the
WP-1.9 authentication correction, defines the reviewed `spec/<description>` branch workflow, and
requires recorded owner approval for changes that weaken security, remove deliverables, or alter
legal or licensing terms. `project-status.md` now makes the eight-check milestone consistency audit
mandatory and requires `NOT RUN`, `NOT IMPLEMENTED`, issue links, or a `spec/` PR for every gap.
No requirement may be silently ignored or waived by assumption.

| Command | Result |
|---|---|
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | exit 0 |
| `node tools/build/verify-all.cjs` | `PASS web`, `PASS java`, `PASS cli`, `PASS python`, `PASS spec`, `PASS i18n`, `PASS compat` |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL` |
| `git diff --check` | exit 0 |

This is a documentation-only change. No product code, CI behavior, user-facing string, or required
check changed, and no specification requirement was weakened or removed.

## PART 40.4 dependency policy (issue #123)

Issue #123 adds [`docs/development/dependency-policy.md`](dependency-policy.md) and links it from
[`docs/development/ci.md`](ci.md). The policy defines dependency selection criteria, pinning sources
of truth, review gates, routine updates with guarded auto-merge, time-limited exemptions, advisory
verification against official sources, severity-based response expectations, containment through
disclosure, and security fixes on release branches. It stays consistent with `SECURITY.md`,
`GOVERNANCE.md`, the fail-closed CI dependency review, and the authentication model. Official GitHub
sources were checked with a 2026-11-23 access date and are listed in the document.

The policy explicitly records current gaps instead of claiming controls that do not exist: no Gradle
dependency verification metadata, no Python development lockfile, no SBOM/signing/provenance
pipeline, no exercised release branch, and no custom auto-merge enforcement workflow. No Dependabot
pull request, advisory, or repository setting was changed by this issue. Issue #123 closed at
`2026-11-24T07:29:03Z`; #121 is complete, and #122 remains the issue for advisory remediation.

| Command | Result |
|---|---|
| `git fetch origin main` | exit 0; `origin/main` at `d0689901fdde1b7045dceba8348683398c5ece30` |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | exit 0 |
| `node tools/build/verify-all.cjs` | `PASS web`, `PASS java`, `PASS cli`, `PASS python`, `PASS spec`, `PASS i18n`, `PASS compat` |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL`, `75 actionable tasks: 75 up-to-date` |
| `git diff --check` | exit 0 |

## PART 40.5 Dependabot triage (issue #121)

Issue #121 records the individual triage of open Dependabot pull requests #23-#39 in
[`dependabot-triage.md`](dependabot-triage.md), following the
[dependency policy](dependency-policy.md). For every pull request, the observed check states,
failing-job logs, auto-merge state, official upstream sources accessed 2026-11-24, and one
classification are recorded. The result is 3 `SAFE_TO_MERGE` (#24, #36, #38), 2
`BREAKING_CHANGE_REVIEW` (#28, #31), and 12 `KEEP_OPEN_FAILING` (#23, #25, #26, #27, #29, #30,
#32, #33, #34, #35, #37, #39). No pull request was superseded. #27 and #35 are close candidates
requiring owner decision because JUnit 6 requires JVM 17+ while this project targets Java 8;
open decisions are tracked in [decisions-pending.md](decisions-pending.md#open).

The merge candidates still need a rebase to current `main` and a fresh full required-check run.
Compatibility contexts were absent from several 18-check heads, so those green rows are not claims
that the full required set passed. No bulk merge, gate change, or auto-merge change was made.

| Command | Result |
|---|---|
| `git fetch origin main` | exit 0; `origin/main` at `671a702e5cb8ee3c965f59461df1a43dcabfe53e` |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | first run failed `body-max-line-length`; the commit body was shortened and the final run exited 0 |
| `node tools/build/verify-all.cjs` | `PASS web`, `PASS java`, `PASS cli`, `PASS python`, `PASS spec`, `PASS i18n`, `PASS compat` |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL`, `75 actionable tasks: 75 up-to-date` |
| `git diff --check` | exit 0 |

This is documentation-only local evidence: no product code, CI workflow, branch protection,
required check, dependency manifest, lockfile, Dependabot pull request, advisory, or repository
setting changed. No running server, browser, E2E run, full integration suite, or in-game command was
used. CI remains the merge authority.

## PART 40 dependency advisory remediation (issue #122)

Issue #122 remediates the advisories observed on the repository Security tab. The owner approved a
full remediation attempt, including major upgrades, while keeping Dependabot pull requests #23-#39
untouched under D-009. [`advisory-remediation.md`](advisory-remediation.md) records all 37 unique
GHSA records from the 57 open pre-remediation alerts, the canonical sources checked on 2026-11-24,
the resolved versions, compatibility notes, and final Security-tab state. PR #217 was rebase-merged
at `9be2fa0` on 2026-11-24T08:37:26Z with passing CI, CodeQL, and Scorecard, but the post-merge
Security recheck still found 3 open alerts. Issue #122 was reopened at 2026-11-24T08:42:28Z. PR #218
from `deps/122-residual-alerts` upgraded Web Vite `6.4.4 -> 6.4.5`, replaced the `@asyncapi/cli`
spec-tool wrapper with direct `@asyncapi/parser` validation so the bundled `npm` tree was removed,
and reduced the spec overrides to `jsonpath-plus` and `minimatch`. PR #218 was rebase-merged at
`ba22d03` on 2026-11-24T09:04:00Z with passing CI, CodeQL, and Scorecard. Issue #122 closed at
2026-11-24T09:04:02Z; the final Security-tab recheck at 2026-11-24T09:08:12Z reported 61 `fixed`,
0 `open`, and 1 `auto_dismissed`. CI remains the merge authority.

| Command | Result |
|---|---|
| `git fetch origin main` | exit 0 |
| `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` | exit 0 |
| `node tools/build/verify-all.cjs` | `PASS web`, `PASS java`, `PASS cli`, `PASS python`, `PASS spec`, `PASS i18n`, `PASS compat` |
| `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` | `BUILD SUCCESSFUL`, `75 actionable tasks: 75 up-to-date` |
| `git diff --check` | exit 0 |
| `cd web && pnpm lint` | exit 0 |
| `cd web && pnpm format:check` | `All matched files use Prettier code style!` |
| `cd web && pnpm test` | 5 files and 37 tests passed with Vitest 4.1.12 |
| `cd web && pnpm build` | Vite 6.4.5 build succeeded; 2 gzip and 2 Brotli assets precompressed |
| `cd tools/spec && npm ci` | exit 0; `found 0 vulnerabilities` |
| `cd tools/spec && npm ls npm --all` | empty tree; bundled `npm` is absent |
| `cd tools/spec && npm run lint` | OpenAPI, AsyncAPI, config, and state-machine lint passed |
| `cd tools/spec && npm test` | 17 tests passed, 0 failed |
| Post-merge CI / CodeQL / Scorecard for `ba22d03` | runs 45361654341 / 45361654346 / 45361654342 all `success` |
| Final Security-tab recheck | 62 total, 61 `fixed`, 0 `open`, 1 `auto_dismissed` at 2026-11-24T09:08:12Z |

No product code, CI gate, branch protection, user-facing string, or localization catalog changed.
No existing Dependabot pull request was merged, closed, rebased, approved, or had auto-merge changed.
No accepted-risk exemption was created. No server, browser, E2E run, full integration suite, or
in-game command was used.

## Summary

DeployMC is **pre-alpha**. The repository contains documentation, specifications, architecture
records, buildable skeletons for each language, a source-complete Bukkit-family adapter, an
embedded Netty HTTP/WebSocket transport with server-free integration tests, a classpath-only
static asset handler for the built Web UI, a Java configuration loader with schema validation,
migrations, safe reload, and fail-closed property tests, a server-side plugin message i18n
runtime, an automated final-JAR packaging verifier, and host-provisioned bearer tokens enforced by
a fail-closed HTTP/WebSocket gate. WP-3.1 adds the final request-level authenticator boundary and an
explicit immutable `AuthContext` carried into HTTP and WebSocket handlers instead of thread-local
identity.
A WP-1.8 smoke run has now observed the plugin enabling on a real Paper server, the localized
startup banner, authenticated `/api/v1/server`, a conflicting-library fixture loading alongside
DeployMC, and a clean explicit disable with Netty threads released. This is smoke evidence, not a
support tier or a full feature validation. The transport rejects every route except `/healthz`,
`/readyz`, and authenticated handlers without a valid token. Implemented handlers are
`GET /api/v1/server`, the WP-2.6 file/validation routes, the six WP-2.6 snapshot routes, the
authenticated doctor route, the opt-in authenticated metrics route, and the authenticated audit
query, export, and verify routes; deployment and console resources still have no handlers.
`/api/v1/server/doctor` serves a redacted report from a
server-free `DoctorService`. Structured request logging is selected by configuration, and metrics
are dispatched only when `observability.metrics.enabled` is true. No running server, browser, E2E
run, or in-game command has exercised these PART 36 routes; the Web doctor panel is build-verified
only. Other PART 36 areas remain specification or fixture contracts. The first PART 35 fixture stage adds
a source-built `DeployMCTestA` plugin with 1.0.0 and 1.1.0 JARs, but no harness or server run consumes
it yet. PR #174 squash-merged that stage at
`bdcd64a6a329ce9c3c37a541ee850137d44b30d9` on `2026-11-22T02:56:30Z`. The verification comment is at
<https://github.com/woxlo1/DeployMC/pull/174#issuecomment-7073079151>, and the post-merge evidence
comment is at <https://github.com/woxlo1/DeployMC/pull/174#issuecomment-7073263008>. Post-merge `main`
runs passed: CI [44978349816](https://github.com/woxlo1/DeployMC/actions/runs/44978349816), CodeQL
[44978349824](https://github.com/woxlo1/DeployMC/actions/runs/44978349824), and Scorecard
[44978349870](https://github.com/woxlo1/DeployMC/actions/runs/44978349870). No running server,
harness, full integration suite, E2E run, Web UI, or in-game command consumed the fixtures.
The WP-2.1 sandbox resolver, protected-path rules, and security
corpus are implemented, and WP-2.2 `core.files` resolves every request path through that resolver.
The WP-2.6 file/validation adapter consumes the resolver and file service behind the token gate, but
has only server-free tests; no running server or UI consumes it. The merged WP-2.3 snapshot store
contract has a Java 8 `core.snapshot` implementation with content-addressed blobs, atomic metadata,
restore-first reversibility, retention, verify/repair, conservative GC, and a single-instance lock.
The WP-2.6 snapshot adapter consumes that store behind the same token gate, with server-free tests
only. The WP-2.4 contract has a Java 8 `core.diff` implementation for bounded line, word, YAML/JSON
semantic, and JAR metadata results; the snapshot diff route consumes it. No running server, UI, or
in-game command consumes these routes, and there is no application-level one-click restore. The WP-2.5
contract now has a Java 8 `core.validation` implementation with bounded YAML, JSON, TOML, and
properties validators, a deterministic registry, and a fail-closed save-time gate wired into
`core.files`. The WP-2.6 file/validation adapter calls the registry for the validate endpoint and the
save gate on writes, but no running server or UI consumes it. WP-3.1 provides the authentication
boundary and a uniform 403 denial path; WP-3.4 adds the RBAC engine, WP-3.5 adds the fail-closed
audit store and console verification, and WP-3.6 adds bounded transport protections for effective
peers, rate limits, Origin checks, body limits, and token-mode lockout. WP-4.1 adds a hash-routed
Web shell with loading/empty/error states for every inventory screen; WP-4.2 adds generated
REST/WebSocket clients with in-memory auth and cache state; and WP-4.3 connects the file explorer to
the authenticated file REST operations. The Doctor and file explorer screens are API-connected; no
other live screen consumes the new client state, no product event publisher emits to the WebSocket
client, and the packaged Web UI has not been rendered in a browser. There is still no deployment
engine.
The WP-1.5 command surface, WP-1.6
message runtime, and WP-1.9 token command still have only server-free tests beyond the smoke path.

## Verified working today

These were actually run, not just written. Commands are the ones documented in
[AGENTS.md](../../AGENTS.md) and [CONTRIBUTING.md](../../CONTRIBUTING.md).

| Area | What is verified | How |
|---|---|---|
| Java build | Multi-project Gradle build, JDK 21 toolchain, `--release 8`, class-file version check | `.\gradlew.bat build verifyJava8` |
| Java unit tests | 670 tests across all modules, including fake SPI, Bukkit, standalone, transport, static asset, configuration, command, i18n runtime, token store, authenticator, request-boundary authentication, provisioner, auth gate, RBAC, web protections, sandbox resolver/corpus/fuzz/manifest, file operation, snapshot store, diff engine, validation, file/validation REST adapter, snapshot REST adapter, audit store/routes/recorder, doctor, observability, and self-protection cases | Gradle `test` tasks; JUnit XML: 670 tests, 0 failures, 0 errors, 1 skipped |
| Core value objects | `SemanticVersion`, `PlatformCapabilities`, `CapabilityKeys`, `CapabilityDefinition`, `CapabilityCatalog`, SPI value types | Compile and unit tests |
| SPI interfaces | `PlatformAdapter`, `PlatformScheduler`, `ConsoleBridge`, `ServerController`, `PluginInspector`, `MessageSink`, and value types | Compile and fake-platform tests |
| Bukkit adapter | Generated `plugin.yml` with `/deploymc` and operator-only permissions, `JavaPlugin` entry point, config-driven startup, SPI bridge, version detection, startup banner, capability map, task cleanup, localized command handler, tab completion, per-sender i18n, console-only token creation, audit lifecycle/mutation/console wiring, and transport start/stop wiring | `.\gradlew.bat :platform:bukkit:test`; 99 Bukkit tests, 0 failures, plus the WP-1.8 real-server smoke below. In-game commands are still not exercised |
| Distribution JAR | Shadow JAR contains the generated descriptor, entry point, message catalogs, 230 relocated SnakeYAML classes, relocated Netty, configuration schema and default template, and `deploymc-web/` assets with precompressed variants; no Spigot, unrelocated Netty/YAML, or multi-release entries | ZIP entry inspection of `plugin/build/libs/DeployMC-0.1.0-SNAPSHOT.jar` |
| Plugin JAR verification | `:plugin:verifyPluginJar` fails on out-of-namespace classes, malformed or manifest-less multi-release entries, missing versioned bases, duplicate entries/classes, service entries outside the namespace, or common-path bytecode above major 52; CI reports the size | Production JAR plus 12 positive/negative fixture JARs |
| Embedded transport | Netty 4.1.141.Final HTTP/WebSocket lifecycle, limits, Host/Origin hooks, request IDs, redacted logging, security headers, graceful shutdown, bounded WebSocket queues, static asset delivery, and a fail-closed token gate with health exceptions | `NettyTransportServerTest`: 11 tests; `StaticAssetHandlerTest`: 12 tests; `AuthenticationGateTest`: 5 tests; 0 failures |
| Web build | React 18 + TypeScript 5.7 + Vite 6 build, lint, format, Vitest, and gzip/Brotli precompression | `pnpm lint`, `pnpm format:check`, `pnpm typecheck`, `pnpm test` (121 tests in 20 files), `pnpm build` |
| CLI skeleton | Rust 2021 workspace with `clap`; format, clippy, tests, build | `cargo fmt --check`, `cargo clippy`, `cargo test`, `cargo build` |
| Python SDK skeleton | `pyproject.toml`, ruff, format, mypy strict, pytest | `ruff check`, `ruff format --check`, `mypy`, `pytest` |
| i18n checker | ICU subset parser, placeholder/plural validation, catalog drift status | `node --test tools/i18n/test/check.test.cjs`, `tools/i18n/check` |
| Specification lint | OpenAPI and AsyncAPI validation, config example against JSON Schema, deployment transition graph checks | `npm ci && npm run lint && npm test` in `tools/spec/` |
| One-command local verification | All seven toolchains above run from a single command; each reports `PASS`/`FAIL` | `node tools/build/verify-all.cjs` — verified on this Windows host: all seven reported `PASS` |
| CI | Seven workflows (CI, lint, CodeQL, dependency review, Scorecard, Labels, Fuzz), including the `Spec` job, plugin JAR size report, compatibility matrix jobs on Ubuntu and Windows, and scheduled sandbox fuzzing on both hosts | GitHub Actions runs on `main` |
| Research documents | Naming check, competitive analysis, license comparison, Bukkit descriptor baseline, measured transport spike, and SnakeYAML selection with source links and access dates | `docs/research/*.md` |
| Configuration loader | Safe YAML parsing, schema validation, timestamped migration backup, atomic writes, immutable `ConfigView`, safe reload, localized diagnostics, and 250 deterministic fail-closed mutations | 53 `core` tests, full build, Java 8 check, and JAR inspection |
| WP-2.1 sandbox resolver | Canonical resolver with an injectable file-system boundary, resolver-only `SandboxPath`, host-controlled policy, Windows name rules on every host, default reparse-point rejection, root revalidation, post-open file-key checks, protected/deny globs, and localized rejections | 16 sandbox tests (15 passed, 1 skipped locally without symlink privileges), full Gradle build, Java 8 check, all-toolchain verification, and the 2,736-payload corpus plus seeded fuzz test |
| WP-2.2 file operations | Sandboxed list/stat/read/range/download/create/mkdir/write/upload/move/delete, SHA-256 full-file revisions, same-directory temporary writes with one atomic commit, revision and file-identity conflict checks, host-controlled limits, explicit recursive-delete confirmation, and a fail-closed snapshot boundary | 24 new file-operation tests, full Gradle build (205 Java tests), Java 8 check, all-toolchain verification, spec lint, and i18n check |
| WP-2.3 snapshot specification | Normative `.deploymc/history/` layout, format 1, immutable blobs, atomic metadata/index writes, stable snapshot ids, restore-first reversibility, retention, GC preconditions, verify/repair, and single-instance lock | `npm run lint` and `npm test` in `tools/spec` (14 tests); post-merge CI, CodeQL, and Scorecard at `879bdc5` |
| WP-2.3 snapshot store | Java 8 `core.snapshot` implementation of format-1 JSON records, SHA-256 blob deduplication, sandbox-root validation, restore-first reversibility, retention, verify/repair, conservative GC, and `data.lock`; 46 localized diagnostic keys in English/Japanese | 25 focused snapshot tests in a 230-test Gradle build, Java 8 bytecode check, all-toolchain verification, spec lint, and i18n check |
| WP-2.4 diff specification | Normative 2 MiB textual cap, stable line/word/semantic/JAR result envelope, deterministic ordering, fallback rules, and `diff.*` error codes | `npm run lint` and `npm test` in `tools/spec` at the merged contract stage |
| WP-2.4 diff engine | Java 8 bounded Myers line diff with word segments, hardened YAML/JSON key-path diff with text fallback, metadata-only ZIP/JAR descriptor diff, sorted stable notes, and exact 2 MiB boundary handling | 31 focused `DiffEngineTest` cases, full Gradle build (261 Java tests), Java 8 bytecode check, all-toolchain verification (`PASS` for all seven toolchains), spec lint, and i18n check |
| WP-2.5 validation specification | Normative validator result model, stable validation codes, format profiles, registry precedence, save-time gate, endpoint result shape, and byte-preserving YAML scalar edit contract | `npm run lint` and `npm test` in `tools/spec`; ADR-0016 and `specification/validation/content-validation.md` |
| WP-2.5 validation engine | Java 8 `core.validation` with bounded YAML/JSON/TOML/properties validators, strict UTF-8 decoding, stable issue codes and pointers, deterministic registry precedence, fail-closed save-time gate in `core.files`, and byte-preserving YAML scalar edits | 27 focused validation tests, full Gradle build, Java 8 bytecode check, all-toolchain verification, spec lint, and i18n check |
| WP-2.6 file/validation adapters | Eight authenticated file/validation routes with Problem Details `errors[]`, strict bounded request JSON, localized findings, ETag/`If-Match`, byte ranges, cursor pagination, and a host-wired `FileApiRuntime` that opens/closes the snapshot store | 14 focused transport tests, 8 focused Bukkit tests, full Gradle `build verifyJava8`, i18n, and `git diff --check`; no running-server smoke or UI integration |
| WP-2.6 snapshot adapters | Six authenticated snapshot routes for history listing, metadata, exact content with ranges, bounded diff, reversible restore, and host-retention prune; opaque ids, quoted ETags, authenticated restore actors, stable localized codes, and no host paths in errors | 12 focused transport tests, 3 core snapshot cases, 1 gate identity test, 2 Bukkit routing/runtime assertions, full Gradle `build verifyJava8`, all-toolchain verification, i18n, and `git diff --check`; no running-server smoke or UI integration |
| WP-2.6 snapshot specification | Six authenticated snapshot routes for history listing, metadata, exact content, bounded diff, reversible restore, and host-retention prune, with opaque ids, ETags, ranges, path-scope notes, and stable error mapping | Merged in PR #170 at `bf82e26`; pre-merge `npm run lint` and `npm test` in `tools/spec` passed, as did post-merge CI, CodeQL, and Scorecard; adapters implemented afterward |
| WP-1.5 commands | `/deploymc status|reload|doctor|token`, permission nodes, config-driven startup, console-only token stub, limited doctor, and English/Japanese command catalogs | 42 server-free Bukkit tests, full build, Java 8 check, generated descriptor and JAR inspection |
| WP-1.6 i18n runtime | Per-key sender/server/English fallback, named placeholders, diagnostics, reflective sender locale detection, and legacy color formatting | 50 server-free Bukkit tests, full build, Java 8 check, and `node tools/i18n/check` |
| WP-1.9 authentication foundation | Host-provisioned SHA-256 token records, constant-time verification, expiry, fail-closed HTTP/WebSocket gate, health exceptions, localized 401 Problem Details, and one-time token creation | 11 core auth tests, 5 route-enumeration and gate tests, 63 Bukkit tests, full build, Java 8 check, and `node tools/build/verify-all.cjs` |
| WP-3.1 auth framework | Final `Authenticator` and `AuthenticationRequest` boundary, fail-closed `AuthenticationFilter`, immutable async-safe `AuthContext`, bounded `Identity` claims/attributes, context-carrying HTTP and WebSocket requests, and uniform detail-free 401/403 Problem Details with localized `rbac.denied` | 16 new core auth tests, an expanded `TokenAuthenticatorTest`, and 5 embedded-socket transport tests; full build reports 495 tests with 0 failures, 0 errors, 1 skipped; all-toolchain verification and post-merge CI/CodeQL/Scorecard passed; no server or RBAC engine |
| WP-3.2 Cloudflare Access verifier | RS256-only `kid`-keyed JWT verification, bounded JWKS cache with ETag revalidation and bounded stale-while-error, fail-closed unavailability, closed diagnostics, host startup wiring, 401/503 problem mapping, and a redacted 14th doctor check | 11 committed JWT vectors through the product verifier, cache/rotation/staleness tests, transport and Bukkit wiring tests, full build reporting 516 tests with 0 failures, 0 errors, 1 skipped; all-toolchain verification and post-merge CI/CodeQL/Scorecard passed; no real Cloudflare tenant, running server, or in-game command |
| WP-3.3 token and one-time-token modes | Normative token record/command/one-time contract; SHA-256 token storage with scopes, revocation, last-used persistence, fail-closed metadata writes and closed auth mappings; loopback-only in-memory one-time runtime with bounded TTL and attempts; console create/revoke/list with TTL clamping and tab completion | Specification checker 19 tests; server-free core, transport, and Bukkit command tests; merged tree reports 544 Java tests with 0 failures, 0 errors, 1 skipped; all 18 required checks for each of PR #228, #229, and #230 plus post-merge CI/CodeQL/Scorecard passed; no running server or in-game command |
| WP-3.4 RBAC engine | Closed 23-permission registry, immutable policy snapshots with sandbox path scopes, owner-derived token scope narrowing, reserved `local-onetime` identity, centralized REST/WebSocket gate, authenticated `/api/v1/me`, redacted 15th doctor check, and console `--owner`; invalid reload denies all and WebSocket permission loss closes with 4403 | Contract PR #232 at `4bd654b`; implementation PR #233 at `ca1d070`; this final evidence PR; server-free core/transport/Bukkit tests, 599 Java tests, all-toolchain verification, i18n, all 18 required checks, post-merge CI/CodeQL/Scorecard, and CI Paper smoke on Ubuntu/Windows; no local running server or in-game command |
| WP-3.6 web protections | Trusted-peer effective address parsing with bounded forwarded chains, per-peer/per-identity/auth-failure buckets, role-lowered identity budgets, redacted rate headers, token-mode lockout, exact WebSocket Origin checks, endpoint body limits, and localized Problem Details | Contract PR #241 at `1cffb46`; implementation PR #242 rebase-merged at `d36db83` with six Conventional Commits; this final evidence PR; 6 effective-peer, 5 Origin, 3 lockout, 3 config, 10 rate-limit, and 6 embedded-socket enforcement tests plus core role-limit tests; 670 Java tests in the merged tree; all-toolchain verification; 18/18 required checks; post-merge CI/CodeQL/Scorecard; no running server or Web UI consumer |
| WP-3.7 security documentation | Finalized v1 threat model, normative secure-deployment contract, Cloudflare Tunnel example with official sources and placeholder-only config, administrator hardening guide, and seven-check readiness checklist | Implementation PR #244 rebase-merged at `0c6d70b` with five Conventional Commits; 18/18 required checks; post-merge CI/CodeQL/Scorecard passed; all seven local toolchains `PASS`; no Cloudflare or running-server verification |
| WP-4.1 Web UI shell | Hash routes for all 11 inventory screens with loading/empty/error previews and an invalid-route view, sidebar/header/content/status layout, light/dark/system design tokens, shortcut framework with focus-trapped help, catalog-key-only toasts, and a redacted error boundary with `req_…` ids | Implementation PR #246 rebase-merged at `1b16590` with three Conventional Commits; 62 Web tests in 10 files; lint, format, build, all seven toolchains `PASS`, 19/19 PR checks and post-merge CI/CodeQL/Scorecard passed; jsdom-only, no browser rendering; Doctor panel was the only API-connected screen at this stage |
| WP-4.2 API client and state | Generated OpenAPI/AsyncAPI modules with spec-lint drift checks, generated-operation REST client, strict identity parsing, identity-scoped bounded query cache, in-memory bearer state with 401 clearing, conflict notice, and reconnect/gap-aware WebSocket client | Implementation PR #248 rebase-merged at `eda9ceb` with six Conventional Commits; 98 Web tests in 17 files; spec 30 tests; lint, format, all seven toolchains `PASS`, 18/18 required PR checks and post-merge CI/CodeQL/Scorecard passed; jsdom/fake-socket only, no live consumer at this stage; WP-4.3 later uses its REST boundary |
| WP-4.3 file explorer | Strict sandbox-relative file REST boundary, lazy-loaded virtualized tree, breadcrumbs, bounded filename search, multi-select, file-type icons, confirmed create/rename/delete, drag-and-drop moves with ETag conflicts, server-explained restriction badges, and cancelable uploads with local read progress | Implementation PR #250 rebase-merged at `8b99a23` with five Conventional Commits; 121 Web tests in 20 files; lint, format, typecheck, all seven toolchains `PASS`, 18/18 required PR checks and post-merge CI/CodeQL/Scorecard passed; jsdom/fetch-mock only, no browser or running server |
| WP-4.4 editor | Bounded UTF-8 text boundary, same-origin lint worker with fallback, closed presence counts, plain `textarea`, server-authoritative validation, revision-checked save, read-only decisions, manual conflicts, and unsaved-change guards | Implementation PR #252 rebase-merged at `8b8117b` with eight Conventional Commits; 150 Web tests in 27 files; lint, format, typecheck, all seven toolchains `PASS`, 18/18 required PR checks and post-merge CI/CodeQL/Scorecard passed; worker chunk built; jsdom/fetch-mock/fake socket only, no browser or running server |
| WP-1.8 compatibility harness | Official pinned Paper download with checksum verification, Java 25 headless start, host-provisioned token, authenticated `/api/v1/server`, conflicting Netty fixture, before/after-disable thread dumps, logs, and clean teardown | 14 offline harness tests, `node tools/build/verify-all.cjs`, a real local Paper 26.3 build 256 smoke run, and passing CI smoke entries on Ubuntu and Windows at `839b789`; no support tier |
| PART 35 fixture stage 1 | Test-only `DeployMCTestA` plugin with stable identity, generated 1.0.0/1.1.0 descriptors and configs, enable/config/`/dmctest` signals, and Java 8 bytecode | Targeted clean build produced both JARs; ZIP descriptor/config and class major 52 inspected; CI-style `build verifyJava8` stored a configuration cache entry after the descriptor tasks were made cache-safe; PR #174 merged at `bdcd64a` with post-merge CI/CodeQL/Scorecard pass; no running server or harness use |
| PART 35 broken-enable fixture | Test-only `DeployMCTestBrokenEnable` plugin that saves its config and throws during `onEnable` with stable test signals | Targeted clean build produced the JAR; ZIP descriptor/config and class major 52 inspected; PR #176 merged at `7c2100e` with post-merge CI/CodeQL/Scorecard pass; no running server, harness, or rollback execution |
| PART 35 broken-descriptor fixture | Test-only `DeployMCTestBrokenDescriptor` JAR with a generated `plugin.yml` that omits the required `main` entry | Targeted clean build produced the JAR and compiled test class; descriptor omission and class major 52 inspected; PR #177 merged at `2508043` with post-merge CI/CodeQL/Scorecard pass; no validation run, server, or harness use |
| PART 35 slow-enable fixture | Test-only `DeployMCTestSlowEnable` plugin that sleeps during `onEnable`, with config/system-property delay injection and a 30s default | Targeted clean build produced the JAR; descriptor/config and class major 52 inspected; PR #178 merged at `a03435` with post-merge CI/CodeQL/Scorecard pass; no timeout test, server, or harness execution |
| PART 35 dependency fixture | Test-only `DeployMCTestDependency` plugin whose descriptor declares the absent hard dependency `DeployMCTestMissingDependency` | Targeted clean build produced the JAR; descriptor dependency entry and class major 52 inspected; PR #180 merged at `4bcf20f` with post-merge CI/CodeQL/Scorecard pass; no dependency warning test, server, or harness execution |
| PART 35 conflicting-library alignment | `DeployMCTestConflictingLibs` shadow JAR with unrelocated Netty 4.1.100.Final and canonical harness registry constants | Targeted clean shadow build produced the canonical JAR; ZIP descriptor, canonical class, 2,988 unrelocated Netty classes, and class major 52 inspected; offline harness suite grew to 15 passing tests; PR #181 merged at `fd92cd0` with post-merge CI/CodeQL/Scorecard pass; no running server or full harness execution |
| PART 35 log-noise fixture | Test-only `DeployMCTestLogNoise` plugin that emits all Java logging levels at config/system-property tick rates and cancels its tasks on disable | Targeted clean build produced the JAR; ZIP descriptor, seven config rates, and class major 52 inspected; PR #182 merged at `9b20b36` with post-merge CI/CodeQL/Scorecard pass; no backpressure test, server, or harness execution |
| PART 35 wrong-platform fixture | Test-only JAR with a Velocity `velocity-plugin.json` descriptor and no Bukkit `plugin.yml` | Targeted clean build produced the JAR; Velocity descriptor, absence of `plugin.yml`, and class major 52 inspected; PR #184 merged at `4819195` with post-merge CI/CodeQL/Scorecard pass; no validator run, server, or harness execution |
| PART 35 traversal per-OS expectations | Versioned `corpus-manifest.properties` with schema/corpus versions, SHA-256 digests, nine categories, and a per-OS override mechanism; all current outcomes are `os=all` because the resolver applies Windows rules on every host | Generator regenerated byte-identically with 2,736 reject and 29 allow payloads decoded identically to the prior corpus; 19 sandbox tests (18 passed, 1 skipped), 3 Python determinism tests, and the full local toolchain check passed; PR CI corpus tests passed on Ubuntu and Windows; PR #185 merged at `3b85de8` with post-merge CI/CodeQL/Scorecard pass; no scheduled fuzz run, server, or harness execution |
| PART 35 JWT vectors and mock JWKS | Versioned 11-vector corpus with fixed throwaway RSA keys generated only in memory, two public JWKS documents, a SHA-256 manifest, and a localhost-only dynamic-port mock server with rotation and 503 states | Generator regenerated byte-identically; 5 Python tests passed locally and in PR CI on Ubuntu and Windows; full local toolchain check passed; PR #187 merged at `ce4fdc7` with post-merge CI and Scorecard pass and CodeQL pass after a Maven Central 429 retry; no product JWT verifier, server, or external JWKS endpoint exercised |
| PART 35 hostile archive and YAML inputs | Versioned manifest-pinned corpus with six generated archives (zip-slip, 8 MiB fixed-Huffman zip bomb, duplicate entries, duplicate descriptors, real ZipCrypto entry, symlink entry) and four generated YAML documents (depth, aliases, large scalar, many nodes); binaries stay in ignored/temporary output | Generator regenerated byte-identically; 4 Python tests passed locally and in PR CI on Ubuntu and Windows; full local toolchain check passed; PR #189 merged at `49f300a` with post-merge CI/CodeQL/Scorecard pass; ZIP current-reader values are static source review and YAML product checks were not executed; no product validator, server, or integration consumer exercised |
| PART 35 log corpora | Versioned manifest-pinned UTF-8 corpora for multi-line stack traces, ANSI/OSC control sequences, boundary and 65,536-code-point lines, and unusual Unicode; generated at test time with no committed log text | Generator regenerated byte-identically; 6 Python tests passed locally and in PR CI on Ubuntu and Windows; full local toolchain check passed; PR #191 merged at `2a253a1` with post-merge CI/CodeQL/Scorecard pass; `current.consumer=not-implemented` reflects that no product console log consumer exists; no server, console endpoint, Web UI, or rendering code exercised |
| PART 35 config corpora | Seven small committed YAML fixtures for current valid, warning-only valid, invalid enum, invalid maximum, legacy version 0, future version 2, and missing version | Generator regenerated byte-identically; 4 Python tests and one Java test covering all seven fixtures passed locally and in PR CI on Ubuntu and Windows; full local toolchain check passed; `ConfigCorpusTest` exercises `ConfigValidator` and `ConfigManager` with no server or host configuration; PR #193 merged at `2b6d0f5` with post-merge CI/CodeQL/Scorecard pass |
| PART 35 large directory trees | Generated 388-file ASCII tree with 27 directories, a 12-level chain, a 209-character filename, and two 64 KiB binary files; generated output stays in ignored/temporary directories | Generator regenerated byte-identically; 4 Python tests passed locally and in PR CI on Ubuntu and Windows; full local toolchain check passed; manifest pins counts, depth, total bytes, and content digest; PR #195 merged at `3087abc` with post-merge CI/CodeQL/Scorecard pass; `current.listing.consumer=not-implemented` reflects that no product listing API or performance benchmark consumed the tree |
| PART 35 cross-implementation filter vectors | Versioned ASCII JSON manifest with 24 accepted/rejected expressions, canonical ASTs, fixed evaluation context, stable rejection codes, and declared limits | Generator regenerates byte-identically; 7 Python tests passed locally and in PR CI on Ubuntu and Windows; full local toolchain check passed; PR #197 merged at `9b7b5ee` with post-merge CI/CodeQL/Scorecard pass; `consumerStatus=not-implemented` for Java, TypeScript, and Rust because no product filter parser or evaluator exists; no parity claim |
| PART 33 file-safety suites | 24 tests for `SandboxResolver`, `FileOperationsService`, `YamlValidator`/`ValidatorRegistry`, `DiffEngine`/`DiffLimits`, and the hostile-input manifest | PR #199 merged at `0b83150` with post-merge CI/CodeQL/Scorecard pass; 24 `:core:test --tests '*Contract*'` tests PASSED locally; suites renamed in PR #220 to drop work-package labels from filenames; documented gaps recorded as `NOT IMPLEMENTED`; no server, UI, or E2E consumer |
| PART 33 runtime-limits suites | 16 tests for snapshot GC against the real store, log-attribution fixture contracts, and rate-limit/backpressure specs plus the bounded WebSocket queue | PR #200 merged at `98b6b79` with post-merge CI/CodeQL/Scorecard pass; rebased onto the #199 merge after the first merge attempt was blocked by a stale base; 35 `:core:test` and 5 `:transport:test` contract-regression tests PASSED after rebase; files renamed in PR #220; no product rate limiter added |
| PART 33 auth/RBAC suites | 20 contract tests for JWT vectors, RBAC configuration and normative rules, and the deployment state-machine artifact | PR #201 merged at `5d279c6` after rebasing onto the #199/#200 merges; all required checks passed on the rebased head with post-merge CI/CodeQL/Scorecard pass; 55 `:core:test` and 5 `:transport:test` contract-regression tests PASSED after rebase; files renamed in PR #220; no product verifier, evaluator, engine, or parity claim |
| PART 36 observability specification | Normative doctor report and problem codes, redaction rules, structured log and metric contracts, self-protection limits, and authenticated `/api/v1/server/doctor` and `/api/v1/metrics` routes | PR #203 merged at `072feda` with post-merge CI/CodeQL/Scorecard pass; `npm run lint` and `npm test` in `tools/spec` passed locally; no server, UI, or E2E consumer |
| PART 36 doctor core | Java 8 `DoctorService`, `DoctorInputs`, `DoctorReport.redacted()` transformation and `isRedacted()` flag, with deterministic environment and configuration checks | PR #205 merged at `7555c3d` with post-merge CI/CodeQL/Scorecard pass; focused core tests passed; no running server, command, or UI consumed the service at that stage |
| PART 36 transport observability | Configurable plain/JSON request logging, bounded metrics registry, opt-in authenticated metrics dispatch, authenticated doctor dispatch hook, and executor watchdog with server-free regression tests | PR #206 merged at `d42f5d2` with post-merge CI/CodeQL/Scorecard pass; 102 `:transport:test` tests passed, including a 10/10 watchdog flake recheck; no running server or browser |
| PART 36 Web doctor panel | Localized doctor status, check detail, redaction notice, and bearer-token request in the packaged Web UI | PR #204 merged at `2f3abfc` with post-merge CI/CodeQL/Scorecard pass; `pnpm lint`, `pnpm format:check`, `pnpm test` (14 tests), and `pnpm build` passed; no browser rendering |
| PART 36 Bukkit host wiring | Fail-closed host observability config, `bindPortOwnedByHost(true)`, authenticated doctor JSON, redacted 13-check `/deploymc doctor`, JSON/plain logger selection, and opt-in metrics handoff | PR #207 rebase-merged at `b882f95` as five separate Conventional Commits with post-merge CI/CodeQL/Scorecard pass; 73 Bukkit tests, `spotlessCheck`, `verifyJava8`, and `node tools/i18n/check` passed; no running server, mock Bukkit, browser, E2E, or in-game command |
| PART 40.3 early spikes | Seven records under `docs/research/spikes/` and a reproducible Windows file-replacement probe | PR #210 records the observed, source-verified, and `NOT RUN` results; Windows probe share-mode failure `0x80070020` observed; 6 log corpus tests, transport suite, Web/Java size subsets, and full `verify-all.cjs` passed locally; no real server, supervisor, Folia, browser, or editor benchmark |
| PART 41 quality reporting | Deterministic report over existing Web gzip and plugin JAR artifacts, with fail-closed handling and explicit `NOT MEASURED` for the other areas | PR #211 merged at `e0f6ddb`; 5 quality tests passed, check exit 0 with both budgets PASS, and full `verify-all.cjs`, commitlint, Spotless, and `git diff --check` passed; no other PART 41 gate was implemented |
| PART 39 spec change control | `spec-errata.md` with seed `E-001`, reviewed `spec/` PR workflow, owner approval rules, and mandatory milestone consistency audit | PR #212 merged at `d068990`; documentation-only change with full `verify-all.cjs`, commitlint, Spotless, and `git diff --check` passed; no requirement weakened or removed |
| PART 40.4 dependency policy | Selection, pinning, review, update, exemption, advisory verification, severity response, and release-branch security policy with recorded gaps | PR #213 merged at `671a702`; issue #123 closed at `2026-11-24T07:29:03Z`; documentation-only change with full `verify-all.cjs`, commitlint, Spotless, and `git diff --check` passed; no Dependabot PR, advisory, or setting changed |
| PART 40.5 Dependabot triage | Individual evidence and classification for PRs #23-#39 with official sources, failure logs, and owner actions | PR #215 merged at `267d690`; issue #121 closed at `2026-11-24T07:55:44Z`; 3 rebase-then-merge candidates, 2 breaking-change reviews, 12 failing PRs kept open, and 2 close candidates awaiting owner decision; no PR changed by the triage |
| PART 40 advisory remediation | Upgraded web build/test tools and patched transitive specification-tool dependencies with a full GHSA triage record | PR #217 carries `Closes #122`; local all-toolchain, lint, test, build, commitlint, Spotless, and diff checks passed; issue closes on merge; no existing Dependabot PR changed |

The WP-2.3 implementation all-toolchain run was `node tools/build/verify-all.cjs` on the merged tree
after PR #159, with `DEPLOYMC_JAVA_ROOT` set to the existing ASCII junction; it reported `PASS` for
`web`, `java`, `cli`, `python`, `spec`, `i18n`, and `compat`. Spotless had been applied with
`.\gradlew.bat spotlessApply --console=plain --no-configuration-cache` from that same junction before
the implementation PR was opened. The full Gradle build ran 230 Java tests with 0 failures, 0 errors,
and 1 skipped symlink
test, which this unprivileged Windows host cannot run; the 25 snapshot-store tests are included in
that total. The earlier WP-2.2 focused file command `.\gradlew.bat spotlessApply :core:test --tests
'*File*' --console=plain --no-configuration-cache` completed 26 tests: 24 new WP-2.2 tests and 2
existing tests whose names matched the filter; all passed. The earlier WP-2.1 sandbox suite completed
16 tests (15 passed, 1 skipped), and `python tests/security/sandbox/generate_corpus.py` produced
`reject=2736 allow=29`. Web runs before Java in the all-toolchain script and in the CI Java job
because the plugin build packages `web/dist` into the JAR. WP-1.8 was merged in
[PR #151](https://github.com/woxlo1/DeployMC/pull/151) at
`839b789ae8483f83dcb4b430641b7f0eafccb303`; the PR head run
[44704128125](https://github.com/woxlo1/DeployMC/actions/runs/44704128125) passed every required
check, including `Compatibility (ubuntu-latest)` and `Compatibility (windows-latest)`. The
post-merge `main` CI run [44704690836](https://github.com/woxlo1/DeployMC/actions/runs/44704690836)
passed every job, CodeQL
[44704690767](https://github.com/woxlo1/DeployMC/actions/runs/44704690767) passed all three
languages, and Scorecard
[44704690925](https://github.com/woxlo1/DeployMC/actions/runs/44704690925) passed. The two CI
compatibility artifacts contain passing Paper 26.3 build 256 results on Linux and Windows; they were
rendered into the [support matrix](../compatibility/support-matrix.md). Issue #48 closed as
completed at 2026-11-20T08:42:28Z. These runs cover the smoke suite and build/unit checks, not the
full integration suite or a support tier. The one-command tool is documented in
[`tools/build/README.md`](../../tools/build/README.md); CI remains the merge authority.

WP-2.1 merged in [PR #153](https://github.com/woxlo1/DeployMC/pull/153) at
`748bbc8adda99e1aae9eeaca600863b44ff2f2ab`; issue #50 closed as completed at
2026-11-20T10:06:27Z. An explicit PR comment recorded the local commands, CI investigation, and
review notes at
<https://github.com/woxlo1/DeployMC/pull/153#issuecomment-7036766443>. All PR checks passed on
`9d52a85`, including `Java (windows-latest)` after the canonical-root assertion fix; PR runs were
CI [44715858946](https://github.com/woxlo1/DeployMC/actions/runs/44715858946), lint
[44715858928](https://github.com/woxlo1/DeployMC/actions/runs/44715858928), CodeQL
[44715858945](https://github.com/woxlo1/DeployMC/actions/runs/44715858945), and dependency review
[44715858883](https://github.com/woxlo1/DeployMC/actions/runs/44715858883). Post-merge `main` runs
at `748bbc8` passed: CI [44716375506](https://github.com/woxlo1/DeployMC/actions/runs/44716375506),
CodeQL [44716375542](https://github.com/woxlo1/DeployMC/actions/runs/44716375542), and Scorecard
[44716375486](https://github.com/woxlo1/DeployMC/actions/runs/44716375486). The local and remote
`feature/wp-2.1-sandbox-resolver` branches were deleted after the merge. These runs cover unit,
corpus, fuzz, build, and compatibility evidence; they do not claim running-server or file-API use of
`SandboxPath`.

WP-2.2 merged in [PR #155](https://github.com/woxlo1/DeployMC/pull/155) at
`017c2abd1549e6c3aa8f947f6324df9da97ccb59`; issue #51 closed as completed at
2026-11-20T10:59:33Z. Implementation notes and the Linux CI failure investigation were recorded in
PR comments at <https://github.com/woxlo1/DeployMC/pull/155#issuecomment-7037691314> and
<https://github.com/woxlo1/DeployMC/pull/155#issuecomment-7037772338>; the post-merge evidence
comment is at <https://github.com/woxlo1/DeployMC/pull/155#issuecomment-7054409687>. All required
checks passed at PR head `595fde0` after the conflict-reason fix. Post-merge `main` runs at
`017c2ab` passed: CI [44723836623](https://github.com/woxlo1/DeployMC/actions/runs/44723836623),
CodeQL [44723836580](https://github.com/woxlo1/DeployMC/actions/runs/44723836580), and Scorecard
[44723836649](https://github.com/woxlo1/DeployMC/actions/runs/44723836649). The local and remote
`feature/wp-2.2-file-operations` branches were deleted after the merge.

WP-2.2 (issue #51) adds the implemented `core.files` service described in
[file operations](../../specification/files/file-operations.md). It resolves every request path
through `SandboxResolver`, returns relative paths only, and uses `sha256:` revisions computed from
full file bytes as ETag sources. Writes hash a same-directory temporary file, force its content,
recheck the target, and commit with one `ATOMIC_MOVE`; there is no non-atomic fallback. In-process
writes use 256 fixed stripes, while cross-process writers are detected by revision and file-identity
rechecks rather than serialized. Overwrite, move, and delete fail closed without a `SnapshotHook`,
which is the boundary for the later snapshot store. Recursive deletion requires confirmation of the
current entry count and obeys a host-controlled cap. A deterministic test injects termination
immediately before and after the atomic commit; it does not launch or kill an operating-system
process. No REST endpoint, transport handler, running server, or UI consumes the service yet.

WP-2.3 first stage added the normative contract in
[snapshot store](../../specification/snapshot/snapshot-store.md), merged in
[PR #158](https://github.com/woxlo1/DeployMC/pull/158) at
`879bdc5acd2abea4af9a14dd3ea9bd2b79d374ef`. On 2026-11-21, `npm run lint` passed the OpenAPI,
AsyncAPI, configuration, and state-machine checks in `tools/spec`, and `npm test` ran 14 tests with
0 failures. Required PR checks and post-merge CI
[44849766505](https://github.com/woxlo1/DeployMC/actions/runs/44849766505), CodeQL
[44849766469](https://github.com/woxlo1/DeployMC/actions/runs/44849766469), and Scorecard
[44849766325](https://github.com/woxlo1/DeployMC/actions/runs/44849766325) passed. The superseded
specification PR #157 and its branch were closed and removed; the feature branch for the
implementation stage is separate. That stage defines the contract only.

WP-2.3 implementation merged in [PR #159](https://github.com/woxlo1/DeployMC/pull/159) at
`0425c814018091543929444042dcd6d885bd75d5`; issue #52 closed as completed at
2026-11-21T02:11:54Z. It adds format-1 JSON records, immutable SHA-256 blobs under `objects/ab/`,
snapshot and per-path indexes, root-validated capture through `SnapshotHook`, restore-first
reversibility for files and deletion markers, host-controlled retention, verify/repair reports, GC
guarded by verify plus an active-deployment check and a 24 h grace period, and an OS data-directory
lock with an in-process fair lock. `SnapshotRequest` carries actor, deployment id, and deterministic
plugin metadata; `SnapshotEntry.deleted(...)` preserves an absent target so a restore remains
reversible. `FileOperationsService` passes the canonical sandbox root to the hook so a foreign-root
request fails closed. On 2026-11-21, `.\gradlew.bat spotlessApply --console=plain
--no-configuration-cache` and `node tools/build/verify-all.cjs` passed locally; the Java build ran
230 tests (0 failures, 0 errors, 1 skipped symlink test), including 25 snapshot tests. Explicit PR
comments are at <https://github.com/woxlo1/DeployMC/pull/159#issuecomment-7055673480> and
<https://github.com/woxlo1/DeployMC/pull/159#issuecomment-7055770391>. All PR checks passed at head
`f0fd908`. Post-merge `main` runs at `0425c814` passed: CI
[44854531337](https://github.com/woxlo1/DeployMC/actions/runs/44854531337), CodeQL
[44854531422](https://github.com/woxlo1/DeployMC/actions/runs/44854531422), and Scorecard
[44854531350](https://github.com/woxlo1/DeployMC/actions/runs/44854531350). The local and remote
`feature/wp-2.3-snapshot-store` branches were deleted after the merge. At that stage no REST endpoint
or transport handler consumed the store; WP-2.6 later added the snapshot REST adapters, still without
a running server, UI, or in-game command.

WP-2.4 implementation (issue #53) adds Java 8 `core.diff`: a pure byte-array engine with bounded
Myers line and word diffs, hardened YAML/JSON key-path diffs with stable text fallback, metadata-only
ZIP central-directory and plugin-descriptor diffs, sorted machine-code notes, and inclusive 2 MiB
textual limits. It never opens a file, resolves a path, executes a process, or reads host
configuration. On 2026-11-21, `.\gradlew.bat :core:test --tests '*Diff*' --console=plain
--no-configuration-cache` passed all 31 `DiffEngineTest` cases, and `.\gradlew.bat spotlessApply
--console=plain --no-configuration-cache` passed. With `DEPLOYMC_JAVA_ROOT` set to the ASCII junction,
`node tools/build/verify-all.cjs` reported `PASS web`, `PASS java`, `PASS cli`, `PASS python`,
`PASS spec`, `PASS i18n`, and `PASS compat`. Its Java step ran `build verifyJava8 --console=plain
--no-configuration-cache`; JUnit XML totals were 261 tests, 0 failures, 0 errors, and 1 skipped
symlink test. Plugin JAR verification reported `4492483 bytes, 2619 classes (0 versioned), max common
bytecode 52`. The 31 tests cover identical and empty inputs, both sides of the 2 MiB boundary,
lowered limits, CR/LF/CRLF and EOF endings, BOM handling, invalid UTF-8, deterministic moved-block
output, YAML rename and pure reorder, pointer escaping, parse fallback, word segmentation, JAR
version and dependency changes, ZIP edge cases, truncated or invalid central directories, ZIP64
rejection, descriptor BOM and duplicate handling, invalid entry names, JSON escaping, and repeated-run
stability. At that stage no REST endpoint or transport handler consumed the engine; the WP-2.6
snapshot diff route now does, with no running server, UI, or in-game command.

WP-2.4 implementation merged in [PR #163](https://github.com/woxlo1/DeployMC/pull/163) at
`80a3f0b7eb50718d85ccca3d4d5a4f71b1a97633`; issue #53 closed as completed at
2026-11-21T09:06:23Z. Explicit PR comments are at
<https://github.com/woxlo1/DeployMC/pull/163#issuecomment-7060316351> and
<https://github.com/woxlo1/DeployMC/pull/163#issuecomment-7060391484>. All PR checks passed at head
`1a01f54`, including Java on both hosts, both compatibility jobs, Spec, Web, CLI on three hosts,
Python on both hosts, i18n, CodeQL, and semantic title validation. Post-merge `main` runs at
`80a3f0b` passed: CI
[44887980566](https://github.com/woxlo1/DeployMC/actions/runs/44887980566), CodeQL
[44887980567](https://github.com/woxlo1/DeployMC/actions/runs/44887980567), and Scorecard
[44887980590](https://github.com/woxlo1/DeployMC/actions/runs/44887980590). The local and remote
`feature/wp-2.4-diff-engine` branches were deleted after the merge.

WP-2.5 first stage defines the [content validation contract](../../specification/validation/content-validation.md)
and ADR-0016 before implementation. It specifies pure, bounded validators for YAML, JSON, TOML, and
`.properties`; deterministic registry precedence; warning/error separation; a fail-closed save-time
gate; the authoritative validation endpoint result; and a byte-preserving YAML scalar editor. No
validator code exists yet, and no REST endpoint consumes validators. The implementation stage must
add `core.validation`, wire the gate into `core.files`, and record the evidence listed in the
contract. On 2026-11-21, `npm run lint` in `tools/spec` passed the OpenAPI, AsyncAPI, configuration,
and state-machine checks, and `npm test` ran 14 tests with 0 failures. The specification merged in
[PR #165](https://github.com/woxlo1/DeployMC/pull/165) at
`6cd6015a141d8a108b7507a9f801b646679698cc`; post-merge `main` runs were CI
[44890406029](https://github.com/woxlo1/DeployMC/actions/runs/44890406029), CodeQL
[44890406052](https://github.com/woxlo1/DeployMC/actions/runs/44890406052), and Scorecard
[44890406037](https://github.com/woxlo1/DeployMC/actions/runs/44890406037), all successful. The
post-merge evidence comment is at
<https://github.com/woxlo1/DeployMC/pull/165#issuecomment-7060731358>.

WP-2.5 implementation adds `core.validation`: strict UTF-8 decoding with byte offsets, bounded
validators for YAML, JSON, TOML, and `.properties`, stable issue codes and RFC 6901 pointers,
localized English/Japanese details, deterministic finding order, a registry with exact-path,
pattern, and extension precedence, and a byte-preserving single-scalar YAML editor. A host-wired
`ValidationGate` runs after path resolution and preconditions and before snapshots, writes, moves,
and deletes; errors, limits, and unexpected validator failures abort the operation, while warnings
are exposed through `ValidatedFileResult`. No request parameter can change the gate or its limits,
and no REST endpoint consumes the validators yet.

On 2026-11-21, `git diff --check`, `node tools/i18n/check` (0 errors, 0 warnings), `npm run lint` in
`tools/spec`, `.\\gradlew.bat spotlessApply --console=plain --no-configuration-cache`,
`.\\gradlew.bat build --console=plain --no-configuration-cache`, and
`.\\gradlew.bat verifyJava8 --console=plain --no-configuration-cache` passed from the ASCII junction.
JUnit XML totals were 288 tests, 0 failures, 0 errors, and 1 skipped symlink test, including 27 new
validation tests; the skipped test requires privileges unavailable on this Windows host. Plugin JAR
verification reported `4567069 bytes, 2657 classes (0 versioned), max common bytecode 52`. The
one-command `node tools/build/verify-all.cjs` then reported `PASS` for `web`, `java`, `cli`, `python`,
`spec`, `i18n`, and `compat`. D-008 was resolved by the owner on 2026-11-21: every structural
budget failure is top-level `validation.limit-exceeded` with a format-specific issue code in
`errors[]`. YAML and TOML node/depth budgets already abort with `validation.limit-exceeded`; the
JSON depth path still returns a `validation.json-depth` ERROR finding and must move to that shape in
WP-2.6.

The implementation merged in [PR #166](https://github.com/woxlo1/DeployMC/pull/166) at `9363e0c` with
issue #54 closed. All required PR checks passed before merge. Post-merge workflows on `main` succeeded:
CI [44893521743](https://github.com/woxlo1/DeployMC/actions/runs/44893521743), CodeQL
[44893521769](https://github.com/woxlo1/DeployMC/actions/runs/44893521769), and Scorecard
[44893521898](https://github.com/woxlo1/DeployMC/actions/runs/44893521898). The post-merge evidence
comment is at <https://github.com/woxlo1/DeployMC/pull/166#issuecomment-7061152266>.

WP-2.6 first stage merged the file/validation REST contract in
[PR #168](https://github.com/woxlo1/DeployMC/pull/168) at `8970728b7872ebe844c510144533485ba4b197ce`.
The explicit verification comment is at
<https://github.com/woxlo1/DeployMC/pull/168#issuecomment-7061469819> and the post-merge evidence
comment is at <https://github.com/woxlo1/DeployMC/pull/168#issuecomment-7061542061>. Post-merge
`main` runs passed: CI
[44896183648](https://github.com/woxlo1/DeployMC/actions/runs/44896183648), CodeQL
[44896183641](https://github.com/woxlo1/DeployMC/actions/runs/44896183641), and Scorecard
[44896183615](https://github.com/woxlo1/DeployMC/actions/runs/44896183615). The local and remote
`spec/wp-2.6-file-endpoints` branches were deleted after the merge evidence was posted.

The WP-2.6 adapter stage adds a transport-level `FileApiHandler` over `SandboxResolver`,
`FileOperationsService`, `ValidatorRegistry`, and `SnapshotStore`, plus a Bukkit `FileApiRuntime`
that builds those services from host configuration and closes the single-instance store on disable or
startup failure. The token gate runs before the handler; there is no development bypass. Revisions are
`sha256:<hex>`, ETags are quoted, `Range` is start-inclusive/end-exclusive as specified, and every
failure uses a stable code with localized RFC 9457 Problem Details. Absolute host paths, tokens, and
file contents are never placed in error details. `FileApiRuntime` currently accepts only the default
`snapshots.directory: .deploymc/history` and fails closed for other values. A regression test caught
and fixed a budget mismatch where the runtime rejected schema-valid 2048 MiB snapshot and 4096 MiB
upload settings.

On 2026-11-21, the stale Spotless configuration-cache entry was removed and
`.\\gradlew.bat spotlessApply --no-configuration-cache --console=plain` passed through the ASCII
junction. Focused transport tests (`--tests '*ProblemDetailsTest' --tests '*FileApiHandlerTest'`)
passed 14 tests; focused Bukkit tests (`--tests '*FileApiRuntimeTest' --tests
'*DeployMCHttpHandlerTest'`) passed 8 tests. The full `.\\gradlew.bat build verifyJava8
--no-configuration-cache --console=plain` passed with 311 tests, 0 failures, 0 errors, and 1 skipped
symlink test; JAR verification reported max common bytecode 52. `node tools/i18n/check` reported
0 errors and 0 warnings, and `git diff --check` produced no output. No running-server smoke test,
end-to-end run, in-game `/deploymc` execution, or Web UI browser check was performed after this
wiring, and the full integration suite has not run. Until 0.4.0 the token remains admin-equivalent;
the snapshot-route adapters were added by the following WP-2.6 stage, and exact-byte preservation
for existing NFD filenames is still not implemented.

The adapter stage merged in [PR #169](https://github.com/woxlo1/DeployMC/pull/169) at
`08fe4245af2d2de474d644e71ca79339cc57dfd3`. The explicit verification comment is at
<https://github.com/woxlo1/DeployMC/pull/169#issuecomment-7062245147> and the post-merge evidence
comment is at <https://github.com/woxlo1/DeployMC/pull/169#issuecomment-7062327345>. Post-merge
`main` runs passed: CI
[44901920780](https://github.com/woxlo1/DeployMC/actions/runs/44901920780), CodeQL
[44901920707](https://github.com/woxlo1/DeployMC/actions/runs/44901920707), and Scorecard
[44901920664](https://github.com/woxlo1/DeployMC/actions/runs/44901920664). The local and remote
`feature/wp-2.6-file-validation-endpoints` branches were deleted after the evidence was posted.

The WP-2.6 snapshot follow-up adds six normative `/api/v1/snapshots` operations. `GET` list uses a
required sandbox path and opaque cursor; `GET {id}` and `GET {id}/content` use an opaque id and
quoted ETags; content ranges are start-inclusive/end-exclusive; `GET diff` compares two ids through
the bounded `core.diff` result envelope; `POST {id}/restore` restores only the record's own path and
captures the current state first; and `POST prune` accepts exactly one path or id and never starts
GC. The contract requires authentication, forbids host paths, derives the restore actor from the
authenticated identity, and reserves path-scope checks for RBAC. On 2026-11-21, `npm run lint` and
`npm test` in `tools/spec` passed before merge. The contract merged in
[PR #170](https://github.com/woxlo1/DeployMC/pull/170) at
`bf82e265742a36914423ff2f3d62612a4326945d`. The explicit verification comment is at
<https://github.com/woxlo1/DeployMC/pull/170#issuecomment-7062418966> and the post-merge evidence
comment is at <https://github.com/woxlo1/DeployMC/pull/170#issuecomment-7062501576>. Post-merge
`main` runs passed: CI
[44903156530](https://github.com/woxlo1/DeployMC/actions/runs/44903156530), CodeQL
[44903156565](https://github.com/woxlo1/DeployMC/actions/runs/44903156565), and Scorecard
[44903156579](https://github.com/woxlo1/DeployMC/actions/runs/44903156579). The local and remote
`spec/wp-2.6-snapshot-endpoints` branches were deleted after the evidence was posted.

The snapshot adapter stage adds `transport.SnapshotApiHandler` for all six routes and wires it
through `FileApiRuntime`, `DeployMCPlugin`, and `DeployMCHttpHandler` behind the bearer-token gate.
The handler resolves every path through `SandboxResolver`, accepts only opaque `snap_` ids, uses
quoted `sha256:<hex>` ETags for records and content, treats ranges as start-inclusive and
end-exclusive, and returns localized RFC 9457 codes. Restore takes its actor only from the
authenticated `Identity`, uses the record's own path, requires `If-Match` when the target exists, and
captures the current state first. Prune accepts exactly one path or id, preserves protected records,
and never starts GC. The diff route projects the bounded result through the OpenAPI
`SnapshotDiff` schema, excluding internal diagnostic fields. `SnapshotStore.readContent` verifies the
blob hash before returning bytes; deletion and directory markers fail closed. No absolute host path,
token, or content is placed in an error detail.

On 2026-11-22, focused `SnapshotApiHandlerTest` (12 tests), `SnapshotStoreTest` (28 tests), the added
`AuthenticationGateTest` identity case, and the Bukkit routing/runtime assertions passed. The full
`.\\gradlew.bat build verifyJava8 --no-configuration-cache --console=plain` reported 328 JUnit tests,
0 failures, 0 errors, and 1 skipped symlink test. Review fixes pin absence under the store lock during
restore, protect records younger than `minAgeDays` from every prune path, clamp oversized `limit`
values, honour `Accept-Language` q-values, bound diff input before blobs are read, and mark internal
failures retryable. With `DEPLOYMC_JAVA_ROOT` set to the ASCII junction,
`node tools/build/verify-all.cjs` reported `PASS` for `web`, `java`, `cli`, `python`, `spec`, `i18n`,
and `compat`; `node tools/i18n/check` reported 0 errors and 0 warnings, and `git diff --check`
produced no output. No running-server smoke, full integration suite, E2E run, in-game `/deploymc`
execution, or Web UI browser check was performed for these routes.

The explicit verification comment for head commit `8763082` is at
<https://github.com/woxlo1/DeployMC/pull/172#issuecomment-7072665699>. PR #172 squash-merged to
`main` at `136ce00ffc67b472872d8966306e29e1e5f36b39` on `2026-11-22T02:08:39Z`, and issue #55 closed
as completed at `2026-11-22T02:08:41Z`. The post-merge evidence comment is at
<https://github.com/woxlo1/DeployMC/pull/172#issuecomment-7072756119>. Post-merge `main` runs passed:
CI [44974693821](https://github.com/woxlo1/DeployMC/actions/runs/44974693821), CodeQL
[44974693864](https://github.com/woxlo1/DeployMC/actions/runs/44974693864), and Scorecard
[44974693855](https://github.com/woxlo1/DeployMC/actions/runs/44974693855). The local and remote
`feature/wp-2.6-snapshot-adapters` branches were deleted after the evidence was posted.

## Repository configuration, not a product feature

WP-0.8 added six issue forms with a security contact redirect, a pull request template, a CODEOWNERS
file, Dependabot update configuration, a label source-of-truth TSV, and a label sync workflow. These
are GitHub configuration files; they do not make DeployMC run. They are described in
[community configuration](community.md). The label sync workflow is configured to run on `main`
after this work is merged; its first run is not evidence in this status page.

WP-1.1 added the executable [capability catalog](../architecture/platform-spi.md#executable-capability-catalog)
and a `FakePlatformAdapter` test double in `core/src/test/java`. The tests run with no server and
verify capability keys, fallback metadata, and the SPI contract. WP-1.2 then added the first real
adapter described below.

WP-1.2 adds `platform/bukkit` with a generated descriptor, a `JavaPlugin` entry point, an SPI
adapter using only public Bukkit 1.8.8 API, no-NMS version detection, a localized startup banner,
explicit capability states, and tracked task cleanup. The generated Shadow JAR was inspected and
contains `plugin.yml`, the entry point, and the message catalog, with no `org/bukkit/**` classes.
`.\gradlew.bat build verifyJava8 --console=plain` passed on 2026-11-18; the JUnit XML reports 70
tests, 0 failures, and 0 errors across all Java modules. The descriptor choice is documented in
[Bukkit descriptor baseline research](../research/bukkit-descriptor-baseline.md). Loading on Paper
latest and comparing thread dumps before and after a clean disable were not performed and remain
in [issue #48](https://github.com/woxlo1/DeployMC/issues/48). No support tier is claimed.

WP-1.3 adds the embedded transport in `transport/`. The owner accepted ADR-0003 for Netty
4.1.141.Final after the measured [transport spike](../research/transport-spike.md). The implementation
keeps Netty types behind internal interfaces and provides request IDs, redacted logging through a
Java catalog, header/body/connection/idle limits, Host/Origin validation hooks, CORS disabled by
default, security headers, port-in-use errors, graceful shutdown, and bounded WebSocket sessions.
`.\gradlew.bat build verifyJava8 --console=plain` passed on 2026-11-18 through the ASCII junction;
the JUnit XML reports 79 tests, 0 failures, and 0 errors across all Java modules. The nine
`NettyTransportServerTest` cases cover lifecycle, HTTP security headers, oversized body, idle
connection close, port-in-use, Host/Origin rejection, WebSocket echo, queue bound, and no surviving
`DeployMC-netty-*` threads. The Shadow JAR inspection reported 2,164 relocated Netty classes, 0
unrelocated Netty classes, 0 duplicate entries, and no service files. No Minecraft server was
started, no application routes are registered, and the real Paper conflicting-library classloader
check remains in the compatibility harness work; the exact deferred steps were recorded on
[issue #48](https://github.com/woxlo1/DeployMC/issues/48#issuecomment-6975215752). No support tier
is claimed.

WP-1.4 adds `StaticAssetHandler` in `transport/`. It resolves classpath names only below the fixed
`deploymc-web/` root, decodes paths once, rejects raw and encoded separators, dot segments, NUL,
malformed percent escapes, and double-encoded traversals, and returns 404 without SPA fallback for
missing extensioned assets. Unknown extensionless routes fall back to `index.html`; paths under
`/api` are delegated to an application handler or return 404 and are never served as the SPA. HTML
receives a worker-capable CSP, hashed assets receive one-year immutable caching, other assets receive
a one-hour cache, and `.br`/`.gz` variants generated by the Web build are selected by
`Accept-Encoding`. Netty security headers now preserve handler-supplied `Content-Security-Policy`
and `Cache-Control` values while still defaulting to restrictive values for JSON responses.
`.\gradlew.bat build verifyJava8 --console=plain` passed on 2026-11-18 through the ASCII junction;
the JUnit XML reports 93 tests, 0 failures, and 0 errors. `node tools/build/verify-all.cjs` reported
`PASS` for all six toolchains. JAR entry inspection listed `deploymc-web/index.html`, hashed JS/CSS,
source map, and gzip/Brotli variants. No browser rendering, real server load, or authenticated
route was exercised; no support tier is claimed. No new user-facing strings were introduced.

The first WP-1.5 stage adds the configuration loader in `core` and the documentation in
[configuration](../configuration.md). SnakeYAML 2.7 is parsed only through a hardened wrapper that
rejects duplicate keys, aliases, recursive and non-scalar keys, non-standard tags, excessive
nesting, and oversized input. The packaged JSON Schema is validated with 1-based line and column
findings; role references are checked separately. Startup writes a commented `config.yml` with
`auth.mode: local-onetime`, backs up and migrates older versions before an atomic write, and fails
closed on any parse, version, migration, validation, or role-reference error. `ConfigManager.reload()`
revalidates before swapping an immutable `ConfigView`, so an invalid file preserves the last known
good configuration. English and Japanese diagnostic catalogs localize messages. The second stage was
not part of PR #139, which merged at `5fc04a1` with all 16 required checks passing.

`.\gradlew.bat spotlessApply :core:test --console=plain`, `.\gradlew.bat build verifyJava8
--console=plain`, and JAR inspection were run on 2026-11-18 through the ASCII junction. The JUnit XML
reports 121 tests, 0 failures, and 0 errors across all modules, including 53 `core` tests; the Java 8
bytecode check passed. The property test generated 250 deterministic invalid mutations and verified
that all failed validation and never became active. JAR inspection reported 254 relocated and 0
unrelocated SnakeYAML classes, one schema resource, and one default template. No plugin startup,
command execution, real server load, or conflicting-library classloader test was performed; no
support tier is claimed. Post-merge `main` workflows for PR #139 all passed: CI
[44481755600](https://github.com/woxlo1/DeployMC/actions/runs/44481755600), CodeQL
[44481755589](https://github.com/woxlo1/DeployMC/actions/runs/44481755589), and Scorecard
[44481755610](https://github.com/woxlo1/DeployMC/actions/runs/44481755610).

The second WP-1.5 stage wires the loader into Bukkit startup and adds `/deploymc status|reload|doctor|token`.
The generated descriptor registers the command behind `deploymc.command.use` and declares five
operator-only permission nodes. Command logic lives in a server-independent `ConfigCommandHandler` with
a thin Bukkit executor, so permissions, tab completion, status output, safe reload, limited doctor
coverage, and console-only token behavior are covered without a server. `doctor` reports only active
validated configuration, loopback bind, selected auth mode, and catalog completeness, and always states
that it is not a support-tier verdict. `token` creates nothing because provisioning belongs to WP-1.9.
English and Japanese command catalogs use the same `ResourceBundle` convention as the startup banner;
the Japanese text is a machine-translated draft awaiting native review. `LocalizedMessages` now disables
default-locale fallback and falls back only to the English base catalog.

`.\gradlew.bat spotlessApply :platform:bukkit:test --console=plain` and
`.\gradlew.bat spotlessApply build verifyJava8 --console=plain` were run on 2026-11-19 through the ASCII
junction. The JUnit XML reports 133 tests, 0 failures, and 0 errors across all modules, including 42
Bukkit tests; the Java 8 bytecode check passed. JAR inspection confirmed the generated command and
permission blocks. `node tools/i18n/check` reported 0 errors and 0 warnings. No plugin startup, real
command execution on a server, browser rendering, or conflicting-library classloader check was
performed; no support tier is claimed. PR #141 merged at `f853136` with all required checks passing.
Post-merge `main` CI [44485350410](https://github.com/woxlo1/DeployMC/actions/runs/44485350410) and
Scorecard [44485350476](https://github.com/woxlo1/DeployMC/actions/runs/44485350476) passed. The first
post-merge CodeQL attempt failed during autobuild because Gradle could not resolve plugin dependencies
from `plugins.gradle.org`; a rerun of
[44485350346](https://github.com/woxlo1/DeployMC/actions/runs/44485350346) passed all three language
analyses. The pull-request CodeQL analysis had already passed for the same commit.

WP-1.6 adds the Bukkit-family plugin message runtime documented in
[plugin messages](../i18n/plugin-messages.md). `LocalizedMessages` reads `.properties` resources
directly and resolves each key through the sender locale, configured server default, and English
base catalog. It never consults the JVM default locale. A partial translation can override one key;
absent keys fall through one at a time. Named `{placeholder}` values are inserted literally, and
missing keys or placeholders return catalog diagnostics. `SenderLocaleResolver` feature-detects
public `locale()` or `getLocale()` accessors returning `Locale` or a language tag; unavailable
accessors fall back to the configured default. `LegacyColorFormatter` translates valid `&` codes
only in the Bukkit send path and has no `ChatColor` or text-component dependency.

`.\gradlew.bat spotlessApply :platform:bukkit:test build verifyJava8 --console=plain` and
`node tools/i18n/check` were run on 2026-11-19 through the ASCII junction. The Bukkit task reported
50 tests with 0 failures; all Java modules reported 143 tests, 0 failures, and 0 errors in the JUnit
XML, and the Java 8 bytecode check passed. The i18n checker reported 0 errors and 0 warnings for the
Web catalogs. No new user-facing strings were added; the Japanese catalog remains a machine-translated
draft awaiting native review. No real server load, in-game command execution, browser rendering,
conflicting-library classloader check, or text-component compatibility check was performed; no
support tier is claimed. PR #144 merged at `d38217f` with all required checks passing after a Java
CodeQL autobuild dependency-resolution failure and successful rerun. Post-merge `main` CI
[44490811820](https://github.com/woxlo1/DeployMC/actions/runs/44490811820), CodeQL
[44490811804](https://github.com/woxlo1/DeployMC/actions/runs/44490811804), and Scorecard
[44490811934](https://github.com/woxlo1/DeployMC/actions/runs/44490811934) passed. Evidence PR #145
merged at `e812be6` with all required checks and post-merge CI, CodeQL, and Scorecard runs passing,
and issue #46 was closed.

WP-1.7 adds mandatory relocation and a final-JAR verification gate. `plugin/build.gradle.kts` keeps
Shadow relocations for `io.netty` and `org.yaml.snakeyaml` under
`io.github.woxlo1.deploymc.lib.*`, excludes `module-info.class` and all `META-INF/versions/**`, and
declares the relocation and exclusion inputs so a local configuration change invalidates the Shadow
task. The `buildSrc` task `PluginJarVerifierTask` is wired into `check` and fails on classes outside
`io/github/woxlo1/deploymc/`, malformed or manifest-less multi-release entries, versioned classes
without a base entry, duplicate ZIP entries or logical classes, service files or providers outside
the namespace, and common-path bytecode above major 52. `PluginJarSizeTask` writes a
locale-independent size line for CI.

The YAML dependency moved from `io.github.snake-yaml:snakeyaml:2.9` to
`org.yaml:snakeyaml:2.7`. The 2.9 artifact's common classes were major 53 and its manifest required
JavaSE 9 despite a release-8 POM; 2.7 common classes are major 52 with manifest JavaSE 1.8. The
official 2.7 notes and artifact evidence are recorded in
[configuration YAML library check](../research/config-yaml-library.md).

The following commands were run on 2026-11-19 through the ASCII junction:

```text
.\gradlew.bat spotlessApply build verifyJava8 --console=plain
  BUILD SUCCESSFUL; verifyPluginJar passed; Java 8 bytecode check passed
  JUnit XML aggregate: 143 tests, 0 failures, 0 errors
  Plugin JAR verification passed: DeployMC-0.1.0-SNAPSHOT.jar, 4268456 bytes,
    2493 classes (0 versioned), max common bytecode 52
.\gradlew.bat :plugin:reportPluginJarSize --console=plain
  Plugin JAR size: 4268456 bytes (4.07 MiB): DeployMC-0.1.0-SNAPSHOT.jar
git diff --check
  pass
node tools/build/verify-all.cjs
  PASS web, java, cli, python, spec, i18n
```

A forced `.\gradlew.bat :plugin:shadowJar --rerun-tasks --console=plain` was run after changing the
exclusion rules because Shadow 8.3.5 did not invalidate the task from those rules; explicit task
inputs were added. Final ZIP inspection reported 2,681 entries, 2,493 classes, 230 relocated
SnakeYAML classes, 0 unrelocated `org/yaml/**` or `io/netty/**` class entries, 0 multi-release
entries, 0 `module-info.class` entries, 0 service files, and 0 duplicate names.

Twelve fixture JARs are generated by a committed task and were checked with the non-build task:

```powershell
.\gradlew.bat :plugin:generatePluginJarFixtures --console=plain
.\gradlew.bat --project-prop=deploymc.verifyJarFile=build/fixtures/<name>.jar :plugin:verifyPluginJarFixture --console=plain
```

`good.jar`, `valid-mr.jar`, and `good-service.jar` exited 0. The nine bad fixtures exited 1 with the
expected messages: `outside.jar` (class outside namespace), `new-bytecode.jar` (major 53 above
baseline), `malformed-mr.jar` and `old-mr.jar` (malformed version segment),
`mr-without-manifest.jar` (missing `Multi-Release: true`), `missing-base.jar` (no base entry),
`duplicate.jar` (duplicate entry), `bad-service.jar` (service file outside namespace), and
`bad-service-provider.jar` (provider outside namespace).

PR #147 merged at `db3e33a` on 2026-11-19T09:49:21Z; issue #47 closed at
2026-11-19T09:49:23Z. All 18 pull-request checks passed (16 required). Post-merge `main` runs
passed: CI [44499929954](https://github.com/woxlo1/DeployMC/actions/runs/44499929954), CodeQL
[44499932471](https://github.com/woxlo1/DeployMC/actions/runs/44499932471), and Scorecard
[44499929986](https://github.com/woxlo1/DeployMC/actions/runs/44499929986). These runs cover build
and unit checks, not a real server.

No real Minecraft server load, in-game command execution, browser rendering, conflicting-library
classloader test, or text-component compatibility check was performed; no support tier is claimed.
No user-facing strings or i18n catalogs changed.

WP-1.9 adds the minimal authentication foundation required from the first release. `core/auth`
defines `Authenticator`, `AuthenticationResult`, `Identity`, and a host-provisioned `TokenStore`.
Records live only under `plugins/DeployMC/tokens.d/*.json`: the directory is created when absent,
an empty directory is valid, and invalid, unreadable, duplicate, or unexpected files refuse startup
with a localized message. Only `id`, `label`, a 64-character lowercase SHA-256 `secretHash`, and an
optional quoted RFC 3339 `expiresAt` are accepted. Verification uses `MessageDigest.isEqual()`.
`TokenProvisioner` generates `dmc_` plus 32 random bytes encoded as unpadded Base64URL, prints the
secret once, and stores only its digest.

`NettyTransportServer` now authenticates every HTTP and WebSocket request before application
handling. `/healthz` and `/readyz` remain the only unauthenticated routes. Failure responses use
RFC 9457 Problem Details with `auth.required`, `auth.invalid`, or `auth.expired`, the
`WWW-Authenticate: Bearer` header, and localized English/Japanese text. When no authenticator is
supplied the gate denies access, so a future handler cannot accidentally open the API. The
Authorization header and token values are never logged. An automated test enumerates every method
and path in `specification/api/openapi.yaml`, asserts 401 for each non-health route, and separately
asserts that the AsyncAPI document declares bearer security for `/api/v1/ws`.

`auth.mode: token` is now the default in the generated configuration and example. `cloudflare` and
`local-onetime` remain reserved for 0.4.0 and refuse startup. Bukkit startup creates the token
store, authenticator, and provisioner from the validated host configuration and maps store failures
to localized refusal messages. `/deploymc token create [label]` is console-only, rejects an unknown
action, and prints the token once together with the temporary admin-equivalent warning. The
format is normative in [token records](../../specification/security/token-records.md); the README
states that every token is admin-equivalent until 0.4.0.

The following commands were run on 2026-11-19 through the ASCII junction. All passed:

```text
.\gradlew.bat :platform:bukkit:test --console=plain
  BUILD SUCCESSFUL; 51 Bukkit tests, 0 failures, 0 errors
.\gradlew.bat spotlessApply --console=plain
  BUILD SUCCESSFUL
.\gradlew.bat build verifyJava8 --console=plain
  BUILD SUCCESSFUL; Java 8 bytecode check passed
  JUnit XML aggregate: 159 tests, 0 failures, 0 errors
  Plugin JAR verification passed: DeployMC-0.1.0-SNAPSHOT.jar, 4297968 bytes,
    2510 classes (0 versioned), max common bytecode 52
npm test --prefix tools/spec
  14 tests, 14 passed, 0 failed
npm run lint --prefix tools/spec
  openapi, asyncapi, config, and state-machine validation passed
node tools/i18n/check
  0 error(s), 0 warning(s)
node --test tools/i18n/test/check.test.cjs
  7 tests, 7 passed, 0 failed
node tools/i18n/check --write-status
  0 error(s), 0 warning(s)
node tools/build/verify-all.cjs
  PASS web, java, cli, python, spec, i18n
git diff --check
  pass
```

Module test counts were core 64, transport 32, api 8, Bukkit 51, and standalone 4. The 16 added
tests comprise 11 token store/authenticator/provisioner cases, 4 route-enumeration and gate cases,
and 1 token-command case. Compatibility impact is limited to the embedded transport and Bukkit
startup: no NMS or server internals are used, no new API route is exposed, no dependency or
relocation rule changed, and the generated descriptor is unchanged. Security impact is a net
reduction in reachable surface because the transport now fails closed without a token; the residual
risk is that every token is admin-equivalent until RBAC arrives in 0.4.0. No real Minecraft server
load, in-game command execution, browser rendering, conflicting-library classloader check, or
text-component compatibility check was performed; no support tier is claimed.

PR #149 merged at `3244680` on 2026-11-20T07:17:28Z; issue #49 closed at 2026-11-20T07:17:29Z.
All 18 pull-request checks passed (16 required). The first Windows Java check failed only on the
immediate Netty thread-termination assertion; `18eb9f7` bounded that wait, and the rerun passed.
Post-merge `main` runs passed: CI
[44693881031](https://github.com/woxlo1/DeployMC/actions/runs/44693881031), CodeQL
[44693880985](https://github.com/woxlo1/DeployMC/actions/runs/44693880985), and Scorecard
[44693881125](https://github.com/woxlo1/DeployMC/actions/runs/44693881125). These runs cover build
and unit checks, not a real server.

WP-0.2 added three source-linked research documents:
[naming check](../research/naming-check.md), [competitive analysis](../research/competitive-analysis.md),
and [license comparison](../research/license-comparison.md). They record desk research with
access date 2026-11-18. They do not claim product originality, hands-on competitor testing, or
legal review. The license decision itself was already accepted in [ADR-0013](../adr/ADR-0013-license.md).

## Designed but not implemented

The following are documented as intended behavior. They are **not** code.

| Area | Where the design lives | What exists |
|---|---|---|
| Component boundaries | [Architecture overview](../architecture/overview.md) | Documents only |
| Platform SPI contract | [Platform SPI](../architecture/platform-spi.md) | Interfaces, capability catalog, fake tests, and a Bukkit adapter with server-free tests; no real-server validation |
| Deployment state machine | [Deployment state machine](../architecture/deployment-state-machine.md), [ADR-0008](../adr/ADR-0008-deployment-state-machine.md) | Narrative only |
| Threading model | [Threading model](../architecture/threading-model.md) | Documents only |
| API layering | [API layering](../architecture/api-layering.md) | Documents only |
| Threat model | [Threat model](../../specification/security/threat-model.md) | Finalized v1 model; server-free evidence only, with D-001/D-002 limits |
| REST API | [OpenAPI skeleton](../../specification/api/openapi.yaml), [error codes](../../specification/api/errors.md) | Auth gate, health, file/validation, snapshot, doctor, opt-in metrics, and audit query/export/verify handlers implemented; deployment and console resource handlers are not |
| WebSocket API | [AsyncAPI skeleton](../../specification/api/asyncapi.yaml) | Upgrade authentication, exact Origin checks, and frame limits implemented; the AsyncAPI event protocol and application handlers are not |
| RBAC and threat model | [Threat model](../../specification/security/threat-model.md), [RBAC contract](../../specification/security/rbac.md) | RBAC is implemented with no implicit admin equivalence; the threat model is finalized for v1 with server-free evidence only |
| Configuration | [JSON Schema](../../specification/config/config.schema.json), [example](../../specification/config/example.config.yaml), [loader guide](../configuration.md) | Schema, example, tested `core` loader, Bukkit startup wiring, fail-closed observability adapter, and `/deploymc` commands |
| Deployment state machine | [Formal state machine](../../specification/deployment/state-machine.md) | Normative transition data and checks; no engine |
| JAR validation | [JAR validation contract](../../specification/deployment/jar-validation.md) | Java 8 `core.jar` validator, safe ZIP reader, four descriptor profiles, bounded localized findings, and host-supplied signature verification; no deployment, REST, Web, or running-server consumer |
| Staging and application | [Staging contract](../../specification/deployment/staging.md), [JAR replacement matrix](../compatibility/jar-replacement.md) | Java 8 `core.staging` boundary and Paper loaded-JAR CI harness evidence; no product host apply path, restart command, REST/Web consumer, or other-platform runtime evidence |
| Support matrix | [Support matrix](../compatibility/support-matrix.md) | Tier matrix empty; v1 smoke harness and authenticated Playwright E2E run in CI, with no tier granted |
| ADRs 0001-0014 | [ADR index](../adr/README.md) | Decision records |

## Not started

- Remaining authenticated REST and WebSocket application endpoints bound to the OpenAPI and
  AsyncAPI skeletons. The gate, `GET /api/v1/server`, file/validation, snapshot, doctor, opt-in
  metrics, and audit routes are implemented; deployment and console routes are not.
- Real Cloudflare Access compatibility. The `token`, `local-onetime`, and `cloudflare` startup modes,
  RBAC, and the audit log are implemented; `local-onetime` is console-provisioned and no token is
  implicitly admin-equivalent. Real Cloudflare compatibility is not claimed until D-002 is resolved.
- Running-server use of `FileOperationsService`. The core service consumes `SandboxPath`, and the
  REST adapter calls it, but no running server or UI uses those routes yet.
- Application-level one-click restore and running-server use of `core.snapshot`. The store,
  retention, verify/repair, GC, reversible restore, and the snapshot REST routes are implemented, but
  no UI or command consumes them.
- Running-server use of the REST validation endpoint and `ValidationGate`; the registry, gate, and
  HTTP route exist, but no running server uses them.
- Restart orchestration, plugin verification, rollback execution, and REST/Web/running-server
  consumption of validation results. The WP-5.1 `core.jar` validator is implemented, WP-5.2 supplies
  canonical record persistence, hashed idempotency, a single-active lock, cancellation, approval,
  and a pure recovery planner, and WP-5.3 supplies the `core.staging` boundary with Paper CI
  evidence, but no product path executes a deployment engine or applies a staged artifact.
- Console capture, ring buffer, filtering, and command dispatch through an adapter.
- Real-server execution of in-game `/deploymc` commands; the WP-1.8 smoke uses the HTTP API and a fixture disable command, not the product command surface.
- Native review of the Japanese command and authentication catalogs.
- Contract tests that check a running implementation against the API skeletons.
- Product Web UI screens backed by live API data beyond doctor, files, and editor. The WP-4.1 shell
  provides hash routes and loading/empty/error states for all 11 inventory screens; the PART 36
  doctor panel, WP-4.3 file explorer, and WP-4.4 editor are API-connected, while diff, deployment,
  console, audit, and the remaining screens are still placeholders. WP-4.2 adds reusable
  REST/WebSocket client and state modules; WP-4.3 uses the REST boundary, identity-scoped
  invalidation, and conflict notice for file data, and WP-4.4 uses its content boundary with fake
  presence events, but no product event publisher feeds the WebSocket client and no real upgrade
  endpoint established an authenticated socket. WP-4.9 now renders the covered routes in CI Chromium
  against real Paper; no local browser, manual visual review, or OCR was performed.
- Running-server, tunnel, or Web UI consumption of the WP-3.6 protections. The embedded transport
  enforces them in server-free tests; no browser, tunnel terminator, or reverse proxy exercised them.
- CLI commands beyond the skeleton; Python SDK client; TypeScript and Java SDKs.
- GitHub Action, examples, documentation site.
- Tier 1/2/3 entries and the full integration suite; the v1 smoke harness exists but intentionally earns no tier.
- Platform adapters for Folia, Velocity, BungeeCord, or standalone. The Bukkit adapter is
  server-validated only by the WP-1.8 smoke path; its command surface and remaining behavior are not.
- Additional bundled third-party dependencies beyond Netty and SnakeYAML; each addition needs a new
  relocation rule and verifier evidence. The real-server conflicting-library check is covered by the
  v1 smoke entry, but a numeric artifact size budget remains open; only the size report is implemented.

## Module inventory

| Path | State |
|---|---|
| `assets/` | CI-generated English/Japanese documentation screenshots and demo GIFs with a provenance, size, and hash manifest; no visual or OCR review |
| `.github/` | Issue forms, PR template, CODEOWNERS, Dependabot config, labels TSV, seven workflows including scheduled sandbox fuzzing |
| `api/` | `DeployMCService`, `ServerInfo`, `PlatformInfo`, `CapabilityState` value objects |
| `core/` | Version and capability value objects, capability catalog, SPI interfaces and value types, validated configuration loader and migration manager, host-provisioned token authentication, canonical sandbox resolver with localized rejection catalogs, sandboxed file operations service with revisions, atomic commits, and a host-wired validation gate, bounded content validators, a byte-preserving YAML scalar editor, the bounded JAR descriptor validator with host-supplied signature verification, the canonical deployment record model and coordinator, and the bounded `core.staging` boundary; fake adapter in test sources |
| `transport/` | `HttpBindConfig`, internal transport interfaces, limits/config, policy, logging, Netty HTTP/WebSocket server with 11 integration tests, classpath-only static asset handler with 12 tests, authentication/health gate with 4 tests, bounded effective-peer/Origin/rate/lockout web protections, and localized 401 responses |
| `platform/bukkit/` | Compile-only Bukkit adapter, generated descriptor, catalog-backed startup, token-aware startup and console token creation, and server-free tests |
| `platform/standalone/` | Build placeholder with configuration value object |
| `plugin/` | Shadow aggregator with mandatory relocations, final-JAR verifier, CI size report, descriptor, adapter classes, message catalog, relocated Netty/SnakeYAML, and `deploymc-web/` assets |
| `buildSrc/` | Java implementations of `PluginJarVerifierTask`, `PluginJarSizeTask`, and `PluginJarFixturesTask` for configuration-cache compatibility and reproducible fixtures |
| `docs/research/` | Naming, competitive, license, Bukkit descriptor, transport spike, and SnakeYAML 2.7 evidence; no hands-on server tests |
| `web/` | Hash-routed React 18 shell with sidebar/header/content/status layout, light/dark/system design tokens, shortcuts, catalog-key toasts, redacted error boundary, and localized states for all 11 inventory screens; checked-in generated REST/AsyncAPI client modules, bounded REST client, identity-scoped cache, conflict notice, and reconnecting WebSocket client; sandbox-relative file explorer with virtualized lazy tree, bounded search, multi-select, confirmed mutations, ETag conflicts, and cancelable uploads; 121 jsdom tests in 20 files and gzip/Brotli precompression; doctor and file explorer screens are API-connected; WP-4.9 rendered covered routes in CI Chromium, with no local browser or manual visual review |
| `cli/` | Buildable Rust workspace; no HTTP client |
| `sdk/python/` | Buildable package skeleton; no API client |
| `sdk/typescript/`, `sdk/java/` | Not created |
| `tools/build/` | One-command local verification for all eight toolchains, including a browser-free E2E structural check; Windows path workarounds |
| `tools/i18n/` | Working checker and tests |
| `tools/spec/` | Working specification linter and checker tests |
| `specification/` | REST, WebSocket, error, config, audit, deployment, JAR validation, content-validation, security, and observability contracts; finalized v1 threat model |
| `tests/` | Standalone ADR-0003 transport spike build, v1 compatibility harness with 27 offline tests and a real loaded-JAR staging subcommand, the installed Java 8 staging probe, conflicting-library and wrong-platform fixture plugins, deterministic sandbox corpus generator with 2,736 reject and 29 allow payloads plus a versioned per-OS manifest, deterministic JWT vector generator with a localhost mock JWKS server, manifest-pinned hostile archive, YAML, and log corpus generators, PART 35 coverage map, source-built versioned healthy plugin emitting 1.0.0/1.1.0 JARs, and the real-Paper Playwright E2E suite with its deterministic documentation-asset generator |

## How to verify this page

From the repository root, run `node tools/build/verify-all.cjs` to check every toolchain at once, or
the individual commands in [AGENTS.md](../../AGENTS.md) and [CONTRIBUTING.md](../../CONTRIBUTING.md).
On Windows the script handles the ASCII path and Cargo target workarounds described in
[environment.md](environment.md). If a command on this page fails, this page is wrong and must be
corrected in the same change that fixes or breaks it.

For PART 36, the final evidence branch ran `node tools/build/verify-all.cjs` with `PASS` for `web`,
`java`, `cli`, `python`, `spec`, `i18n`, and `compat`; current Gradle JUnit XML reports 473 tests,
0 failures, 0 errors, and 1 skipped symlink test. `git diff --check` produced no output and exited 0.
PRs #203-#207 each have passing post-merge CI, CodeQL, and Scorecard runs on `main`.

For WP-4.9, the final evidence branch ran `node tools/build/verify-all.cjs` with `PASS` for all eight
toolchains, including the browser-free `e2e` structural check; `git diff --check` exited 0. Real
Paper E2E was run only by CI at `46239105583`, with 10 tests passed, 4 explicit skips, and a passing
`e2e-v1.json`; the downloaded assets were inspected structurally before being committed under
`assets/`. PRs #262-#264 and their final evidence PR have passing required checks and post-merge
CI, CodeQL, and Scorecard runs on `main`.

For WP-5.1, the final evidence branch ran `node tools/build/verify-all.cjs` with `PASS` for all eight
toolchains, `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` with
`BUILD SUCCESSFUL`, and `git diff --check` with no output. Current Gradle JUnit XML reports 700
tests, 0 failures, 0 errors, and 1 skipped test. PRs #266 and #267 each had 18/18 required checks
pass and post-merge CI, CodeQL, and Scorecard runs succeed on `main`; the PART 35 hostile archives
were regenerated and fed through the real validator without changing manifest reader values.

For WP-5.2, the final evidence branch ran the same four checks with eight `verify-all.cjs`
toolchains `PASS`, `BUILD SUCCESSFUL`, and `git diff --check` output empty. Current Gradle JUnit
XML reports 732 tests, 0 failures, 0 errors, and 1 skipped test. PRs #269 and #270 each had 18/18
required checks pass and post-merge CI, CodeQL, and Scorecard runs succeed on `main`. The first
implementation-wide Java run exposed a Windows lock-file read assertion; the test was corrected to
read after release and then passed in both the targeted and full verification runs.

## Related documents

- [Roadmap](../../ROADMAP.md)
- [Project status](project-status.md)
- [Handoff](HANDOFF.md)
WP-5.4 merged its normative contract in PR #283 at `0d626a1`, rebase-merged its Java 8 `core.bundle`
implementation in PR #284 at `b0c1875`, and closes issue #75 with this final evidence PR. `core.bundle`
adds strict canonical `deploymc-bundle.json`, closed operation/health vocabulary, plan-before-begin,
all-artifact staging, per-operation `SnapshotStore` links, `operation.<index>` + `NOT_RUN` verification,
`DeploymentCoordinator` verification/rollback, `SnapshotStore.restoreForDeployment`, reverse-order
verified rollback, `RESTART_PENDING` for `UPDATE_FOLDER_PLUGIN`, `SAFE_STATE` on incomplete rollback,
and registration lifecycle; `BundleRequest` accepts null artifact collections and safe non-plugin
staging defaults; `BundleDeployerTest` server-free Java 8 evidence passed. Local `git fetch origin main`,
commitlint, `node tools/build/verify-all.cjs` 8/8 `PASS`, `spotlessCheck`, `git diff --check`, spec
`lint:bundle`, `node tools/spec/check-bundle.cjs`, `npm --prefix tools/spec run lint:bundle`, and CI
green passed; PR #284 `gh pr checks` all `pass`, `Devin Review` skipped, post-merge `CI` `46873714921`,
`CodeQL` `46873714859`, `Scorecard` `46873714856` `completed/success`. `specification/deployment/bundle.md`
marks `manifest`/`atomic-apply`/`snapshot-link`/`rollback` `IMPLEMENTED`; `health-checks`, `rest-route`,
`cli`, `github-action` `NOT_IMPLEMENTED`. No health-check execution, restart orchestration, real Paper
restart, REST route, CLI/Action, running server, full integration, E2E, or in-game command is claimed.
D-001/D-002 unchanged.

- [Research index](../research/README.md)
- [CI and enforced checks](ci.md)
- [Community configuration](community.md)
- [Pending decisions](decisions-pending.md)
- [Master development specification](DeployMC_Complete_Master_Development_Specification.md)

## WP-5.5 Restart orchestration (issue #76)

WP-5.5 is implemented through contract PR #286 (`d57f3420c4b0542425ae09b44da7abde772193a9`, contract `f876d40` rebased) and implementation PR #287 (`da12f0f68dd3d00737391ed7d734961d44cc0c3d`, commits `cbff782`, `a3d3ea5`, `f6f5922`). This final evidence PR closes issue #76.

Java 8 `core.restart` adds closed `shutdown-only`, `spigot-restart-script`, `none`; bounded `RestartRequest`; real scheduled countdown `0..3600` default `30`; `no-critical-tasks` and `minimum-interval` default `300`; no unknown checks; `save-all` success before shutdown with `1..600` timeout; no shutdown on save-all timeout/failure; `RestartController`, `SaveAll`, `RestartNotifier`, `RestartEventSink`, `RestartMessages`, `ServerControllerRestartAdapter`, `ServerControllerSaveAll`; `RESTART_PENDING -> RESTARTING` `shutdown-accepted`; `RESTART_PENDING -> FAILED` `restart-rejected`; `RESTARTING -> VERIFYING` `startup-recovery`; `mode=none` no restart transition. `core.spi.ServerController` remains source-compatible and gains fail-closed `saveAllWithConfirmation`, `shutdownAccepted`, `invokeSpigotRestartScript`.

Bukkit schedules world/player save-all on the global platform thread, returns confirmation only after completion, and fails closed on unknown/error. `BukkitRestartNotifier` sends localized legacy-compatible EN/JA messages per sender locale. `spigot-restart-script` remains a host-configured boundary; Bukkit `restartSupported=false`, no real script, and no supervisor restart is claimed. `shutdown-only` never claims an external supervisor will restart.

Web `RestartReconnect` / `RestartReconnectPanel` poll unauthenticated `/readyz`, bounded exponential backoff, max elapsed, readyz timeout, progress, no token/bearer in URL; `verified` only with persisted `VERIFYING` or `SUCCEEDED`. EN/JA 412 keys; `docs/i18n/STATUS.md`.

Evidence: implementation PR #287 `gh pr checks` all pass; local `git fetch origin main`, rebase, commitlint, `node tools/build/verify-all.cjs` 8/8 PASS, `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache`, `git diff --check`, `npm --prefix tools/spec run lint`; targeted `core.restart` 15 tests; Web 37/196; PR #287 post-merge CI `47079538469`, CodeQL `47079538501`, Scorecard `47079538548`. Contract PR #286 checks + post-merge CI `47066744104`, CodeQL `47066744101`, Scorecard `47066744151`. Japanese pre-merge/post-merge comments.

Boundaries: no restart command, REST restart route, in-game command, real Paper restart, real Spigot restart script, real supervisor, running server, Bukkit mock runtime, real browser, actual WebSocket product wiring, WP-5.6 verification execution, WP-5.7 rollback/safe-state, release, support tier. `RestartEventSink` is a seam. `listfiles.txt` untouched. D-001/D-002 unchanged.

## WP-5.6 Verification and health checks (issue #77)

WP-5.6 merged contract PR #289 (`acaf86188cd9329beae908a8d0ce60cdbea93eef`) and implementation PR #290 (`05648d232233fe88c2b6a154f87ee774aa0cc253`, four Conventional Commits `0a1772d`, `8da8ff7`, `2f1547b`, `f770562` rebased); this final evidence PR closes issue #77.

Java 8 `core.verification` adds `VerificationEngine`, `VerificationService`, closed seven-kind `VerificationCheckKind`, six-result `VerificationStatus`, immutable bounded `VerificationRequest/Check/Result/Summary`, `VerificationProbes`, host `ServerReadinessProbe`, `LogEvidenceProvider`, `CommandProbe`, `HttpProbe`, `CommandOutput`, `HttpProbeResult`, `CommandOutputMatch`, and `LocalHttpProbe`. Built-ins cover `PLUGIN_ENABLED`, `SERVER_READY` default 180, `NO_ATTRIBUTED_EXCEPTION`, `LOG_REGEX_MUST_APPEAR`, `LOG_REGEX_MUST_NOT_APPEAR`, `CONSOLE_COMMAND_OUTPUT`, `HTTP_PROBE`. Only all-required `PASSED` checks transition `VERIFYING -> SUCCEEDED checks-passed`; every other result is `VERIFYING -> FAILED check-failed`; `NOT_RUN`, `NOT_IMPLEMENTED`, `UNKNOWN`, `TIMEOUT`, `FAILED` cannot succeed. `NOT_RUN`, `NOT_IMPLEMENTED`, `UNKNOWN`, `TIMEOUT`, `FAILED`, `PASSED` are the complete result vocabulary.

`NO_ATTRIBUTED_EXCEPTION` requires complete known capture, known exception attribution, `captureCoversEnable`, `observationWindowComplete`, no unknown attribution, and no `TARGET` exception; `core.console.LogAttributionClassifier` applies ordered `TARGET`, `OTHER`, `UNATTRIBUTED`, `UNKNOWN` evidence. Command output requires host-configured `CommandProbe`, `CONSOLE_COMMAND` + `COMMAND_OUTPUT`, output support, completion/success/correlation/output completeness, no truncation, no dispatch-only inference. Local HTTP requires `LOCAL_HTTP_PROBE`, loopback-only `http` `127.0.0.0/8`/`::1`/`localhost`, no proxy, no redirects, no credentials, no query credentials, bounded connect/read timeouts and 1 MiB response, no non-loopback. Logs have full-window proof for negative checks and known attribution; output/log bounds are closed.

`VerificationService` reads persisted `DeploymentRecord` in `VERIFYING`, uses remaining absolute timeout from persisted `updatedAt`, `DeploymentCoordinator.withVerification`, then `system` `checks-passed`/`check-failed`, no target writes and no WP-5.7 rollback. Verification `name`, `result`, `messageKey`, `code` persisted with `DeploymentJson`; stable `verification.*` EN/JA `VerificationMessages`. WP-5.4 three-kind bundle vocabulary remains unchanged; no custom WP-5.6 checks widen it; `RESTARTING -> VERIFYING startup-recovery`, `mode=none`, and Web `/readyz` remain unchanged. `CapabilityKeys`/`CapabilityCatalog` and Bukkit report new capabilities fail-closed; Bukkit does not implement `VerificationService`, logs, command output, readiness, or local HTTP adapters yet.

Evidence: PR #290 all PR checks PASS; post-merge CI `47292574149`, CodeQL `47292573949`, Scorecard `47292574020`; contract PR #289 all PR checks PASS + post-merge CI `47284057250`, CodeQL `47284057350`, Scorecard `47284057465`; local commitlint, `node tools/build/verify-all.cjs` 8/8 PASS, `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache`, `git diff --check`, `.\gradlew.bat :core:test --console=plain --no-configuration-cache -q`; Japanese pre-merge/post-merge comments. Server-free; no real server/log/command/HTTP evidence, product platform wiring, full integration, browser, WebSocket, in-game, WP-5.7, release. `listfiles.txt` untouched; D-001/D-002 unchanged.

## WP-5.7 Automatic rollback, boot-loop protection, and safe state (issue #78)

WP-5.7 merged contract PR #292 and implementation PR #293 at `592ff9c`; this final evidence PR closes issue #78.

Java 8 `core.rollback` adds `RollbackPolicy`, `RollbackPlan`, `RollbackOperation`, `RollbackProgress`, `RollbackService`, `AutomaticRollback`, `RollbackRestart`, `RollbackRestartResult`, `RollbackResult`, `RollbackStatus`, `RollbackRequest`, `RollbackMessages`, `BootLoopGuard`, `BootLoopState`, `BootLoopStatus`, `BootLoopException`, `SafeStateService`, `SafeStateAcknowledgment`, `SafeStateAcknowledgmentStore`, `SafeStateException`. No-target-write `FAILED` no rollback; target-written `FAILED -> ROLLING_BACK target-modified` persists before restoration. `RollbackService` requires known schema/capability/snapshot/current revision, exact pre-deployment snapshots, failed-state snapshot ids, sandbox resolver, atomic restore, reverse `operationIndex`, no partial, `SnapshotStore.verify`, exact restored bytes/kind/deleted/directory/hash/size, then `RollbackRestart` with original `RestartMode`, bounded attempts, `NOT_IMPLEMENTED`/unknown no success. `ROLLED_BACK restore-verified` only after `RESTORED` + optional restart + original `VerificationCheck`s with original timeout + every `PASSED`. `ROLLBACK_FAILED restore-error`, `ROLLBACK_FAILED -> SAFE_STATE safe-state-entered`.

`BootLoopGuard` atomic restart-persistent independent `.deploymc` state; bounded `0..Long.MAX_VALUE`, no overflow, unknown/corrupt `SAFE_STATE`, `recordRestart`, `recordFailure`, `markStable(fullVerification)`, `markSafeState`; `maxRestartAttempts=0..10`, `maxConsecutiveFailures=1..100`; no auto reset `SERVER_READY`/`readyz`/`VERIFYING`/`UNKNOWN`/`NOT_RUN`; `maxRollbackAttempts=0..10`. `SAFE_STATE` terminal target-writes-unknown no auto restart/rollback/resume/clear/ack/outgoing. `SafeStateService.acknowledge` verified human `deployments.rollback`, RBAC + audit, non-system/non-requester/known `SAFE_STATE`, atomic `SafeStateAcknowledgment`, no restore/transition/restart/`ROLLED_BACK`.

Recovery `docs/guides/recovery.md`, `tools/recovery/recover.sh`, `recover.ps1`, offline no DeployMC/Java/plugin/network/secrets/eval/auto restart/ack, safe stop preserve `.deploymc`, backup, atomic replace, SHA-256, `UNKNOWN` refuse, `DELETED`/`DIRECTORY` semantics; `SnapshotStore` `.deploymc/history`; manual `ROLLBACK_FAILED` recovery. EN/JA `safe-state.*`/`rollback.*`/`boot-loop.*`/`recovery.*`/`verification.*`/`restart.*`. No new unauthenticated endpoint/RBAC permission; no WP-5.4/WP-5.6 changes; no NMS; no `Closes #78` intermediate.

Evidence PR #293 all PR checks PASS; post-merge CI `47454903731`, CodeQL `47454903778`, Scorecard `47454903769`; local `git fetch origin main`, rebase, commitlint, `node tools/build/verify-all.cjs` 8/8 PASS, `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache`, `git diff --check`, `node tools/i18n/check`, `:core:test --tests io.github.woxlo1.deploymc.core.rollback.*`, `npm --prefix tools/spec run lint`; Japanese verification + post-merge comments. Server-free/local only; no real restart, supervisor, Spigot script, running server, real snapshot/full restoration integration, browser, WebSocket, in-game command, full integration, real Cloudflare, release. `UNKNOWN`, `NOT_RUN`, `NOT_IMPLEMENTED`, `TIMEOUT`, `FAILED`, `ROLLBACK_FAILED`, `RESTARTING`, `RESTART_PENDING`, `RESTORED`, `VERIFYING`, `SAFE_STATE` no success. `listfiles.txt` untouched; D-001/D-002 unchanged; no v0.6.0 tag/support tier.

## WP-5.9 Fault injection and chaos tests (issue #80)

WP-5.9 merged in PR #301 at `59a0a93`; this final evidence PR closes issue #80.

Java 8 `core.deploy` exposes package-private fault seams: `DeploymentRecordStore.CommitHook` with `CommitStage` (`VALIDATE`, `TEMP_CREATE`, `WRITE`, `FORCE`, `MOVE`, `AFTER_MOVE`), `IdempotencyStore.EntryHook` with `EntryStage` (`TEMP_CREATE`, `WRITE`, `FORCE`, `MOVE`, `AFTER_MOVE`, `DELETE`), and package-private `DeploymentCoordinator.openForTest`. Production factories always pass `NOOP`; no system property, configuration key, REST route, command, or public API installs a hook, and a guard test asserts that no public coordinator method accepts either hook type. The test-only `FaultInjection` script injects `IOException`, disk-full, access-denied, or a simulated kill a bounded number of times.

`DeploymentChaosTest` injects at every record commit stage for all 29 transitions and simulates kills at `WRITE` and `AFTER_MOVE`. Every case asserts that the persisted record is exactly the source or target state, that `RecoveryPlanner.plan` returns a plan after reopening, and that an uncommitted transition retries successfully. It also injects into every idempotency reservation stage and the release path. `DeploymentEnvironmentFailureTest` covers disk-full and access-denied at five record stages plus a real Windows DOS read-only attribute, a real exclusive Windows file lock held between read and atomic replace, and a real POSIX read-only transactions directory.

Known limitations: after an `AFTER_MOVE` kill, a durable idempotency reservation without a record fails closed as `deployments.record-corrupt` and needs the documented manual release; automatic reconciliation is `NOT IMPLEMENTED`. Disk-full is simulated because filling a real disk is destructive. The POSIX permission case runs on Ubuntu CI and is skipped on Windows.

Evidence: PR #301 all required checks PASS; post-merge CI `48244158567`, CodeQL `48244158052`, Scorecard `48244158059`; local `git fetch origin main`, commitlint, `node tools/build/verify-all.cjs` 8/8 PASS, `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache`, `git diff --check`; Java 842 tests (0 failures, 0 errors, 2 skipped), Web 39 files / 221 tests. Server-free; no running server, browser, WebSocket peer, or production Paper. `listfiles.txt` untouched; D-001/D-002 unchanged; no release or support tier.

## WP-6.1 Log capture layer (issue #81)

WP-6.1 merged in PR #303 at `a08681e`; this final evidence PR closes issue #81.

Java 8 `core.log` adds `LogLevel` (closed `TRACE`/`DEBUG`/`INFO`/`WARN`/`ERROR`/`FATAL`/`UNKNOWN` with explicit JUL mapping), bounded immutable `CapturedLogRecord` (timestamp, level, logger, thread, message, throwable, attribution), `LogSink`, attach/detach `LogCapture`, and `LogCaptureGuard` (per-thread recursion drop, contained sink failures). `LogAttributionClassifier` now also returns the matched plugin name from the same ordered heuristic; `TARGET`/`OTHER`/`UNATTRIBUTED`/`UNKNOWN` semantics are unchanged, and `UNKNOWN` is never treated as unattributed.

`platform.bukkit` adds `Log4jLogCapture` (appender attached to the server `LoggerContext`, removed from the root logger and configuration and stopped on detach), `JulLogCapture` (root-handler fallback, removed and closed on detach), and `LogCaptureFactory` (Log4j only when its core classes are visible). Class-loader handling: the appender is instantiated by the plugin loader, registers no Log4j plugin descriptor, and is fully detached before unload. `log4j-api`/`log4j-core` 2.20.0 are `compileOnly`, and `log4j-core` is `testImplementation` only in `platform/bukkit`; they are never bundled in the plugin JAR. Apache-2.0, Java 8 compatible, pinned after the Log4Shell fixes, with the evaluation recorded in `docs/development/log-capture.md`.

`log.capture`, `log.capture.structured`, and `log.attribution` stay `UNAVAILABLE` because no host consumer is wired yet; WP-6.2 (ring buffer and filters) and WP-6.3 (WebSocket console) consume the layer later.

Evidence: PR #303 all required checks PASS; post-merge CI `48250807682`, CodeQL `48250807680`, Scorecard `48250807671`; local `git fetch origin main`, commitlint, `node tools/build/verify-all.cjs` 8/8 PASS, `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache`, `git diff --check`; Java 856 tests (0 failures, 0 errors, 2 skipped), Web 39 files / 221 tests. The capture tests attach to a real Log4j 2 logger context and the real JUL root logger in the test JVM. Server-free; no running server, browser, WebSocket peer, or production Paper; no cross-version parity while D-001 is open. `listfiles.txt` untouched; D-001/D-002 unchanged; no release or support tier.

## WP-6.2 Ring buffer and query (issue #82)

WP-6.2 merged in PR #305 at `dac0dac`; this final evidence PR closes issue #82.

Java 8 `core.console` adds `LogFilterParser` for the PART 24.8 language with `FilterEvent`, `LogFilter`, `LogFilterException`, and `LogFilterLimits`. Grammar: `OR`/`AND`/`NOT` with parentheses (precedence `NOT` > `AND` > `OR`), `level` comparisons (`>=`, `<=`, `>`, `<`, `=`, `==`) over `TRACE < DEBUG < INFO < WARN < ERROR < FATAL`, exact `logger`/`plugin`/`thread`/`text` matches, `/regex/` literals with `find()`, `text~` substring, and `since`/`until` time predicates. Unknown fields, levels, operators, durations, and timestamps are rejected with stable codes; an unknown event level never matches. Declared limits are 4096 expression characters, 256 regex characters, 16 nested groups, and a 365-day relative duration. Regex bodies are compiled once and reject backreferences and nested quantifiers before evaluation; this is a strict-limit mitigation, not a linear-time proof.

`LogRingBuffer` bounds records at 5,000 and 8 MiB by default, counts payload characters plus fixed overhead, drops the oldest entry instead of blocking, and always keeps the newest record. Timestamp and level indexes plus a sequence map serve `LogQuery` (time range, level set, shared filter, `afterSequence`, limit) and `LogQueryResult` (oldest/newest sequence, dropped count for an explicit `console.gap`, truncation). The formal grammar, AST notation, limits, regex safety, and rejection codes are in `specification/console/filter-expression.md`.

`LogFilterVectorTest` consumes `tests/fixtures/filter-vectors/filter-vectors.json` and matches every accepted canonical AST and `expectedMatch` and every rejected reason code. The `level<=INFO` vector was corrected because a `WARN` event is more severe than `INFO`, and the manifest now marks Java as `implemented` while TypeScript and Rust remain `not-implemented`. No CLI, Web UI, REST endpoint, or in-game command consumes the language yet.

Evidence: PR #305 all required checks PASS; post-merge CI `48257843402`, CodeQL `48257843329`, Scorecard `48257843406`; local `git fetch origin main`, commitlint, `node tools/build/verify-all.cjs` 8/8 PASS, `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache`, `git diff --check`, and the 7 Python filter-vector tests; Java 866 tests (0 failures, 0 errors, 2 skipped), Web 39 files / 221 tests. Server-free; no running server, browser, WebSocket peer, or production Paper; no cross-version parity while D-001 is open. `listfiles.txt` untouched; D-001/D-002 unchanged; no release or support tier.

## WP-6.3 WebSocket console channel (issue #83)

WP-6.3 merged in PR #307 at `4e0b470`; this final evidence PR closes issue #83.

Java 8 `core.console` and `transport` add the console channel on `/api/v1/ws`: `ConsoleEvent` (bounded `console.line`, `console.gap`, and `server.notice` pong envelopes), `ConsoleEventPublisher` (ring-buffer sink, bounded backfill, filtered subscriptions, per-event re-authorization), `ConsoleWebSocketListener` (`subscribe`/`unsubscribe`/`ping` with `filters.expression`), `CompositeWebSocketListener`, and `WebSocketSessionSequences` (one reference-counted per-connection envelope sequence shared by the console, deployment, and gap notices). Malformed control frames and invalid filters are ignored fail-closed and never widen into an unfiltered stream.

Transport hardening: per-identity WebSocket connection limit (`limits.max-websocket-connections-per-identity`, default 5) on top of the global cap; 20-second writer-idle ping heartbeat with a 60-second reader-idle default; `onClose` delivered on teardown; permission loss removes listener subscriptions before a 4403 close and keeps the connection when a listener still needs it; outbound queue gap notices are AsyncAPI envelopes with an injectable factory and only `dropped` in the payload.

`platform.bukkit.ConsoleRuntime` wires capture to the buffer and channel (`console.enabled`, `console.buffer-lines`), detaches on disable, and shares the connection sequence with the deployment channel. `log.capture`, `log.attribution`, and (with Log4j core) `log.capture.structured` are advertised. The Web client has bounded subscribe/unsubscribe builders and strict `console.line`/`console.gap` parsers. The contract is in `specification/console/websocket-console.md`.

Remaining deviations: the transport-level WebSocket permission is connection-wide, so a per-channel role loss that the transport does not notice is enforced by the per-event authorization skip; the JUL fallback approximates the thread name; gap notices omit `lastDeliveredSequence`.

Evidence: PR #307 all required checks PASS (the macOS CLI job first hit a GitHub runner-capacity failure and passed on rerun); post-merge CI `48280231770`, CodeQL `48280231644`, Scorecard `48280231565`; local `git fetch origin main`, commitlint, `node tools/build/verify-all.cjs` 8/8 PASS, `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache`, `git diff --check`; Java 883 tests (0 failures, 0 errors, 2 skipped), Web 40 files / 237 tests. Server-free; no running server, browser, WebSocket peer, or production Paper; no cross-version parity while D-001 is open. `listfiles.txt` untouched; D-001/D-002 unchanged; no release or support tier.

## WP-6.4 Command execution (issue #84)

WP-6.4 merged in PR #309 at `933719a` and PR #310 at `06f4632`; this final evidence PR closes issue #84.

Java 8 `core.console` adds `CommandPolicy` (host allow/deny/confirm globs, deny-first evaluation, bounded patterns), `UnsafeCommandGuard` (closed, non-configurable block for server stop/restart/reload and DeployMC lifecycle re-entry), `CommandRateLimiter` (per-identity fixed window, bounded keys), `CommandConfirmationStore` (256-bit one-time tokens bound to identity and command, 60-second expiry, bounded pending), `ConsoleCommandService` (closed outcomes, platform dispatch mapping, audit callback), `CommandOutcome`, and `CommandResult`. Only `EXECUTED` and `SCHEDULED` are success.

`core.spi.ConsoleBridge.dispatchCommand` returns the platform dispatch result. The Bukkit bridge reports `EXECUTED`/`NOT_FOUND` from the server boolean on the primary thread and `SCHEDULED` after scheduling, because the result is not observable off-thread. The transport console listener handles `console.command` frames with request-id validation, requires `console.command` in addition to the connection's `console.read`, executes through the service, and returns an AsyncAPI `console.command.result` envelope. Every attempt is audited as `console.command` with the authenticated actor and a closed outcome. `ConsoleRuntime` wires the policy, rate limit (`console.command-rate-limit-per-minute`, default 10), confirmation store, dispatcher, and audit adapter. AsyncAPI declares `ConsoleCommand` and `ConsoleCommandResult`, and the Web client has bounded frame builders and a strict result parser.

Not implemented: the REST command route, the in-game command, the Web console input, and command output capture. The Bukkit primary-thread branch has no real-server evidence.

Evidence: PR #309 and PR #310 all required checks PASS; post-merge for `06f4632`: CI `48493302914`, CodeQL `48493302871`, Scorecard `48493302918`; local `git fetch origin main`, commitlint, `node tools/build/verify-all.cjs` 8/8 PASS, `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache`, `git diff --check`, `node tools/i18n/check`; Java 894 tests (0 failures, 0 errors, 2 skipped), Web 40 files / 250 tests. Server-free; no running server, browser, WebSocket peer, or production Paper; no cross-version parity while D-001 is open. `listfiles.txt` untouched; D-001/D-002 unchanged; no release or support tier.

## WP-6.5 Console UI (issue #85)

WP-6.5 merged in PR #312 at `4d38764`; this final evidence PR closes issue #85.

Web console adds `web/src/console/ansi.ts` (bounded SGR parser into text runs with fixed class tokens; every other escape sequence is stripped; no markup is produced), `filters.ts` (level/logger/text/regex model, bounded and validated presets in local storage, invalid or unsafe regexes match nothing), `records.ts` (deduplicating client buffer with 5,000-record / 8 MiB caps, newest-record retention, gap accounting, export formatting), and `history.ts` (bounded command history with prefix suggestions).

`ConsolePanel` renders the console route: a fixed-row virtualized log list over the console WebSocket channel with ANSI styling, level/logger/text/regex filters, saved presets, pause/resume auto-scroll, stack-trace folding, selection with copy and export, gap notices, command input with history suggestions and the one-time confirmation round trip, and an explicit unavailable state after a fatal close. `WebSocketClient.sendFrame` sends already-bounded channel frames only while the socket is open. The `console.line` transport event appends the formatted throwable to the bounded message because the AsyncAPI payload has no throwable field.

The Web budget was recalibrated to the measured 115953-byte total, 59912-byte largest chunk, and 5456712-byte JAR (total budget 125000, largest-chunk budget 65000, JAR budget unchanged). A CodeQL alert on a deliberately catastrophic regex in a test was removed by constructing the pattern at runtime instead of suppressing the alert.

Evidence: PR #312 all required checks PASS; post-merge CI `48504892669`, CodeQL `48504892613`, Scorecard `48504892626`; local `git fetch origin main`, commitlint, `node tools/build/verify-all.cjs` 8/8 PASS, `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache`, `git diff --check`, `node tools/i18n/check`; Java 895 tests (0 failures, 0 errors, 2 skipped), Web 45 files / 340 tests including the axe sweep. One full Web run hit the pre-existing `DoctorPanel` Japanese-label timing flake and passed on rerun. Server-free and jsdom-only; no real browser, running server, or WebSocket peer; manual screen-reader rows remain NOT RUN; no cross-version parity while D-001 is open. `listfiles.txt` untouched; D-001/D-002 unchanged; no release or support tier.


## WP-6.6 Load and robustness tests (issue #86)

WP-6.6 merged in PR #314 at `1749cb4`; this final evidence PR closes issue #86.

Server-free smoke tests, not benchmarks or soak evidence. `LogFloodTest` floods the bounded ring buffer with 50,000 records and asserts the record and byte caps, dropped count, newest sequence, a working filtered query, and six-level index bounds. `ConsoleChannelLoadTest` proves the console publisher never blocks on 200 always-full clients while 20,000 records are produced. `WebSocketRobustnessTest` sends six malformed WebSocket frames (unmasked, binary, invalid UTF-8, huge declared length, reserved opcode, random bytes) and verifies the transport still answers `/healthz` and accepts a new upgrade, then runs 30 reconnect cycles under a per-identity cap of one to prove slot release. Web `load.test.ts` floods the client buffer with 100,000 entries and checks caps, retention, ids, and the oversized-entry case; `reconnect-storm.test.ts` drives 100 failed cycles and checks the attempt limit, maximum backoff, one pending reconnect, and disconnect cancellation. Elapsed-time assertions are documented smoke bounds; no CPU, allocation, heap, or GC measurement is taken. `docs/development/load-robustness.md` records the matrix.

Evidence: PR #314 all required checks PASS; post-merge CI `48510995291`, CodeQL `48510995219`, Scorecard `48510995183`; local `git fetch origin main`, commitlint, `node tools/build/verify-all.cjs` 8/8 PASS, `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache`, `git diff --check`; Java 900 tests (0 failures, 0 errors, 2 skipped), Web 47 files / 344 tests. Server-free; no running server, real WebSocket peer, real browser, sustained soak, or profiler; the malformed-frame corpus is a fixed six frames, not coverage-guided fuzzing; no cross-version parity while D-001 is open. `listfiles.txt` untouched; D-001/D-002 unchanged; no release or support tier.

## WP-7.1 API v1 consolidation (issue #87)

WP-7.1 merged across PRs #317, #318, #319, #320, #321, and #322; this final evidence PR closes issue #87.

`specification/api/CHANGELOG.md` records the v1 surface and the deprecation policy, and `openapi.yaml` declares `Deprecation`/`Sunset` header components. `tools/spec/check-breaking.cjs` compares `openapi.yaml` with the reviewed baseline `specification/api/baseline/openapi.yaml` and reports removed paths, operations, parameters, responses, media types, schema properties, enum values, type changes, new required fields or parameters, removed schemas, and removed security as breaking; additive changes are informational and `--write-baseline` is the explicit refresh path. `tools/spec/check-error-catalog.cjs` validates the catalog table and requires every OpenAPI `urn:deploymc:error` code to be catalogued. Both run in the spec lint chain.

`DeploymentApiHandler` now emits catalogued codes and maps `DeploymentException` to its catalogued HTTP status (unknown codes fail closed to 500 `server.internal`), `files.invalid-range` is 416 everywhere, the uncatalogued `metrics.*` codes are gone, and `internal.error` is Reserved in favor of `server.internal`. `GET /api/v1/deployments` supports `cursor`/`limit`/`nextCursor` with an opaque cursor and stable `createdAt` descending then id ordering, every deployment operation documents the transport's real 429 and `RateLimit-*` headers, and the unused `Idempotency-Key` component was removed. The Web client was regenerated and follows cursors.

Evidence: PRs #317-#322 all required checks PASS (the macOS CLI runner-capacity failure on #319 was resolved by rerun, and #321's Windows load-test smoke bound was widened after a shared-runner timeout); local `git fetch origin main`, commitlint, `node tools/build/verify-all.cjs` 8/8 PASS, `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache`, `git diff --check`; Java tests and Web 47 files / 345 tests pass. Server-free; no running server, browser, WebSocket peer, or production Paper; no cross-version parity while D-001 is open. `listfiles.txt` untouched; D-001/D-002 unchanged; no release or support tier.

## WP-7.2 Webhooks (issue #88)

WP-7.2 merged across PRs #324, #325, #326, #327, #328, #329, and #330; this final evidence PR closes issue #88.

Java 8 `core.webhook` adds SSRF-safe target validation, HMAC signatures, the bounded event/payload/delivery models, the registration model and store, the delivery dispatcher with retry policy, and the delivery log with redelivery and audit callbacks. `WebhookTarget` accepts only bounded `http`/`https` URLs without user info, resolves the host at delivery time, and rejects the whole result if any resolved address is loopback, any-local, link-local, site-local, multicast, `0.0.0.0/8`, carrier-grade NAT, IETF protocol assignments, a TEST-NET range, benchmarking, `240.0.0.0/4`, IPv4-mapped IPv6, `fc00::/7`, or `2001:db8::/32`; `webhooks.allow-private-targets` (default false) is the host opt-in. `WebhookSignature` signs `<unix seconds>.<exact body bytes>` with HMAC-SHA256, writes `X-DeployMC-Signature: t=...,v1=...`, requires a 32-byte secret, rejects duplicated or unknown header fields, compares in constant time, and bounds replay with a 300-second default tolerance.

`WebhookEventType` is a closed vocabulary (`deployment.state`, `file.changed`, `snapshot.created`, `snapshot.restored`, `auth.denied`, `server.restarting`) whose payload keys are references, ids, hashes, or closed enums only; `WebhookEvent`, `WebhookPayload`, `WebhookDelivery`, `SendResult`, and `WebhookJson` are immutable, canonical-JSON, and bounded. `WebhookRegistration` validates the target and an event subset, keeps the 32-byte secret out of `toString`, `equals`, `hashCode`, and `toJson`, and persists only in canonical form (8 KiB maximum); `WebhookRegistrationStore` and `WebhookDeliveryStore` write atomically under the plugin data folder.

`WebhookDispatcher` re-validates the target before every attempt, signs the payload, sends with a 10-second timeout, and persists `DELIVERED`, `FAILED` with the next attempt time, or `DEAD_LETTER`; a non-retryable rejection dead-letters immediately, one attempt per webhook id may be in flight, and the pending set is bounded (default 1024, maximum 4096). `WebhookRetryPolicy` is bounded exponential backoff with saturating arithmetic (5 attempts, 30-second base, one-hour cap, optional deterministic jitter). `WebhookDeliveryLog` serves newest-first pages with a hash-bound opaque cursor, `WebhookRedeliveryService` creates at most one linked redelivery per original, and `WebhookAudit` records `webhooks.deliver` outcomes.

`WebhookApiHandler` serves `/api/v1/webhooks`: `GET`/`POST` on the collection, `DELETE /{id}`, `POST /{id}/test`, and `GET /{id}/deliveries`, all under `webhooks.manage`. The create response returns the signing secret once; summaries never include it; mutations are audited as `webhooks.register` or `webhooks.deliver` with bounded ids only, and an unknown or malformed id is reported as `webhooks.not-found`. `platform.bukkit.WebhookRuntime` opens both stores, builds the dispatcher and handler with `WebhookHttpSender`, reads `webhooks.allow-private-targets`, and refuses startup instead of silently disabling webhooks when a store fails. `docs/guides/webhooks.md` documents the wire format and shared vector, and TypeScript, Python, Java, and Rust samples verify the same signature.

Known limitations: `WebhookHttpSender` connects by hostname after validation, so a DNS-rebinding window remains in the sender even though the core validates every resolved address. No test performs real network delivery: every dispatcher and REST test uses a fake sender, and the real HTTP sender is unexercised. No product event source dispatches webhooks yet; only the REST test route dispatches a synthetic event. No Web UI consumes the routes (the generated client is the only Web change), and no running server exercised the Bukkit wiring.

Evidence: PRs #324-#330 all required checks PASS; local `git fetch origin main`, commitlint, `node tools/build/verify-all.cjs` 8/8 PASS, `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache`, `git diff --check`; Java 1030 tests (0 failures, 0 errors, 4 skipped), Web 47 files / 345 tests. Server-free; no running server, real webhook receiver, browser, WebSocket peer, or production Paper; no cross-version parity while D-001 is open. `listfiles.txt` untouched; D-001/D-002 unchanged; no release or support tier.
## WP-7.3 Public Java API (issue #89)

WP-7.3 implementation merged in PRs #331 (contract), #333 (extension contracts, registry, Bukkit ServicesManager), #334 (validator, hook, and event delivery pipelines), and #335 (Javadoc, signature gate, and sample plugin). This final evidence PR closes issue #89. The Java 8 `api/` module has immutable public values, bounded registration and delivery, a static lookup fallback, and a Bukkit service lifecycle. `examples/java-api-plugin/` compiles and tests service lookup, registration, and cleanup.

The compatibility gate is `:api:apiSignatureCheck` against checked-in `javap -public -s` output, with `:api:dumpApiBaseline` for reviewed changes. It is not japicmp; there is no released baseline JAR. Maven Central publication plumbing and dry-run remain NOT IMPLEMENTED while D-003 is open. API pipelines have no product deployment or host invocation. Evidence is server-free: no running server, Bukkit mock, browser, E2E, full integration suite, or in-game command exercised the API. No publication, support tier, or release is claimed.

Local final-evidence verification: `git fetch origin main` succeeded; `npx --yes @commitlint/cli --config commitlint.config.cjs --from origin/main --to HEAD` exited 0; `node tools/build/verify-all.cjs` reported all eight toolchains `PASS`; `.\gradlew.bat spotlessCheck --console=plain --no-configuration-cache` initially failed on the non-ASCII checkout path while removing generated cache directories, then succeeded from ASCII drive `Q:\` (`BUILD SUCCESSFUL in 12s`); `git diff --check` had no findings. PR checks and post-merge workflows for this final evidence PR remain pending until they run.
## WP-7.4 TypeScript SDK (issue #90)

WP-7.4 merged its contract in PR #340 and its implementation in PR #341 at `e1ea725`; this final evidence PR closes issue #90. The `sdk/typescript` package provides generated REST and AsyncAPI types, an ESM/CJS client, API-token and Cloudflare service-token helpers, bounded retry policy, cursor pagination, typed Problem Details errors, and webhook-signature helpers. The package remains private pending D-003.

Local evidence: TypeScript typecheck, ESM/CJS builds, and 11 webhook tests passed. The repository verifier passed Web, CLI, Python, specification, i18n, compatibility, and E2E checks; Java/Spotless local execution was blocked by generated-directory locks in the non-ASCII OneDrive checkout. PR #341 merge checks succeeded except the macOS CLI job, which was queued and then cancelled by GitHub Actions; it is recorded as cancelled, not passed. No npm publication, live WebSocket peer, running server, browser, or full integration run is claimed. D-001/D-002/D-003 remain unchanged; no release or support tier.
