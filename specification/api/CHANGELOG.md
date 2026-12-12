# API changelog

All notable changes to the DeployMC HTTP and WebSocket API under `/api/v1` are recorded here. The
format follows Keep a Changelog. The API version is `v1`; a breaking change requires a new major
API version. A deprecated operation carries `Deprecation` and `Sunset` headers, stays functional
for at least one minor release, and is listed here before removal.

## Unreleased

### Added

- HTTP v1: `/healthz`, `/readyz`, server info, doctor, identity, optional metrics, sandboxed file
  operations and content ranges, snapshot history/content/diff/restore/prune, deployment
  create/list/read/validate/cancel/rollback/safe-state acknowledgment, and audit
  query/export/verify.
- WebSocket v1 at `/api/v1/ws`: `console`, `deployments`, `files`, and `presence` channels;
  `subscribe`, `unsubscribe`, and `ping` control messages; `console.line`, `console.gap`,
  `console.command.result`, `deployment.state`, `file.changed`, `presence.changed`,
  `server.notice`, and `events.gap` events.
- `console.command` client message for bounded command execution with one-time confirmation.
- `GET /api/v1/deployments` accepts optional `cursor` and `limit` query parameters and returns
  `nextCursor` in `DeploymentList`. Records are ordered newest first by creation time, then by
  opaque id, and a malformed cursor is `request.invalid-cursor`.
- Webhook management: `GET /api/v1/webhooks`, `POST /api/v1/webhooks`,
  `DELETE /api/v1/webhooks/{id}`, `POST /api/v1/webhooks/{id}/test`, and
  `GET /api/v1/webhooks/{id}/deliveries`, all requiring `webhooks.manage`. The registration
  signing secret is returned exactly once by the create response and never by a listing,
  delivery record, audit record, or log.

### Changed

- Deployment operations document the shared `429 TooManyRequests` response and the
  `RateLimit-Limit`, `RateLimit-Remaining`, and `RateLimit-Reset` headers the transport emits.
- Removed the unused `Idempotency-Key` header parameter component. `POST /api/v1/deployments`
  carries `idempotencyKey` and `idempotencyFingerprint` in the request body.

### Documentation

- Added `specification/api/java-api.md`, the normative v1 contract for the separate in-process Java
  API module (`api/`). It covers service registration, extension interfaces, binary-compatibility
  rules, Javadoc and example requirements, and an implemented/not-implemented table. It does not
  change the HTTP or WebSocket API, and the surfaces it describes are not implemented yet.
- Java API v1 quality gates: `:api:javadoc` now runs with `-Xdoclint:all` and `-Werror`, and
  `:api:apiSignatureCheck` compares the compiled public surface against a reviewed baseline
  signature file because no previous API artifact has been released. A compiling sample plugin with
  tests lives in `examples/java-api-plugin/`. See `api/README.md`. No HTTP or WebSocket operation
  changed.

### Deprecated

- None.

## Versioning

`v1` is not released yet. Until the first public release, the OpenAPI and AsyncAPI documents are
the source of truth and this changelog records the accumulated surface. After `v1.0.0`, every
additive change gets an entry and every deprecation records its `Deprecation` date, `Sunset` date,
and replacement operation.
