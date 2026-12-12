# Web embedding, deterministic artifacts, and size budgets

This page records the WP-4.8 build contract. It describes local, server-free evidence only: no
browser, running server, Bukkit mock, real WebSocket, E2E run, full integration suite, or in-game
command was used.

## Gradle owns the Web build

Root `build.gradle.kts` registers:

- `installWebDependencies` — `pnpm install --frozen-lockfile` in `web/`.
- `buildWeb` — `pnpm build` (TypeScript check, Vite production build, gzip/Brotli precompression).

`plugin/build.gradle.kts` registers `verifyWebDist`, which fails when `web/dist/index.html` or
`web/dist/assets` is missing. `copyWebDist` depends on both `buildWeb` and `verifyWebDist`, and
`processResources` / `sourcesJar` depend on `copyWebDist`, so the plugin JAR cannot embed a stale or
empty Web build. `installWebDependencies` and `buildWeb` declare file inputs and outputs, and the
verification task is compatible with the Gradle configuration cache. The `codeql.yml` Java/Kotlin
autobuild job also prepares the pinned pnpm and Node.js versions, because `gradlew testClasses` now
reaches the Web build tasks.

All `Jar` tasks use `isPreserveFileTimestamps = false` and `isReproducibleFileOrder = true`.

Verified commands and results on this host:

```powershell
.\gradlew.bat :buildWeb :plugin:verifyWebDist --console=plain --no-configuration-cache
# BUILD SUCCESSFUL in 2m 40s

.\gradlew.bat :buildWeb :plugin:verifyWebDist --console=plain
# BUILD SUCCESSFUL in 2s; configuration cache entry stored
```

## Source maps and chunk strategy

Production source maps are off by default so `.map` files are not embedded in the plugin JAR. Set
`DEPLOYMC_SOURCEMAPS=1` only for a deliberate debugging build. The verified default build produced
five JavaScript assets (entry, Japanese locale chunk, React vendor chunk, and the lint worker)
plus CSS and precompressed `.gz` / `.br` counterparts, with no `.map` asset.

`web/vite.config.ts` uses `manualChunks` to place `react`, `react-dom`, and `scheduler` in
`react-vendor`. Existing lazy locale and worker boundaries remain separate. This is a chunk
strategy, not a claim about runtime loading order or performance.

The build writes `web/reports/bundle-analysis.json`, a deterministic report with sorted chunks,
normalized module ids that contain no host-specific absolute paths, and byte totals. The report has
no timestamp. It uses structural types in `web/src/buildTools/` instead of adding a Rollup dependency.

Verified command:

```powershell
# from web/
pnpm build
# built five JavaScript assets; precompressed 5 gzip and 5 Brotli assets
```

## Determinism evidence

Two clean Web builds were compared by relative path and SHA-256. `Compare-Object` returned no
difference for 16 artifacts.

For the JAR, a first build produced:

```text
28F32B03DAA8AD0E8670DF72CF05844004B9004E837A773DAB62A51F76E9D83E
4981517 bytes
```

The Web output and generated plugin resources were then removed and rebuilt; the JAR hash was
unchanged. A third package build with `--no-build-cache` produced the same hash again.

On this Windows host, `gradlew clean` could not delete stale Spotless and test output directories
even after `gradlew --stop`. Determinism was therefore checked by removing only `web/dist`,
`web/reports`, `plugin/build/generated/resources/web`, and `plugin/build/libs` before rebuilding.
This is a local file-lock limitation, not a product behavior claim.

## Budgets and CI enforcement

`web/budget.json` is the single source for thresholds:

| Budget | Threshold | Current local baseline |
|---|---:|---:|
| Total Web JS gzip | <= 125000 bytes | 115953 bytes |
| Largest Web JS gzip chunk | <= 65000 bytes | 59912 bytes |
| Final plugin JAR | <= 6000000 bytes | 5517653 bytes |

WP-5.8 (PR #299) recalibrated the baselines after the deployment UI and raised the total budget
from 110000 to 115000 bytes. WP-6.5 (PR #312) recalibrated again after the console screen: the total
budget is 125000 and the largest-chunk budget is 65000, because the shipped JavaScript legitimately
grew. The JAR budget stays 5500000. These are reviewed threshold changes, not claims that the old
measurements were wrong. The CI check failed at 115953 bytes against the old 115000-byte total and
at 59912 bytes against the old 60000-byte chunk budget before this change.

`node tools/quality/check.cjs` reads the config and sums all `web/dist/assets/*.js.gz` artifacts.
It validates gzip and JAR signatures, fails closed on missing or unreadable artifacts, and exits
non-zero on any over-budget result. Multiple chunks are supported; there is no longer an assumption
that exactly one JS gzip artifact exists.

The `java` job in `.github/workflows/ci.yml` runs the checker after building the JAR and uploads the
generated `web/reports/quality.md`. A budget failure fails the job. See
[quality gates](quality.md) for the full PART 41 reporting scope.

Verified commands and results:

```powershell
node --test tools/quality/test/report.test.cjs
# 8 tests, 8 pass, 0 fail

node tools/quality/check.cjs --report web/reports/quality.md
# Web JS gzip total 115953 bytes PASS
# Largest Web JS gzip chunk 59912 bytes PASS
# Plugin JAR 5517653 bytes PASS
```

WP-4.8 originally measured 96602 / 45640 / 4981517 bytes against 110000 / 60000 / 5500000, and
WP-5.8 measured 110436 / 54817 / 5353146. The current numbers above were measured on 2026-12-10 for
WP-6.5.

## Scope and exclusions

- No new runtime or build dependency was added for the report; the chunk strategy uses Vite's
  existing Rollup output options.
- No user-facing string changed, so localization catalogs are unchanged. Japanese strings remain
  AI-assisted drafts from earlier work packages.
- The `?state=loading|empty|error` preview contract is unchanged.
- D-001, D-002, release gates #127-#130, tags, and GitHub Releases are unchanged.
- These budgets are regression thresholds for a deterministic local artifact, not performance,
  support-tier, compatibility, or release claims.
