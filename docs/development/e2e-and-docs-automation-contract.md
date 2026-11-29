# WP-4.9 E2E and documentation automation contract

- **Status:** Normative for WP-4.9 (issue #71); implementation status is recorded separately.
- **Source:** master specification WP-4.9, Part 10.3, Part 14.1, and Phase 4 acceptance criteria.
- **Target release:** `v0.5.0`. A target is not a release claim; gates #127-#130 remain open.

## 1. Scope

WP-4.9 adds two things and nothing else:

1. A Playwright suite that drives the **real Web UI** against a **real Paper server** started by
   the existing `tests/compat-matrix` compatibility harness.
2. An automated generator that captures real UI screenshots and short demo GIFs for the English
   and Japanese documentation.

Product code, authentication behavior, routes, and user-facing strings are unchanged by this work
package. No bypass flag, unauthenticated route, development token mode, or test-only product hook
is added.

## 2. Server lifecycle

The compatibility harness remains the only owner of the Paper lifecycle.

- The harness downloads the pinned build declared in `tests/compat-matrix/entries.json`, verifies
  its SHA-256 digest, and refuses a build that is not `STABLE` or does not come from the official
  Fill API.
- A dedicated `e2e` harness command prepares an isolated sandbox, writes an E2E-specific config
  with an explicit role and permission set, provisions a bearer token on the host filesystem,
  seeds one small read-only YAML fixture inside the sandbox, starts Paper, and waits for both the
  `Done` log signal and `/healthz`.
- The harness passes a **non-secret context file** to Playwright (base URL, sample name, and locale
  list). The generated test token is passed only through the Playwright child process environment
  as `DEPLOYMC_E2E_TOKEN`; it is never written to the context file, results, logs, screenshots, GIF
  frames, or console output. This also avoids clear-text secret storage detected by CodeQL.
- Playwright runs as a child process. The harness records its exit status, captures the server log,
  always stops Paper, and fails closed if startup, the suite, asset generation, or clean shutdown
  fails.
- The existing `harness.py run` smoke contract and its result schema are unchanged. E2E uses a
  separate command and a separate result file.

## 3. Authentication boundary

- Every request except `/healthz` and `/readyz` remains authenticated. Static Web assets and SPA
  fallback routes are protected by the same gate as API routes.
- The browser cannot set an `Authorization` header on a top-level navigation. Playwright therefore
  installs the test token as `extraHTTPHeaders` on its browser context. This is a **test harness**
  mechanism only; it does not change the product or expose a new product behavior.
- The functional login scenario enters the token through the real identity screen, proving that the
  product's own login flow works. Other scenarios reuse the same UI login state for API calls.
- An explicit negative scenario uses a Playwright `APIRequestContext` with an empty `Authorization`
  header and confirms that a token-free API request receives HTTP 401. Reading the status through
  the request context avoids browser fetch being converted to a network error by page policies.
- No token is persisted by the browser, placed in a URL, used as a subprotocol, or recorded in an
  artifact. The identity panel already keeps the token in memory only.

## 4. E2E scenarios

Tests are grouped so that a failure is attributable. Each scenario must assert observable UI state
or a real HTTP response; no test may assert a fabricated success.

| Scenario | Requirement |
|---|---|
| Unauthenticated API | A token-free browser context receives HTTP 401 from `/api/v1/server`. |
| UI login | The token entered in `#identity-token` produces `[data-auth-status="authenticated"]` and a non-empty identity id. |
| Route sweep | All 11 declared routes render in `en` and in `ja` without an error boundary or fatal console error. |
| File explorer | The seeded sandbox YAML file appears in the real file tree; opening it shows real server content. |
| Doctor | Entering the token in `#doctor-token` produces a redacted report after the real doctor request. |
| Locale switch | Changing the shell locale to Japanese updates `document.documentElement.lang`; switching back restores `en`. |
| RTL | With the test-only `rtl` catalog preloaded, `document.documentElement.dir` becomes `rtl`. This uses an existing test catalog and does not add a product locale. |
| Theme | Light and dark mode selections change the document theme attribute without a fatal error. |
| Snapshots | The snapshot screen completes a real API-backed load (an empty timeline is acceptable and is reported as such). |

The master specification also lists edit/save with lint error, deploy JAR, rollback, and console
filter as E2E scenarios. Those product surfaces do not exist yet: the console route is an event
status view, and no deployment UI exists. The suite records them as explicit `skip` cases with the
reason `NOT IMPLEMENTED` rather than pretending they passed. WP-4.9 does not add those product
features.

## 5. Documentation asset generation

- Assets are generated from the running UI, never hand-drawn or copied from another project.
- Screenshots are PNG files at a fixed viewport and device scale factor. Paths are
  `assets/screenshots/<locale>/<route>.png` with `locale` in `en` and `ja`.
- Demo GIFs are assembled from bounded Playwright screenshot frames by a deterministic Python
  script using Pillow. Paths are `assets/demo/<locale>-demo.gif`. The frame count, delay, and
  palette settings are fixed so repeated runs on the same commit produce identical bytes.
- The generator never captures the token field value or any response containing the token. A token
  is masked in the UI before a screenshot is taken; the identity screen is captured only after
  login when the input is already cleared.
- Generated assets are uploaded as CI artifacts. Binary assets are committed only after the CI
  artifact has been downloaded and inspected; the generator does not silently rewrite files in a
  docs PR.
- README and `docs/i18n/README.ja.md` link to the committed assets only after that inspection.
  Until then they make no image claim.

## 6. CI integration

- The E2E steps run in the existing `compat` job on Ubuntu, so the already-required compatibility
  check covers them without changing branch protection. The Windows matrix continues to run the
  unchanged smoke suite.
- CI installs Java 25 for Paper, Java 21 for Gradle, Node 24, pnpm 9.15.4, Python 3.12, the pinned
  Playwright browser, and the pinned Pillow version. The Playwright dependency lives in its own
  `tests/e2e` package so the Web production lockfile and bundle budget are untouched.
- CI uploads the E2E result JSON, the generated assets, and the server log on every outcome.
- `tools/build/verify-all.cjs` gains a structural E2E check that does not need a browser: it parses
  the suite manifest and asserts that required scenario ids, locale ids, and asset names are present.
  It never claims the browser suite ran.

## 7. Honesty and evidence rules

- Local verification records exactly what ran. Without a local Java 25 runtime or installed
  Playwright browser, the real Paper E2E is reported as `NOT RUN` locally; CI is the authority.
- A skipped or unimplemented scenario is listed by name and reason in the evidence report.
- No support tier, release, browser compatibility claim, or performance claim follows from this
  work package.
- Status pages are updated only by the final consolidated evidence PR, which also closes issue #71.

## 8. Dependency evaluation (access date 2026-11-29)

### `@playwright/test` 1.65.1

- **Necessity:** jsdom cannot exercise a real browser, static asset delivery, hash routing, or the
  CSP/token boundary. No existing dependency drives Chromium.
- **License:** Apache-2.0, confirmed from the npm registry metadata for 1.65.1
  (<https://registry.npmjs.org/@playwright/test/1.65.1>).
- **Maintenance:** published 2026-11-13; the project is actively released. Source:
  <https://playwright.dev/docs/release-notes>.
- **Security record:** an OSV query for `@playwright/test` 1.65.1 returned no matching advisories
  on 2026-11-29 (<https://osv.dev/>). CI dependency review remains authoritative.
- **Size and scope:** test-only dependency under `tests/e2e`; it is not bundled into the plugin JAR
  and does not affect the Web bundle budget.
- **Reproducibility:** exact version in `tests/e2e/package.json` with a committed
  `tests/e2e/pnpm-lock.yaml`; CI uses `pnpm install --frozen-lockfile`.
- **Browser mechanism:** `extraHTTPHeaders` applies a header to every request made by a context,
  documented at
  <https://playwright.dev/docs/api/class-browser#browser-new-context-option-extra-http-headers>.
  Browsers are installed with `npx playwright install --with-deps chromium` as documented at
  <https://playwright.dev/docs/browsers>.
- **Decision:** adopt as the E2E runner. This is a test-tool addition within the owner-directed
  WP-4.9 scope; no product dependency changes.

### Pillow 13.0.0

- **Necessity:** Playwright can capture PNG frames but has no GIF encoder. A small deterministic
  local encoder is needed for documentation GIFs.
- **License:** MIT-CMU (HPND-like permissive license), confirmed by the PyPI metadata
  (`license_expression: MIT-CMU`) and the upstream `LICENSE` file at
  <https://github.com/python-pillow/Pillow/blob/13.0.0/LICENSE>. It permits redistribution with
  notice and is compatible with the project's Apache-2.0 distribution.
- **Maintenance:** 13.0.0 is the current release on PyPI, accessed 2026-11-29
  (<https://pypi.org/pypi/Pillow/json>).
- **Security record:** an OSV query for Pillow 13.0.0 returned no matching advisories on
  2026-11-29 (<https://osv.dev/>). CI dependency review remains authoritative.
- **Size and scope:** test/tooling only; not bundled into the plugin JAR.
- **Reproducibility:** exact version in `tests/e2e/requirements.txt`, installed by CI with pip.
- **Decision:** adopt as the GIF assembly tool for generated documentation assets.

Neither dependency is bundled into the shipped plugin, so Java 8 bytecode and classloader
relocation checks are not applicable.
