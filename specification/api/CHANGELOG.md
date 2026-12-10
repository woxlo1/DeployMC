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

### Changed

- None.

### Deprecated

- None.

## Versioning

`v1` is not released yet. Until the first public release, the OpenAPI and AsyncAPI documents are
the source of truth and this changelog records the accumulated surface. After `v1.0.0`, every
additive change gets an entry and every deprecation records its `Deprecation` date, `Sunset` date,
and replacement operation.
