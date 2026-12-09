import { describe, expect, it } from 'vitest';
import { WS_PROTOCOL_VERSION } from '../api/generated-events';
import {
  parseConsoleGapEvent,
  parseConsoleLineEvent,
  subscribeConsoleFrame,
  unsubscribeConsoleFrame,
} from './console';

function lineEvent(
  payload: Record<string, unknown> = {},
  envelope: Record<string, unknown> = {},
): string {
  return JSON.stringify({
    id: 'evt_console_0001',
    type: 'console.line',
    sequence: 1,
    protocolVersion: WS_PROTOCOL_VERSION,
    timestamp: '2026-12-09T05:00:00Z',
    payload: { level: 'INFO', message: 'server started', ...payload },
    ...envelope,
  });
}

function gapEvent(
  payload: Record<string, unknown> = {},
  envelope: Record<string, unknown> = {},
): string {
  return JSON.stringify({
    id: 'evt_console_gap_0001',
    type: 'console.gap',
    sequence: 2,
    protocolVersion: WS_PROTOCOL_VERSION,
    timestamp: '2026-12-09T05:00:01Z',
    payload: { dropped: 3, ...payload },
    ...envelope,
  });
}

describe('console control frames', () => {
  it('subscribes to only the console channel without filters', () => {
    expect(JSON.parse(subscribeConsoleFrame('frame_0001'))).toEqual({
      type: 'subscribe',
      id: 'frame_0001',
      channels: ['console'],
    });
    expect(JSON.parse(subscribeConsoleFrame('frame_0001', {}))).toEqual({
      type: 'subscribe',
      id: 'frame_0001',
      channels: ['console'],
    });
  });

  it('includes the filters object only when an expression is present', () => {
    expect(JSON.parse(subscribeConsoleFrame('frame_0001', { expression: 'ERROR' }))).toEqual({
      type: 'subscribe',
      id: 'frame_0001',
      channels: ['console'],
      filters: { expression: 'ERROR' },
    });
  });

  it('unsubscribes from only the console channel', () => {
    expect(JSON.parse(unsubscribeConsoleFrame('frame_0002'))).toEqual({
      type: 'unsubscribe',
      id: 'frame_0002',
      channels: ['console'],
    });
  });
});

