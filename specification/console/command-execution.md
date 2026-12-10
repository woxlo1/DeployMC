# Console command execution

Version 1. This document defines the command execution boundary implemented in
`io.github.woxlo1.deploymc.core.console.ConsoleCommandService` for PART 6.4 of the master
specification. Only the core boundary is implemented; no transport message, REST route, in-game
command, or Web UI consumes it yet.

## Authorization

The caller must authenticate the identity and authorize `console.command` before calling the
service. The WebSocket console listener performs that check and answers a denied request with a
`DENIED` result without dispatching. The transport gate's `console.read` still governs the
connection.

## WebSocket message

Client to server:

```json
{"type":"console.command","id":"01J00000000000000000000009","command":"say hello","confirmation":"<64 hex, optional>"}
```

Server to client, using the shared event envelope:

```json
{"id":"evt-00000001","type":"console.command.result","sequence":4,"protocolVersion":"1","timestamp":"2026-12-09T00:00:00Z","payload":{"requestId":"01J00000000000000000000009","status":"EXECUTED","detail":"executed"}}
```

`id` is the client request id (8-128 characters) and is echoed as `requestId`. `status` is the
closed outcome enum above. `confirmationToken` appears only for `CONFIRMATION_REQUIRED`, and
`detail` is bounded and never repeats the command. The message and event are declared in
`specification/api/asyncapi.yaml`.

## Bukkit dispatch

`ConsoleBridge.dispatchCommand` returns what the platform observed. On the primary thread the
Bukkit adapter calls `Server.dispatchCommand(consoleSender, command)` and reports `EXECUTED` or
`NOT_FOUND` from its boolean. Off the primary thread it schedules the command on the global
scheduler and reports `SCHEDULED`, because the result is not observable there. An unavailable
platform capture still reports the dispatch honestly; it never invents `EXECUTED`.

## Processing order

1. Validate the identity id, the command text (non-empty, at most 512 characters), and the
   optional confirmation token.
2. **Unsafe guard** (below). A blocked command is never dispatched.
3. **Rate limit** per identity.
4. **Host policy** `allow` / `deny` / `confirm`.
5. **Confirmation** for a `confirm` match.
6. **Dispatch** on the platform.
7. **Audit** every attempt with its final outcome.

## Unsafe guard

A closed, non-configurable list blocks commands that would re-enter DeployMC's lifecycle or stop
the server while a command is being dispatched:

- `stop`, `restart`, `reload`, `end` as the first token.
- `deploymc` or `dmc` followed by `reload`, `restart`, `stop`, `disable`, `unload`, or `shutdown`.

The guard is independent of the configuration, so no allow pattern can override it. Anything else,
including `say stop`, is not blocked.

## Policy

`console.command-policy` supplies case-insensitive glob patterns where `*` matches any run of
characters. Evaluation order is deny, then confirm, then allow; a command that matches no allow
pattern is denied. A command is normalized for matching only (trimmed, one leading slash removed,
whitespace collapsed, lower-cased) and dispatched with its original case.

## Rate limit

Ten commands per identity per fixed one-minute window by default, with at most 1,024 tracked
identities. The budget is `console.command-rate-limit-per-minute` (hot-reloadable, 1-1000).

## Confirmation

When a command matches a confirm pattern, the service returns `CONFIRMATION_REQUIRED` with a
one-time token. The token is 256 random bits, bound to the identity and the normalized command,
expires after 60 seconds, and is consumed on first successful use. At most four tokens per
identity and 1,024 in total are retained; the oldest entry is dropped when a bound is reached. A
failed token never executes the command.

## Outcomes

| Outcome | Meaning |
|---|---|
| `EXECUTED` | The platform executed the command. |
| `SCHEDULED` | The platform accepted it on the correct thread; the result is not observable. |
| `FAILED` | Unknown command, rejected dispatch, or a dispatch exception. |
| `DENIED` | The host policy did not allow it. |
| `UNSAFE` | The hard guard blocked it. |
| `RATE_LIMITED` | The identity budget is exhausted. |
| `CONFIRMATION_REQUIRED` | A token was issued. |
| `CONFIRMATION_INVALID` | Unknown, expired, or mismatched token. |
| `INVALID` | Empty, over-long, or missing identity. |

Only `EXECUTED` and `SCHEDULED` are successful dispatch. `FAILED`, `DENIED`, `UNSAFE`,
`RATE_LIMITED`, `CONFIRMATION_REQUIRED`, `CONFIRMATION_INVALID`, and `INVALID` are never success.

## Audit

The host `CommandAudit` callback receives the identity id, the command, and the outcome for every
attempt, including denials and confirmation requests. The bounded result detail never repeats the
command text. The host adapter is responsible for durable audit storage.

## Limits

| Limit | Value |
|---|---|
| Command length | 512 characters |
| Patterns per list | 256 |
| Pattern length | 256 characters |
| Commands per identity per minute | 10 default |
| Tracked rate-limit identities | 1,024 |
| Pending confirmations | 1,024 total / 4 per identity |
| Confirmation lifetime | 60 seconds |
| Result detail | 256 characters |

## Not implemented

The REST command route, the in-game command, and the Web console input are `NOT IMPLEMENTED`.
Command output capture is still unavailable; a dispatched command reports only the platform's
dispatch result.
