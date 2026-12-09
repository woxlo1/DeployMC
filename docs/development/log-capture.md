# Log capture (WP-6.1)

This page records the WP-6.1 log-capture layer. Evidence is server-free: the tests attach to a real
Log4j 2 logger context and the real JUL root logger inside the test JVM, not to a running server.

## What exists

- `core.log.LogLevel`: closed normalized vocabulary (`TRACE`, `DEBUG`, `INFO`, `WARN`, `ERROR`,
  `FATAL`, `UNKNOWN`) with explicit JUL mapping. Unknown input stays `UNKNOWN`.
- `core.log.CapturedLogRecord`: immutable, bounded record with timestamp, level, logger name,
  thread name, message, formatted throwable, heuristic attribution state, and attributed plugin.
- `core.log.LogSink`: host-supplied non-blocking consumer.
- `core.log.LogCapture`: attach/detach lifecycle.
- `core.log.LogCaptureGuard`: per-thread recursion guard that also contains sink failures.
- `platform.bukkit.Log4jLogCapture`: attaches a Log4j 2 appender to the server's existing
  `LoggerContext`.
- `platform.bukkit.JulLogCapture`: fallback handler on the JUL root logger.
- `platform.bukkit.LogCaptureFactory`: selects Log4j 2 only when its core classes are visible,
  otherwise JUL.

## Structured record and bounds

| Field | Bound |
|---|---|
| Level name | 32 chars |
| Logger name | 256 chars |
| Thread name | 128 chars |
| Message | 65536 chars |
| Throwable | 32768 chars |
| Plugin name | 256 chars |

Truncation keeps a trailing `...[truncated]` marker and never splits a surrogate pair.

## Attribution heuristics

Attribution is a heuristic, not proof. `core.console.LogAttributionClassifier` applies these rules
in order and returns the first match:

1. The logger name equals the plugin name.
2. The message starts with `[PluginName]`.
3. The logger name starts with the plugin name plus a dot.
4. The logger name equals the plugin main-class package.
5. The logger name starts with the plugin main-class package plus a dot.

`TARGET` means one plugin matched, `OTHER` means a known non-empty plugin snapshot had no match,
`UNATTRIBUTED` means the snapshot was empty, and `UNKNOWN` means no snapshot was supplied. Unknown
is never treated as unattributed, and the UI/CLI must label attribution as heuristic.

## Recursion guard

`LogCaptureGuard` keeps a `ThreadLocal` delivery flag. While a sink is delivering, any record
produced on the same thread is dropped, so a sink that logs cannot loop. Sink runtime failures are
contained and the flag is always cleared; an appender or handler must never break server logging.

## Attach, detach, and class loaders

- The Log4j appender is created by the plugin class loader, added to the root logger and the
  configuration, and removed from both on detach before being stopped. No Log4j plugin descriptor
  is registered, so Log4j never scans the plugin class loader for it.
- The JUL handler is added to and removed from the root logger and closed on detach.
- Detach is idempotent, and the leak tests assert that the appender map, root appender references,
  and root handler list no longer contain the capture after detach.

## Dependencies

`log4j-api` and `log4j-core` 2.20.0 are added as `compileOnly`, and `log4j-core` is
`testImplementation` only in `platform/bukkit`. Evaluation:

- Necessity: Paper's server logging is Log4j 2; its appender API cannot be replaced by the JDK.
- License: Apache-2.0, compatible with this Apache-2.0 project
  ([official license page](https://logging.apache.org/log4j/2.x/license.html), accessed 2026-12-09).
- Maintenance: actively maintained by Apache Logging Services.
- Security: pinned at 2.20.0, after the Log4Shell fixes; never bundled in the plugin JAR, so it is
  not shipped to users.
- Size: zero plugin-JAR effect because it is compile-only and test-only.
- Java baseline: Log4j 2.20.0 supports Java 8.
- Class loaders: not relocated because it is not bundled; the server provides it at runtime.

## Not done yet

- No host consumer is wired: the Bukkit plugin does not attach the capture, so `log.capture`,
  `log.capture.structured`, and `log.attribution` stay `UNAVAILABLE` in the capability map until
  WP-6.2/WP-6.3 wire a consumer. No user-facing string was added.
- The bounded ring buffer (WP-6.2), filters (WP-6.2), and the WebSocket console channel
  (WP-6.3) are separate work packages.
- No real server, browser, or WebSocket peer was used, and no cross-version parity is claimed
  while D-001 is open.

## Merge evidence

WP-6.1 merged in PR #303 at `a08681e` (rebase merge). All required PR checks passed. Post-merge CI
`48250807682`, CodeQL `48250807680`, and Scorecard `48250807671` succeeded. Java reports 856 tests
with 0 failures, 0 errors, and 2 skipped; Web reports 39 files and 221 tests. The capture tests
attach to a real Log4j 2 logger context and the real JUL root logger inside the test JVM, not to a
running server.