describe('parseConsoleLineEvent', () => {
  it('accepts a minimal console line', () => {
    expect(parseConsoleLineEvent(lineEvent())).toEqual({
      id: 'evt_console_0001',
      type: 'console.line',
      sequence: 1,
      protocolVersion: WS_PROTOCOL_VERSION,
      timestamp: '2026-12-09T05:00:00Z',
      payload: { level: 'INFO', message: 'server started' },
    });
  });

  it('accepts sequence zero and fractional UTC timestamps', () => {
    expect(
      parseConsoleLineEvent(lineEvent({}, { sequence: 0, timestamp: '2026-12-09T05:00:00.123Z' })),
    ).toMatchObject({ sequence: 0, timestamp: '2026-12-09T05:00:00.123Z' });
  });

  it('preserves optional payload fields only when present', () => {
    const parsed = parseConsoleLineEvent(
      lineEvent({ loggerName: 'Server', threadName: 'Server Thread', truncated: true }),
    );
    expect(parsed?.payload).toEqual({
      level: 'INFO',
      message: 'server started',
      loggerName: 'Server',
      threadName: 'Server Thread',
      truncated: true,
    });

    const minimal = parseConsoleLineEvent(lineEvent());
    expect(minimal?.payload).not.toHaveProperty('loggerName');
    expect(minimal?.payload).not.toHaveProperty('threadName');
    expect(minimal?.payload).not.toHaveProperty('truncated');
  });

  it('accepts payload fields at their AsyncAPI bounds', () => {
    const parsed = parseConsoleLineEvent(
      lineEvent({
        level: 'L'.repeat(32),
        message: 'm'.repeat(16_384),
        loggerName: 'g'.repeat(256),
        threadName: 't'.repeat(256),
        truncated: false,
      }),
    );
    expect(parsed?.payload.level).toHaveLength(32);
    expect(parsed?.payload.message).toHaveLength(16_384);
    expect(parsed?.payload.loggerName).toHaveLength(256);
    expect(parsed?.payload.threadName).toHaveLength(256);
    expect(parsed?.payload.truncated).toBe(false);
  });

  it('rejects payload fields over their AsyncAPI bounds', () => {
    expect(parseConsoleLineEvent(lineEvent({ level: 'L'.repeat(33) }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({ message: 'm'.repeat(16_385) }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({ loggerName: 'g'.repeat(257) }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({ threadName: 't'.repeat(257) }))).toBeNull();
  });

  it('rejects malformed and non-object frames', () => {
    expect(parseConsoleLineEvent('')).toBeNull();
    expect(parseConsoleLineEvent('not json')).toBeNull();
    expect(parseConsoleLineEvent('null')).toBeNull();
    expect(parseConsoleLineEvent('[]')).toBeNull();
    expect(parseConsoleLineEvent('"console.line"')).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({}, { id: 'i'.repeat(65_600) }))).toBeNull();
  });

  it('rejects invalid envelope fields', () => {
    expect(parseConsoleLineEvent(lineEvent({}, { id: '' }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({}, { id: 1 }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({}, { type: 'console.gap' }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({}, { protocolVersion: '2' }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({}, { protocolVersion: 1 }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({}, { sequence: -1 }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({}, { sequence: 1.5 }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({}, { sequence: '1' }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({}, { timestamp: '2026-12-09' }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({}, { timestamp: 'not-a-date' }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({}, { payload: null }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({}, { payload: [] }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({}, { extra: true }))).toBeNull();
  });

  it('rejects invalid payload fields', () => {
    expect(parseConsoleLineEvent(lineEvent({ level: undefined }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({ message: undefined }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({ level: 42 }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({ message: null }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({ loggerName: null }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({ threadName: 5 }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({ truncated: 'true' }))).toBeNull();
    expect(parseConsoleLineEvent(lineEvent({ unknownField: 'x' }))).toBeNull();
  });
});

describe('parseConsoleGapEvent', () => {
  it('accepts a minimal gap', () => {
    expect(parseConsoleGapEvent(gapEvent())).toEqual({
      id: 'evt_console_gap_0001',
      type: 'console.gap',
      sequence: 2,
      protocolVersion: WS_PROTOCOL_VERSION,
      timestamp: '2026-12-09T05:00:01Z',
      payload: { dropped: 3 },
    });
  });

  it('accepts and preserves lastDeliveredSequence including zero', () => {
    expect(parseConsoleGapEvent(gapEvent({ lastDeliveredSequence: 0 }))?.payload).toEqual({
      dropped: 3,
      lastDeliveredSequence: 0,
    });
    expect(
      parseConsoleGapEvent(gapEvent({ lastDeliveredSequence: Number.MAX_SAFE_INTEGER }))?.payload,
    ).toEqual({ dropped: 3, lastDeliveredSequence: Number.MAX_SAFE_INTEGER });
  });

  it('rejects invalid dropped counts', () => {
    expect(parseConsoleGapEvent(gapEvent({ dropped: 0 }))).toBeNull();
    expect(parseConsoleGapEvent(gapEvent({ dropped: -1 }))).toBeNull();
    expect(parseConsoleGapEvent(gapEvent({ dropped: 1.5 }))).toBeNull();
    expect(parseConsoleGapEvent(gapEvent({ dropped: '3' }))).toBeNull();
    expect(parseConsoleGapEvent(gapEvent({ dropped: undefined }))).toBeNull();
  });

  it('rejects invalid lastDeliveredSequence values', () => {
    expect(parseConsoleGapEvent(gapEvent({ lastDeliveredSequence: -1 }))).toBeNull();
    expect(parseConsoleGapEvent(gapEvent({ lastDeliveredSequence: 0.5 }))).toBeNull();
    expect(parseConsoleGapEvent(gapEvent({ lastDeliveredSequence: '0' }))).toBeNull();
    expect(parseConsoleGapEvent(gapEvent({ lastDeliveredSequence: null }))).toBeNull();
  });

  it('rejects invalid envelopes and unknown fields', () => {
    expect(parseConsoleGapEvent('not json')).toBeNull();
    expect(parseConsoleGapEvent(gapEvent({}, { type: 'console.line' }))).toBeNull();
    expect(parseConsoleGapEvent(gapEvent({}, { protocolVersion: '2' }))).toBeNull();
    expect(parseConsoleGapEvent(gapEvent({}, { id: '' }))).toBeNull();
    expect(parseConsoleGapEvent(gapEvent({}, { sequence: -1 }))).toBeNull();
    expect(parseConsoleGapEvent(gapEvent({}, { timestamp: '2026-12-09' }))).toBeNull();
    expect(parseConsoleGapEvent(gapEvent({}, { extra: true }))).toBeNull();
    expect(parseConsoleGapEvent(gapEvent({ extra: 1 }))).toBeNull();
  });
});
