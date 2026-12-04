# Verification and health-check contract

> **Status: WP-5.6 normative contract and core implementation (2026-12-04).** Contract PR #289
> and implementation PR #290 are merged. Java 8 `core.verification` implements `VerificationEngine`,
> `VerificationService`, closed checks/results, bounded host probes, log attribution, local HTTP
> probing, EN/JA localization, persisted results, and fail-closed `VERIFYING` transitions. No platform
> product wiring, real server evidence, restart success claim, REST route, or in-game consumer is
> added. The deployment state machine remains [`state-machine.md`](state-machine.md). Rollback
> execution and safe-state recovery remain WP-5.7.

## 1. Scope

`core.verification` verifies a deployment already in persisted `VERIFYING`. It does not modify
target files. `mode=none` restart and WP-5.5 reconnect remain separate. A persisted `VERIFYING` or
`SUCCEEDED` state is not a success claim by itself; `SUCCEEDED` is reached only by `checks-passed`.
No `NOT_RUN`, `UNKNOWN`, `NOT_IMPLEMENTED`, `SKIPPED`, timeout, or unavailable capability can lead
to `SUCCEEDED`. Every result has a stable machine code and a localized message key.

The existing WP-5.4 bundle vocabulary is unchanged. Bundle `PLUGIN_ENABLED`, `SERVER_READY`, and
`NO_ATTRIBUTED_EXCEPTION` declarations are consumed only through this package; unknown checks remain
rejected and missing results fail closed. Custom WP-5.6 checks cannot widen the bundle vocabulary.

## 2. Closed check kinds

| Kind | Meaning | Required host evidence |
|---|---|---|
| `PLUGIN_ENABLED` | target plugin is present and enabled | `PluginInspector`, plugin name, `plugins.enable-state` |
| `SERVER_READY` | server reached ready after startup | host `ServerReadinessProbe`; no inference from platform name |
| `NO_ATTRIBUTED_EXCEPTION` | no exception attributed to target in grace window | complete log capture, `LOG_CAPTURE`, `LOG_ATTRIBUTION`, deployment-window bounds; unknown attribution is not success |
| `LOG_REGEX_MUST_APPEAR` | bounded regex appears in attributed or unattributed log within timeout | complete log capture, bounded regex, bounded message length |
| `LOG_REGEX_MUST_NOT_APPEAR` | bounded regex never appears in log within timeout + grace | complete log capture, full observation window, bounded regex, bounded message length |
| `CONSOLE_COMMAND_OUTPUT` | host command completes and expected output matches | `CONSOLE_COMMAND`, `COMMAND_OUTPUT`, `CommandProbe`, host-configured command, expected bounded regex/output, timeout |
| `HTTP_PROBE` | local HTTP endpoint returns expected status/body | `LOCAL_HTTP_PROBE`, `HttpProbe`, loopback-only `http` URL, no credentials, no redirects, bounded response, timeout |

There is no unknown kind. `PLUGIN_ENABLED` missing plugin, missing `PluginInspector`, disabled
plugin, unknown capability, or unknown state is `FAILED` / `NOT_RUN`, never success. `SERVER_READY`
missing probe is `NOT_RUN`. `NO_ATTRIBUTED_EXCEPTION` missing complete log capture/attribution is
`NOT_RUN`. `CONSOLE_COMMAND_OUTPUT` missing `COMMAND_OUTPUT` or `CommandProbe` is `NOT_RUN`.
`HTTP_PROBE` missing local probe or local-URL safety proof is `NOT_RUN`. `CONSOLE_COMMAND` dispatch
alone is not output correlation.

## 3. Result vocabulary and bounds

Closed `VerificationStatus`: `PASSED`, `FAILED`, `TIMEOUT`, `NOT_RUN`, `NOT_IMPLEMENTED`, `UNKNOWN`.
Only `PASSED` is success. `NOT_IMPLEMENTED` is never success. `UNKNOWN` is never success.

- `timeoutSeconds` bounded `0..600` for WP-5.4 bundle checks and `1..1800` for standalone checks;
  built-in `SERVER_READY` default `180`; total `VERIFYING` timeout is absolute and persisted.
- `gracePeriodMillis` bounded `0..60000`; grace applies after countdown/capture start and cannot
  extend beyond total verification timeout. `LOG_REGEX_MUST_NOT_APPEAR` requires a full window.
- `maxChecks` `100`; names `1..128`; target plugin names `1..256`; regex length `1..256`;
  log message bound `1 MiB`; console output bound `1 MiB`; HTTP response bound `1 MiB`.
- Host-configured `CONSOLE_COMMAND_OUTPUT` commands are not accepted from unauthenticated request
  data and are not constructed from file paths. Unknown checks are rejected before execution.
