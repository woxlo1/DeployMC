# DeployMC TypeScript SDK contract

> **Status: normative contract for WP-7.4 (2026-12-25).** This document defines the public
> boundary for the TypeScript SDK. It does not claim a published npm package or a live-server
> compatibility result.

## 1. Scope

The SDK is a typed client for the versioned DeployMC REST and WebSocket APIs. It is usable from
Node.js and modern browsers, does not expose transport internals, and never creates an unauthenticated
request. The generated layer mirrors the reviewed OpenAPI and AsyncAPI contracts; the ergonomic layer
adds safe defaults and bounded helpers without widening the generated surface.

The package name, registry publication, and provenance are pending D-003. Until publication is
approved, package tests use the repository workspace and no release is claimed.

## 2. Package and runtime boundary

- The package emits ESM and CommonJS entry points with matching type declarations.
- The browser build uses `fetch` and the browser WebSocket API. It never imports Node-only modules.
- The Node build may use platform adapters supplied by the caller; it does not read environment
  variables, files, or token stores implicitly.
- Public exports are deliberate and listed from one package entry point. Generated operation modules
  are not a supported deep-import surface.
- Request and response bodies are bounded by the server contract. The client rejects an oversized
  caller-supplied body before sending it.

## 3. Authentication

`createApiTokenAuth(token)` sends `Authorization: Bearer <token>` over the configured HTTPS origin.
`createCloudflareServiceToken(clientId, clientSecret)` sends the two Cloudflare Access service-token
headers. Secrets are held in memory only, are never placed in URLs, WebSocket subprotocols, query
parameters, logs, errors, or serialized client state, and are not retried after an authentication
failure. The WebSocket helper accepts an already-authenticated transport or an explicit handshake
adapter because browser WebSockets cannot set an `Authorization` header.

## 4. REST wrapper

The wrapper exposes typed methods for the reviewed API operations and returns immutable response
objects. Every call accepts an optional `AbortSignal`. `401`, `403`, and `429` are surfaced as typed
errors without server detail leakage. `429` may be retried only when the response is retryable and the
policy permits it; `401` and `403` are never retried.

The default retry policy is closed and bounded: at most three retries, exponential delays of 250 ms,
500 ms, and 1 s, a 10 s total retry budget, and a maximum `Retry-After` delay of 5 s. Jitter is
deterministic when a test policy supplies a seed. Non-idempotent mutations are not retried unless the
caller supplies an idempotency key and the operation contract permits that key.

Idempotency helpers generate a caller-visible key, attach it only to operations that declare
`Idempotency-Key`, and return the key with the request result. They do not invent idempotency support
for operations that lack it.

## 5. Pagination and errors

Collection methods expose an async iterator that follows opaque `nextCursor` values. It enforces the
server page-size maximum, stops on a missing cursor, detects a repeated cursor, and honors
`AbortSignal`. It does not decode or construct cursors locally.

All failures extend `DeployMCError` and carry a stable catalog code, HTTP status when available,
request id when available, retryability, and a redacted detail string. The SDK error registry is
generated from `specification/api/error-catalog.yaml`; an unknown server code becomes
`server.internal` for callers while preserving the request id. Raw response bodies, authorization
headers, tokens, and host paths are never included in an error.

## 6. WebSocket helper

The helper provides typed builders and parsers for the reviewed AsyncAPI envelopes, including
`deployment.state`, `console.line`, `console.gap`, and `server.notice`. Unknown event types,
malformed envelopes, invalid sequence values, and oversized frames are rejected without widening the
subscription. Callers subscribe with bounded filters and receive an async stream with explicit close
and reconnect events.

Reconnect uses a bounded exponential schedule (250 ms, 500 ms, 1 s, 2 s, 4 s, then a 30 s cap) and a
caller-configured attempt limit. Permission close `4403` is terminal until the caller supplies a new
identity. The helper never puts a bearer token in a URL or subprotocol. Browser callers must provide a
same-origin authenticated handshake adapter or use a server-side session boundary.

## 7. Verification and documentation

The SDK contract is satisfied only when all of the following run in CI:

1. OpenAPI and AsyncAPI generated outputs match their reviewed specifications.
2. Node and browser test environments cover authentication headers, retry decisions, idempotency,
   cursor iteration, error redaction, typed event parsing, close `4403`, and reconnect bounds.
3. ESM and CommonJS bundles load with matching type declarations and no Node-only browser imports.
4. Runnable examples use placeholder tokens and hosts and show cancellation, pagination, and a typed
   error handler.
5. A live-instance contract job runs only with a short-lived CI secret, never writes the secret to an
   artifact, and records pass/fail without claiming a support tier.

The live-instance job is `NOT RUN` until a suitable authenticated environment and D-003 distribution
decision exist. Server-free tests do not establish live compatibility.

## 8. Implemented / not implemented

| Surface | Status | Evidence |
|---|---|---|
| Webhook signature verification sample | **Implemented** | `sdk/typescript/src/webhookSignature.ts` |
| Generated REST client and typed API models | **Not implemented** | No SDK generator or generated package entry point |
| Ergonomic REST wrapper and auth helpers | **Not implemented** | No SDK wrapper |
| Retry/backoff and idempotency helpers | **Not implemented** | No SDK policy implementation |
| Cursor pagination iterators | **Not implemented** | No SDK iterator |
| Typed WebSocket helper and event parsers | **Not implemented** | No SDK WebSocket package |
| ESM/CJS browser-compatible package build | **Not implemented** | `sdk/typescript` has no build configuration |
| Typed error catalog | **Not implemented** | No generated SDK error registry |
| Runnable SDK examples and live contract tests | **Not implemented** | No SDK examples or live-instance job |

