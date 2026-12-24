# Public Java API contract (v1)

> **Status: normative contract for WP-7.3 (2026-12-12).** This document defines the v1 surface of the
> in-process Java API in `api/`. It is a contract only: no product code is changed by the contract
> stage. Only the four types listed in section 10 exist today. The extension interfaces, service
> registration, static-accessor fallback, japicmp gate, Javadoc examples, sample plugin, and Maven
> Central plumbing described here are **not implemented**. A design in this document is not evidence
> that a running server can do it.

## 1. Authority and scope

Where this file and the master specification disagree, this file is authoritative for WP-7.3 and the
conflict is recorded as errata in `docs/development/spec-errata.md`.

This contract governs the `api/` Gradle module only:

- the public Java types in package `io.github.woxlo1.deploymc.api`;
- the service that DeployMC registers for other plugins running in the same server;
- the extension points for hooks, pre-deployment validators, custom configuration schemas, and event
  subscriptions;
- the compatibility, documentation, example, and publication rules for that artifact.

It does **not** govern the HTTP/WebSocket API under `/api/v1`, which is specified by
`specification/api/openapi.yaml`, `specification/api/asyncapi.yaml`, and
`specification/api/errors.md`. `ServerInfo.apiVersion()` reports the HTTP API version (`v1`); it is
not the Java API artifact version.

The Java API is a convenience for plugins, not a second transport and not a privilege boundary. It
must not bypass authentication, authorization, the sandbox resolver, audit recording, or any other
application-layer check. A plugin that can call it already runs arbitrary code in the server process,
so registrations are local-administrator trust. The API still enforces its own limits and never
returns a secret that the HTTP API would hide.

## 2. Design constraints

1. **Java 8 baseline.** Every public type must compile with `--release 8` and must not use records,
   sealed types, pattern matching, `Optional.isEmpty`, or other post-8 API.
2. **JDK-only dependencies.** The `api` artifact must have no runtime dependency on Minecraft,
   Paper, Bukkit, Velocity, BungeeCord, Netty, a JSON library, or a DeployMC internal module. This
   keeps the artifact loadable in every platform adapter and safe for Maven Central.
3. **Immutable value objects.** Public data types are `final`, defensively copy collections, and
   return unmodifiable views. Mutable state stays behind the service interface.
4. **No internal leakage.** The API does not expose persistence records, transport DTOs, platform
   classes, raw absolute paths, or internal service implementations. Paths are sandbox-relative
   strings only.
5. **Semver governed.** The artifact is versioned independently of the product and of the HTTP API.
   Binary compatibility is part of the contract (section 6).
6. **Fail closed.** Missing service, invalid registration, duplicate id, rejected input, or an
   exception from a callback must not silently grant an extension more trust than documented.

## 3. Package layout

| Package | Content | Status |
|---|---|---|
| `io.github.woxlo1.deploymc.api` | Every public type in v1 | The only exported package |
| `io.github.woxlo1.deploymc.api.event` | Event base type and payload interfaces | Planned; not created |
| `io.github.woxlo1.deploymc.api.schema` | Configuration schema model | Planned; not created |

No other package may be exported. If an implementation package is ever added inside `api/`, it uses a
name containing `internal` and is excluded from Javadoc and from the compatibility gate with a
documented exclusion. The v1 design does not need one.

Every exported package has a `package-info.java` with the package purpose, the Java API version it
belongs to, and nullability/threading conventions. None exists today.

## 4. Service lookup and registration

### 4.1 Primary lookup: the platform service registry

DeployMC registers exactly one `DeployMCService` instance with the platform's native service
registry during startup, after its own configuration and data directory are ready, and unregisters it
during shutdown. Consumers look it up there; they never construct an implementation.

For Bukkit-family platforms (Paper, Spigot, Bukkit) the registry is
`org.bukkit.plugin.ServicesManager`:

```java
DeployMCService service = Bukkit.getServicesManager().load(DeployMCService.class);
if (service == null) {
  // DeployMC is absent, disabled, failed to start, or still starting.
  return;
}
```

