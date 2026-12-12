# Java API sample plugin

A minimal, compiling third-party extension for the DeployMC Java API. It is a real Gradle module
(`:examples:java-api-plugin`) with a JUnit test, not pseudocode.

## What it demonstrates

- Registry-first lookup through `ServiceRegistry`, with `Optional.empty()` when DeployMC is absent.
  On Bukkit-family platforms the adapter wraps `ServicesManager.load(DeployMCService.class)`.
- A pre-deployment validator (`SampleApiPlugin#validateHeaders`) that blocks a YAML candidate
  without a header comment.
- A post-deployment hook that records the latest `DeploymentOutcome`.
- An event subscription filtered to `deployment.completed`.
- Registration during enable and idempotent unregistration in `close()`.

## Build and test

From the repository root:

```powershell
.\gradlew.bat :examples:java-api-plugin:test --console=plain --no-configuration-cache
```

The sample has no runtime dependency other than `api/` and no platform, server, or network access.
