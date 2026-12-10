# Load and robustness tests (WP-6.6)

This page records the WP-6.6 load and robustness smoke tests. All evidence is server-free: JUnit
tests run in the Gradle test JVM and Web tests run in Vitest with jsdom. None of these tests is a
benchmark, a soak run, or a memory profiler.

## Matrix

| Area | Test | Scenario | Assertions |
|---|---|---|---|
| Log flood | `core` `LogFloodTest.floodStaysWithinCapsAndRemainsQueryable` | 50,000 records with 200-character messages into the default buffer | record cap, byte cap, dropped count, newest sequence, filter query after the flood, generous 10 s smoke bound |
| Level index under flood | `LogFloodTest.floodWithManyLevelsKeepsTheLevelIndexBounded` | 50,000 records cycling six levels into a 1,000-record buffer | every level query stays within the retained count |
| Slow clients | `transport` `ConsoleChannelLoadTest.slowClientsNeverBlockTheProducer` | 200 sessions whose send always fails, 20,000 records | producer completes within a generous 20 s smoke bound, buffer caps hold, every client was attempted |
| Reconnect storm | `transport` `WebSocketRobustnessTest.reconnectStormReleasesPerIdentitySlots` | 30 upgrade/close cycles with a per-identity cap of 1 | the next upgrade succeeds, so slots are released |
| Malformed frames | `transport` `WebSocketRobustnessTest.malformedFramesAreRejectedWithoutKillingTheServer` | unmasked frame, binary frame, invalid UTF-8, huge declared length, reserved opcode, random bytes | `/healthz` still answers and a new upgrade succeeds after each frame |
| Buffer flood (Web) | `web` `load.test.ts` | 100,000 entries with 1,700-2,000-character messages into the default client buffer | 5,000-record and 8 MiB caps, dropped count, newest retention, unique ids, 10 s smoke bound (measured about 61 ms) |
| Oversized entry (Web) | `web` `load.test.ts` | one entry above the character cap | only the newest entry is retained |
| Reconnect storm (Web) | `web` `reconnect-storm.test.ts` | 100 rapid failed cycles with `maxAttempts=5` | fatal after 5 retries, 6 sockets total, backoff never above the maximum `[10, 20, 40, 40, 40]`, at most one pending reconnect, no duplicate scheduling, `disconnect()` cancels |

## Why the time bounds are smoke bounds

The elapsed-time assertions are deliberately loose. They catch a pathological regression such as
an accidental unbounded scan or a blocking send, and they cannot prove throughput or latency. No
CPU, allocation, heap, or GC measurement is taken, and no number is a performance claim.

## Verified commands and results

```powershell
# from the repository root, through an ASCII junction for the Java path
.\gradlew.bat :core:test --tests "*LogFloodTest" :transport:test --tests "*ConsoleChannelLoadTest" --tests "*WebSocketRobustnessTest" --console=plain --no-configuration-cache
# BUILD SUCCESSFUL; 5 tests PASSED

# from web/
pnpm exec vitest run src/console/load.test.ts src/events/reconnect-storm.test.ts
# 2 files, 4 tests passed
```

`pnpm lint`, `pnpm typecheck`, and `pnpm format:check` pass for the Web files.

## Not run

No running server, real WebSocket peer, real browser, sustained soak, or profiler was used. The
malformed-frame corpus is six fixed frames, not coverage-guided fuzzing. Cross-version parity is not
claimed while D-001 is open.
