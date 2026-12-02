# Specification skeletons

> **Status: 2026-12-01.** These documents define normative contracts. Only the features
> explicitly marked as implemented below have running code. A skeleton is normative for
> design work, not evidence that a feature works.

| Document | Defines | Implementation status |
|---|---|---|
| [api/openapi.yaml](api/openapi.yaml) | REST API skeleton: health, server info, shared Problem errors, pagination, ETag, and security components | Auth gate, health, server info, file/validation, snapshot, and audit adapters implemented; the remaining resource handlers are not |
| [api/asyncapi.yaml](api/asyncapi.yaml) | WebSocket envelope, channels, subscribe/unsubscribe/ping, and event schemas | Upgrade authentication implemented; event protocol is not |
| [api/errors.md](api/errors.md) | Stable error-code catalog and stability rules | Auth, file, snapshot, diff, validation, RBAC, and audit codes have Java implementations; WP-3.6 codes are marked reserved |
| [config/config.schema.json](config/config.schema.json) | JSON Schema for the host-controlled `config.yml` | Structural validation implemented |
| [config/example.config.yaml](config/example.config.yaml) | Complete schema-valid example | Example only |
| [files/file-operations.md](files/file-operations.md) | Sandboxed file operations, revisions, atomic writes, limits, and snapshot boundary | Core service and authenticated REST adapters implemented; running-server smoke and UI not exercised |
| [snapshot/snapshot-store.md](snapshot/snapshot-store.md) | Content-addressed history format, metadata, retention, restore, GC, verify/repair, and locking | Java 8 `core.snapshot` and six authenticated REST routes implemented; running-server smoke and UI not exercised |
| [diff/diff-engine.md](diff/diff-engine.md) | Bounded line, word, YAML/JSON semantic, and JAR metadata diff contract | Java 8 `core.diff` and the snapshot diff REST route implemented; running-server smoke and UI not exercised |
| [validation/content-validation.md](validation/content-validation.md) | WP-2.5 validator, registry, save-time gate, validation result, and comment-preserving YAML edit contract | Java 8 `core.validation`, the `core.files` gate, and the authenticated REST adapter implemented; running-server smoke and UI not exercised |
| [audit/audit-log-format.md](audit/audit-log-format.md) | JSON Lines audit record, hash chain, rotation, verification, fail-closed write policy, and query contract | Java 8 writer, verifier, REST routes, and Bukkit host wiring implemented; no off-host anchor |
| [deployment/state-machine.md](deployment/state-machine.md) | WP-5.2 formal transitions, atomic transaction record, idempotency, concurrency, cancellation, and startup recovery contract | Java 8 `core.deploy` implementation; no engine or product consumer |
| [deployment/staging.md](deployment/staging.md) | WP-5.3 staging layout, upload/staged/applied hash chain, closed application decision table, platform behavior data, and data-folder protection | Normative contract, server-free `core.staging` implementation, and Paper loaded-JAR CI evidence at `124e372`; no host apply, restart command, REST route, or other-platform runtime evidence |
| [deployment/bundle.md](deployment/bundle.md) | WP-5.4 `deploymc-bundle.json` manifest, all-or-nothing phases, per-operation snapshots, unified rollback, and reserved CLI/Action upload path | Normative contract only; every implementation row is `NOT_IMPLEMENTED` |
| [deployment/jar-validation.md](deployment/jar-validation.md) | WP-5.1 safe ZIP bounds, descriptor profiles, platform/version comparison, hash and signature policy, validation report, and finding codes | Java 8 `core.jar` implementation with server-free and hostile-fixture evidence; no deployment consumer |
| [security/threat-model.md](security/threat-model.md) | Finalized v1 threat model: assets, actors, boundaries, attack paths, evidence, and residual risks | Finalized documentation; server-free evidence only, with D-001/D-002 limits |
| [security/token-records.md](security/token-records.md) | Host-provisioned token record format and creation | WP-3.3 lifecycle and WP-3.4 owner/scope narrowing implemented |
| [security/rbac.md](security/rbac.md) | Closed permission registry, role/path evaluation, token owner intersection, explain mode, and reload behavior | Java 8 evaluator and REST/WebSocket enforcement implemented |
| [security/web-protections.md](security/web-protections.md) | Rate limits, token-mode lockout, WebSocket Origin, security headers, endpoint-size bounds, CSRF policy, and trusted proxies | Java 8 enforcement implemented; server-free evidence only |
| [security/secure-deployment.md](security/secure-deployment.md) | WP-3.7 secure-deployment contract: threat model finalization, Cloudflare Tunnel example, verified sources, Access/CI tokens, verification checklist, and hardening checklist | Merged documentation; guides and checklist are available, but all Cloudflare checks are `NOT RUN` and real compatibility is unverified under D-002 |

## How these documents are checked

[`tools/spec/`](../tools/spec/) lints the OpenAPI and AsyncAPI documents, validates the
example configuration against the JSON Schema plus cross-reference and path rules, and
checks the deployment transition, staging, and bundle data blocks. CI runs
`npm ci && npm run lint && npm test` in that directory as the `Spec` job.

The checks prove that the specifications are internally consistent. They do not prove
that an implementation conforms; contract tests against a running server are a later work
package.

## Change rules

- Change the specification first, then the implementation, then the contract tests.
- A breaking API change requires a new major API version. See
  [ADR-0009](../docs/adr/ADR-0009-public-api-versioning.md).
- A new error code must be added to [api/errors.md](api/errors.md) in the same change that
  produces it.
- The normative deployment transition data is the fenced YAML block in
  [deployment/state-machine.md](deployment/state-machine.md); update the checker and tests
  when its rules change.
