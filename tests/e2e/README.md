# Web E2E suite (WP-4.9)

This package drives the real Web UI in Chromium against a real Paper instance started by
`tests/compat-matrix/harness.py`. It is test tooling only: nothing here is bundled into the plugin
or imported by the product.

## Files

- `manifest.mjs`: the closed list of scenarios, locales, routes, and documentation asset names.
- `context.mjs`: strict reader for the non-secret context file and the process-local token.
- `playwright.config.mjs`: loopback base URL and the context-level bearer header.
- `tests/functional.spec.mjs`: scenarios that assert real UI or HTTP behavior.
- `tests/skipped.spec.mjs`: master-spec scenarios whose product surfaces do not exist yet.
- `scripts/check-manifest.mjs`: browser-free structural check used by `tools/build/verify-all.cjs`.

## Authentication

The server protects static assets as well as API routes, and a browser cannot set an
`Authorization` header on a top-level navigation. The harness writes a non-secret context file and
passes the token only through `DEPLOYMC_E2E_TOKEN` in the Playwright child process environment.
Playwright copies that token into `extraHTTPHeaders` for every request. The login scenario clears
the header and uses the real identity screen instead. No product bypass flag is added, the token is
never stored in the context file or placed in a URL, and the context file is deleted by the harness
after the run. Traces are disabled because they would record the header.

## Commands

From the repository root:

```powershell
node tests/e2e/scripts/check-manifest.mjs
$env:PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD = '1'
pnpm install --frozen-lockfile --dir tests/e2e
pnpm --dir tests/e2e exec playwright install --with-deps --only-shell chromium
python tests/compat-matrix/harness.py e2e `
  --entry paper-26.3 `
  --plugin-jar plugin/build/libs/DeployMC-0.1.0-SNAPSHOT.jar `
  --java 'path\to\jdk-25\bin\java.exe' `
  --skip-assets
```

Set `DEPLOYMC_E2E_CONTEXT` only when invoking Playwright directly; the harness sets it for both the
suite and the asset generator. A local run needs Java 25 for Paper and an installed Chromium build.
If those are unavailable, report the browser suite as `NOT RUN` rather than passing the structural
check as if it were an E2E run.