The Velocity and BungeeCord adapters use the equivalent registry their platform provides; the exact
call is documented with each adapter in WP-8.6 and WP-8.7. Consumers must treat a `null` result as
"unavailable", never as "retry in a loop" and never as permission to fall back to another plugin's
service.

### 4.2 Convenience fallback: static accessor

A static accessor is allowed only as a documented convenience, implemented by delegating to the same
platform registry:

```java
Optional<DeployMCService> service = DeployMCApi.service();
```

Rules:

- `DeployMCApi.service()` returns `Optional.empty()` when the service is not registered. It never
  returns `null`, never throws for absence, and never creates a service.
- It must not cache a service across plugin reloads or server restarts. Consumers call it when they
  need the service.
- It is not a second registration mechanism and cannot be used to bypass the registry.
- Documentation for every consumer example shows the registry lookup first and the accessor as a
  shorter alternative.

### 4.3 Extension registration

Consumers register extensions through the service instance they obtained:

```java
public interface DeployMCService {

  /** Immutable server information. */
  ServerInfo serverInfo();

  /** Semantic version of this Java API artifact, for example {@code "1.0.0"}. */
  String javaApiVersion();

  ApiRegistration registerPreDeploymentValidator(String id, PreDeploymentValidator validator);

  ApiRegistration registerPostDeploymentHook(String id, PostDeploymentHook hook);

  ApiRegistration registerConfigSchema(ConfigSchema schema);

  ApiRegistration subscribe(String id, EventFilter filter, EventConsumer consumer);
}
```

`ApiRegistration` is an idempotent handle:

```java
public interface ApiRegistration extends AutoCloseable {
  String id();

  @Override
  void close();
}
```

Registration rules:

- `id` is non-empty, at most 128 characters, and namespaced by convention
  (`vendordomain_pluginname_purpose`). It is unique within its registration kind.
- A duplicate id is rejected with `IllegalArgumentException`; a registration is never silently
  replaced.
- Registration is thread-safe and may happen during plugin enable. `close()` is idempotent and
  releases resources immediately.
- Registrations are owned by the consumer. A plugin must close them in `onDisable` (or the platform
  equivalent). DeployMC closes all remaining registrations at server shutdown.
- Per-kind counts are bounded (initial design: 64 validators, 64 hooks, 32 schemas, 256
  subscriptions per server). Exceeding a bound is an `IllegalStateException`, not eviction of an
  existing registration.
- A registration that throws during a callback is isolated and logged without file contents,
  tokens, or raw exception messages in user-visible output. A validator exception counts as a
  validation error and blocks that deployment (fail closed). A hook or event exception is recorded
  but does not roll back an already committed deployment.

## 5. Extension interfaces

All callback methods must return promptly. DeployMC may run callbacks on a bounded worker pool; a
callback must never block on a network call, a server main-thread task, or the deployment lock. A
callback that needs platform-thread work schedules it itself and returns.

### 5.1 Pre-deployment validator

```java
@FunctionalInterface
public interface PreDeploymentValidator {
  ValidationResult validate(ValidationContext context);
}
```

`ValidationContext` is an immutable snapshot of the candidate deployment:

| Accessor | Type | Contract |
|---|---|---|
| `deploymentId()` | `String` | Opaque id; never parsed |
| `platform()` | `PlatformInfo` | Current platform description |
| `files()` | `List<CandidateFile>` | Bounded, sandbox-relative candidate files |
| `attributes()` | `Map<String, String>` | Bounded non-secret metadata |

`CandidateFile` exposes `relativePath()` (sandbox-relative, `/`-separated), `content()` (a defensive
copy of bytes, bounded by the deployment size limit), and `revision()` (the full-byte SHA-256 in the
same format the file service uses). No absolute path, `File`, or `Path` is exposed.

`ValidationResult` is immutable and holds a bounded list of `ValidationFinding`. Each finding has:

| Field | Contract |
|---|---|
| `severity()` | `ERROR`, `WARNING`, or `INFO` |
| `code()` | Namespaced stable code, for example `example_plugin.header-missing`; never localized |
| `message()` | Diagnostic English prose for humans; not an API to branch on |
| `path()` | Optional sandbox-relative location, or `null` |

