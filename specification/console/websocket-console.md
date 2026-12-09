# WebSocket console channel

Version 1. This document defines the concrete `console` channel behavior on `/api/v1/ws`
alongside `specification/api/asyncapi.yaml` and the
[filter expression language](filter-expression.md). The Java implementation is
`io.github.woxlo1.deploymc.transport.ConsoleEventPublisher`,
`ConsoleWebSocketListener`, `ConsoleEvent`, and `CompositeWebSocketListener`, with the bounded
buffer from `core.console.LogRingBuffer`.

## Authorization

Every WebSocket upgrade and text frame already requires `console.read` at the transport gate. A
console subscription additionally requires `console.read` and is re-authorized before every
delivered line. A denied subscription closes the session; a role change stops delivery.

## Control frames

```json
{"type":"subscribe","id":"01J00000000000000000000001","channels":["console"],"filters":{"expression":"level>=WARN"}}
{"type":"unsubscribe","id":"01J00000000000000000000002","channels":["console"]}
{"type":"ping"}
```

- `subscribe` is explicit; opening a connection does not subscribe it to the console.
- The concrete `filters` shape for this channel is `{"expression": "<filter expression>"}`. The
  expression is optional; an absent expression means no filter. Only one expression per
  subscription is supported, and a resubscribe replaces the previous filter.
- Invalid JSON, unknown filter keys, a non-string expression, or an expression that fails to parse
  is ignored fail-closed: the subscription is not created and no unfiltered stream is opened.
- `unsubscribe` removes the subscription. Closing the connection removes it too, including when
  the transport closes the channel without a close frame.
- `ping` returns a `server.notice` event with `notice: "pong"` when the session is subscribed.

## Backfill

On a successful subscribe, the server sends up to 500 of the newest buffered lines that match the
subscription filter, oldest first, before live delivery. The ring buffer defaults to 5,000 records
and 8 MiB. If lines were dropped by the buffer cap, a `console.gap` event with `dropped` and no
`lastDeliveredSequence` follows the backfill. Backfill is best effort and bounded; it is not a
resume protocol, and the per-connection `sequence` is not the ring-buffer sequence.

## Events and sequence numbers

Server events use the AsyncAPI envelope: `id` (`evt-` plus eight digits), `type`, `sequence`,
`protocolVersion` `"1"`, `timestamp`, and `payload`.

- `sequence` is per connection, starts at 0, and increases by one for every accepted send. The
  deployment and console publishers share one counter through `WebSocketSessionSequences`, so a
  connection with both channels sees one monotonic sequence.
- `console.line` payload: `level` (32 characters), `message` (16,384 characters, truncated with
  `truncated: true`), optional `loggerName` and `threadName` (256 characters each).
- `console.gap` payload: `dropped` (at least 1) and optional `lastDeliveredSequence`.
- `server.notice` payload for a ping response: `{"notice":"pong"}`.

## Backpressure and memory

The per-connection outbound queue is bounded (default 1,000 messages and 2 MiB). When it is full,
the message is dropped, a gap notice is coalesced, and a sustained overflow closes the slow
consumer. Logging never blocks on a consumer. The gap notice is an AsyncAPI `console.gap`
envelope whose payload carries only `dropped`; `lastDeliveredSequence` is optional and is not
emitted.

## Limits

| Limit | Value |
|---|---|
| Console subscriptions per publisher | 1000 |
| Backfill lines per subscribe | 500 |
| Ring buffer | 5,000 records / 8 MiB defaults |
| Outbound queue | 1,000 messages / 2 MiB defaults |
| Message payload | 16,384 characters |
| WebSocket connections | 50 global / 5 per identity defaults |

## Implemented and not implemented

Implemented: explicit subscriptions, `filters.expression`, bounded backfill, shared per-connection
sequence, ping/pong, a periodic WebSocket ping heartbeat on writer idle with a 60-second default
reader idle timeout, bounded slow-consumer queue with AsyncAPI-envelope gap notices, detach
cleanup, the composite listener, the per-identity WebSocket connection limit (enforced at upgrade
with `server.busy`), subscription removal before a permission-loss close (a listener can keep the
connection when another channel still needs it), and host wiring of log capture into the console
publisher (`ConsoleRuntime` attaches capture on enable and detaches it on disable;
`console.enabled` and `console.buffer-lines` are honored). The Bukkit capability map advertises
`log.capture` and `log.attribution` as available, and `log.capture.structured` when the Log4j core
is visible.

Remaining deviations: the transport-level WebSocket permission is connection-wide, so a role loss
that the transport notices removes the affected listener subscriptions and closes the connection
when no listener keeps it; a per-channel role loss that the transport does not notice is only
enforced by the per-event authorization skip. The JUL fallback approximates the thread name from
the publishing thread.