- No unbounded thread, retry loop, subscription, or HTTP request. Subscriptions are closed.
  Scheduler tasks are cancelled. Interrupted callers restore interrupt status. Failure does not
  become `PASSED` by swallowing exceptions.
- `NOT_RUN` is emitted for missing capability, unavailable host evidence, interrupted setup, or no
  authoritative result. `UNKNOWN` is emitted for malformed/unparseable evidence. `TIMEOUT` is
  emitted when timeout prevents a conclusion.

## 4. Built-in verification

`PLUGIN_ENABLED` reads an immutable `PluginInspector` snapshot. Matching is exact plugin name;
unknown plugin load state is not disabled or enabled. `SERVER_READY` calls host-supplied readiness,
not a platform-name assumption. `NO_ATTRIBUTED_EXCEPTION` uses `core.console` log attribution rules:
high-confidence logger name, bracketed name, or classloader evidence where available. `ERROR` /
`SEVERE` exception attribution is failure; unknown attribution is not proof of no attributed
exception. `NO_ATTRIBUTED_EXCEPTION` passes only after full timeout + grace with complete capture.

Custom log checks operate on immutable `ConsoleLine` snapshots or a bounded `ConsoleBridge`
subscription. `LOG_REGEX_MUST_APPEAR` passes on first matching line after start. `LOG_REGEX_MUST_NOT_APPEAR`
passes only after full timeout + grace with no matching line. Regex is Java `Pattern`, bounded, no
unknown flags. Capture incompleteness is `NOT_RUN`.

## 5. Console command output

`CONSOLE_COMMAND_OUTPUT` is a host-configured `CommandProbe`, not raw `ConsoleBridge.dispatchCommand`
as proof. `CommandOutput` records completion, success, bounded output, timeout, and truncation. No
output match can pass when command dispatch failed, output is truncated, correlation is unknown, or
`COMMAND_OUTPUT` is unavailable. Expected output is a bounded regex or exact output according to
closed `CommandOutputMatch`. No NMS. Commands run on platform-correct scheduler through `CommandProbe`.

## 6. Local HTTP probe

`HTTP_PROBE` is a host-configured `HttpProbe`. Core `LocalHttpProbe` permits only `http` loopback
URLs: `127.0.0.0/8`, `::1`, and `localhost`. `https`, non-loopback, wildcard, IPv4-mapped non-loopback,
userinfo, query credentials, `file`, `jar`, `ftp`, and `UNIX` socket URLs are rejected. Redirects
are not followed. No `Authorization`, `Cookie`, or token headers are added. Connect/read timeouts
are bounded, response size is bounded, status and optional bounded body regex are checked. A non-200
or expected-status mismatch, timeout, malformed response, or truncated response is `FAILED` / `TIMEOUT`
as appropriate, never `PASSED`. Network access does not weaken sandbox file safety. `HTTP_PROBE`
custom checks are not part of WP-5.4 bundle `healthChecks`.

## 7. Deployment persistence

On entering `VERIFYING`, `VerificationService` reads persisted `DeploymentRecord`, uses
remaining absolute timeout, writes verification results with `DeploymentCoordinator.withVerification`,
then calls `VERIFYING -> SUCCEEDED checks-passed` only if every required check is `PASSED`, else
`VERIFYING -> FAILED check-failed`. `DeploymentRecord.verification` contains closed result names,
stable check names, and localized `messageKey`. No target-file writes. `FAILED` does not automatically
roll back in WP-5.6; WP-5.7 owns `FAILED -> ROLLING_BACK`, safe state, and human acknowledgment.
`RestartRecovery` `RESTARTING -> VERIFYING startup-recovery` is unchanged; restart reconnect success
is not `SUCCEEDED`. `UNKNOWN`, `NOT_RUN`, `NOT_IMPLEMENTED`, `TIMEOUT`, `FAILED` are clear user-facing
failure reasons, not silent success.

## 8. Localization and compatibility

User-facing messages go through EN/JA i18n catalogs. No hard-coded prose. Stable codes include
`verification.not-run`, `verification.unknown`, `verification.not-implemented`,
`verification.timeout`, `verification.check-failed`, `verification.plugin-not-found`,
`verification.plugin-disabled`, `verification.server-not-ready`, `verification.log-capture-unavailable`,
`verification.log-attribution-unknown`, `verification.command-unavailable`, `verification.output-truncated`,
`verification.http-unsafe-url`, `verification.http-timeout`, `verification.http-failed`,
`verification.checks-passed`. `core.verification` compiles Java 8, no NMS, no secrets in messages.
No unauthenticated endpoint is added. Existing `deploy.verification` configuration remains normative;
`fail-patterns` / `success-patterns` are bounded regex configuration, not proof by themselves.