An `ERROR` finding blocks the deployment. `WARNING` and `INFO` are reported but do not block. A
validator that returns `null` or throws is treated as one `ERROR` with code
`api.validator-failed`. Validators run in registration order, and one validator's mutation of
shared state cannot affect another's context.

### 5.2 Post-deployment hook

```java
@FunctionalInterface
public interface PostDeploymentHook {
  void afterDeployment(DeploymentOutcome outcome);
}
```

`DeploymentOutcome` is immutable and exposes `deploymentId()`, `state()` (a closed enum of
`SUCCEEDED`, `FAILED`, `ROLLED_BACK`, `CANCELLED`), `changedPaths()` (sandbox-relative strings), and
`finishedAtEpochMillis()`. It contains no file contents, tokens, or stack traces.

Hooks observe; they cannot veto a completed deployment. They run at most once per outcome, may run
concurrently for different deployments, and must tolerate duplicate delivery after a restart
(at-least-once). Idempotency is the hook's responsibility, keyed by `deploymentId()` and `state()`.

### 5.3 Custom configuration schema

```java
public interface ConfigSchema {
  String id();

  SchemaNode root();
}
```

`SchemaNode` is an immutable, JDK-only tree with a closed `SchemaType` (`OBJECT`, `ARRAY`, `STRING`,
`INTEGER`, `NUMBER`, `BOOLEAN`, `ENUM`), an optional description, a required flag, object
properties (ordered, unmodifiable), array item schema, enum values, and optional numeric and length
bounds. It describes a plugin's own configuration section so DeployMC can render and validate it;
it does not grant access to DeployMC configuration or secrets.

A schema id is unique and namespaced. Invalid schemas (cycles, unknown types, duplicate property
names, unbounded recursion depth over 32) are rejected at registration.

### 5.4 Event subscription

```java
@FunctionalInterface
public interface EventConsumer {
  void onEvent(ApiEvent event);
}

public interface EventFilter {
  boolean accepts(ApiEvent event);

  static EventFilter ofTypes(String... types);
  static EventFilter all();
}
```

`ApiEvent` is the immutable base of every delivered event: `type()` returns a stable dotted name and
`occurredAtEpochMillis()` returns the UTC epoch timestamp. Event payload interfaces extend it and add
immutable accessors. The v1 event registry is closed:

| Type | Payload |
|---|---|
| `deployment.state` | `deploymentId`, current `state` |
| `deployment.completed` | `deploymentId`, terminal `state`, `changedPaths` |
| `snapshot.created` | `snapshotId`, optional `path` |
| `snapshot.restored` | `snapshotId`, optional `path` |
| `file.changed` | `path`, `revision`, `kind` (`CREATED`, `MODIFIED`, `DELETED`, `MOVED`) |
| `server.notice` | `code`, non-secret `message` |
| `server.restarting` | `reasonCode` |

Unknown event types are ignored, never delivered as a guessed payload. Payloads never contain file
contents, token values, token digests, absolute paths, or secrets.

Delivery semantics:

- Delivery is asynchronous and never on the server main thread. Ordering is preserved per
  subscription.
- Each subscription has a bounded queue (initial design: 256 events). On overflow the oldest
  undelivered events are dropped and one `api.events-dropped` notice with the dropped count is
  delivered; the subscription is cancelled after repeated overflow (initial design: 3 notices).
- A slow or throwing consumer cannot block other subscriptions or the deployment path.
- Closing a registration stops delivery; events already queued may be discarded.
- Authorization is not re-evaluated for a consumer because the consumer is in-process code that
  already runs with the host plugin's trust. The event stream is still filtered to the same data a
  privileged local plugin could read; it is not filtered to a remote identity's permissions.

## 6. Versioning and binary compatibility

The `api` artifact follows semantic versioning independently of the product version and the HTTP API
version:

| Change | Version |
|---|---|
| Removing/renaming a public type, method, field, enum constant, or changing a signature/return type/checked exception | Major |
| Adding a method to an interface implemented by third parties without a `default` implementation | Major |
| Adding a type, method, `default` method, enum constant, or event type | Minor |
| Javadoc, internal behavior, or bug fix with an unchanged signature | Patch |

Additional rules:

- An interface intended for third-party implementation evolves by adding `default` methods or a new
  subinterface. Adding an abstract method in a minor release is forbidden even when only DeployMC
  implements it today.
- Adding an enum constant is source-compatible but can break an exhaustive `switch`; it is a minor
  change and is listed in the changelog.
- Deprecation means `@Deprecated` plus a Javadoc `@deprecated` tag naming the replacement. A
  deprecated member remains functional for at least one minor release and is removed only in a
  major release.
- `@since` records the artifact version that introduced each public type and member.
- The Java API version is reported by `DeployMCService.javaApiVersion()` and by the artifact
  manifest. Capability discovery uses `ServerInfo.capabilities()`; an unknown capability is
  `CapabilityState.UNKNOWN` and must be treated as unavailable.

### 6.1 Compatibility gate

CI currently runs `:api:apiSignatureCheck` against the checked-in `javap -public -s` baseline in
`api/baseline/api-signatures.txt`. `:api:dumpApiBaseline` refreshes that baseline for review. This
checks the public binary signature surface, but is not japicmp and does not establish full source or
binary compatibility. No released baseline JAR exists yet; the japicmp gate described below remains
planned for when a released artifact can serve as the baseline.

- Baseline: the most recent released `api` artifact, resolved from the repository (or a checked-in
  baseline JAR when the repository is unavailable in CI).
- The gate fails on any binary-incompatible or source-incompatible change, including
  `METHOD_ADDED_TO_INTERFACE`, removed classes/methods, changed return types, changed field
  modifiers, and changed superclasses.
- A failure is waived only by a major version bump with the incompatibility listed in the changelog
  and approved in review. There is no blanket exclusion for the whole artifact.
- Test classes and any `internal` package are excluded; the public package is never excluded.
- The report is uploaded as a CI artifact so the incompatible list is reviewable.

## 7. Javadoc and examples

Every public type, constructor, method, field, and enum constant has Javadoc. The minimum content is:

- one sentence of purpose;
- `@param`, `@return`, and `@throws` for every applicable member;
- `@since` with the artifact version;
- thread-safety and nullability, for example "returns an unmodifiable list; never null";
- for callbacks, the thread they run on, whether they may block, and what happens on exception;
- no reference to an internal class, a platform class, or a hidden service.

Every exported package has a `package-info.java`. The `javadoc` task runs with doclint enabled and
fails the build on errors. Javadoc is published with the artifact.

Examples are part of the contract, not decoration:

- A sample third-party plugin lives in `examples/java-api-plugin/`.
- Every snippet in the README and Javadoc is compiled by a test source set, not copy-pasted.
- Examples show registry lookup first, registration, unregistration in `onDisable`, and handling an
  absent service.
- Examples never contain a real token, hostname, or server address.

## 8. Security and privacy

- The API is local-administrator trust: installing a plugin is already code execution. The API does
  not try to sandbox a plugin, but it does not hand out extra authority either.
- No raw file-system access, no absolute path, no way to skip the sandbox resolver or RBAC, no access
  to DeployMC configuration secrets, token values, or token digests.
- Validators receive only the candidate deployment files and bounded metadata. Hooks and events
  receive references, hashes, and bounded prose.
- Callback exceptions are logged without secrets or file contents.
- A registration count bound and a per-subscription queue bound prevent one plugin from exhausting
  memory.
- The service is unregistered before platform shutdown so a late consumer gets `null` rather than a
  half-stopped service.

## 9. Testing and conformance

The contract is satisfied only when all of the following exist and run in CI:

1. Unit tests for every value object's equality, immutability, defensive copies, and rejection of
   invalid input.
2. Contract tests for registration: duplicate id, count bound, close idempotency, callback
   isolation, validator fail-closed behavior, and event queue overflow.
3. A public-surface signature gate against the checked-in baseline; japicmp remains pending a
   released baseline artifact.
4. A Javadoc build with doclint.
5. Compilation of the sample plugin and every documentation snippet.
6. An API surface report checked into the repository so a reviewer can see additions and removals.

No running-server, Bukkit-mock, browser, E2E, or full-integration test exists for the Java API today.
Passing unit tests would not prove that a platform registers the service correctly.

## 10. Implemented / not implemented

This table reflects the merged WP-7.3 source through PR #335. "Implemented" means the
source exists and compiles as part of the Java build; it does not mean a running server uses it.

| Surface | Status | Evidence |
|---|---|---|
| `CapabilityState` enum with `isAvailable()` | **Implemented** | `api/src/main/java/io/github/woxlo1/deploymc/api/CapabilityState.java` |
| `PlatformInfo` immutable value object | **Implemented** | `api/src/main/java/io/github/woxlo1/deploymc/api/PlatformInfo.java` |
| `ServerInfo` immutable value object with capability lookup | **Implemented** | `api/src/main/java/io/github/woxlo1/deploymc/api/ServerInfo.java` |
| `DeployMCService.serverInfo()` and `javaApiVersion()` | **Implemented** | `api/src/main/java/io/github/woxlo1/deploymc/api/DeployMCService.java` |
| Validator, hook, schema, and subscription registration methods | **Implemented** | `DeployMCService` and `api/internal/` registry; deployment and host paths do not invoke the pipelines yet |
| `ApiRegistration`, `PreDeploymentValidator`, `ValidationContext`, `ValidationResult`, `ValidationFinding`, `CandidateFile` | **Implemented** | `api/src/main/java/io/github/woxlo1/deploymc/api/` |
| `PostDeploymentHook`, `DeploymentOutcome` | **Implemented** | `api/src/main/java/io/github/woxlo1/deploymc/api/` |
| `ConfigSchema`, `SchemaNode`, `SchemaType` | **Implemented** | `api/src/main/java/io/github/woxlo1/deploymc/api/schema/` |
| `EventFilter`, `EventConsumer`, `ApiEvent`, event payload types | **Implemented** | `api/src/main/java/io/github/woxlo1/deploymc/api/event/` and delivery pipeline |
| `DeployMCApi` static accessor | **Implemented** | `api/src/main/java/io/github/woxlo1/deploymc/api/DeployMCApi.java` |
| Platform service-registry registration | **Implemented in Bukkit** | `platform/bukkit` registers the service with `ServicesManager`; no running-server evidence |
| Event delivery pipeline | **Implemented; not product-wired** | Bounded queue and callback tests in `api/`; no product event publisher invokes it |
| Public-surface signature gate | **Implemented** | `:api:apiSignatureCheck` uses checked-in `javap -public -s` signatures; `:api:dumpApiBaseline` refreshes them |
| japicmp compatibility gate | **Not implemented** | No released baseline JAR exists; signature gate is narrower than japicmp |
| Javadoc doclint gate and `package-info.java` | **Implemented** | `api/build.gradle.kts` makes `check` depend on Javadoc with doclint; exported packages have descriptors |
| Sample third-party plugin and compiled snippets | **Implemented** | `examples/java-api-plugin/` builds and tests the sample |
| Maven Central publication plumbing | **Not implemented** | No `maven-publish` configuration; D-003 is open |
| Java 8 compilation of the module | **Implemented** | Root Gradle `options.release = 8`; `verifyJava8` checks class-file major version |
| Unit and contract tests | **Implemented for the merged surfaces** | `api/src/test/` covers values, registry, callbacks, and delivery; no running-server evidence |

## 11. Open questions

These are implementation questions, not owner decisions recorded in
`docs/development/decisions-pending.md`:

- Exact artifact coordinates and Maven Central credentials are blocked by D-003.
- The Velocity and Bungee service-registry calls are fixed with those adapters (WP-8.6, WP-8.7).
- Whether post-deployment hooks run on a shared or per-subscription worker is an implementation
  choice; the observable ordering and isolation contract above does not change.
- The event payload interfaces for each event family are added in the same minor release that first
  delivers them, with `@since` and a changelog entry.

## 12. References

- Master specification, section 8.6 and WP-7.3.
- [API layering](../../docs/architecture/api-layering.md)
- [ADR-0009: Public API versioning and spec-first workflow](../../docs/adr/ADR-0009-public-api-versioning.md)
- [ADR-0002: Java 8 bytecode baseline](../../docs/adr/ADR-0002-java-8-bytecode-baseline.md)
- [API changelog](CHANGELOG.md)
