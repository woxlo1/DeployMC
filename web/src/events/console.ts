/**
 * Bounded client helpers for the console WebSocket channel.
 *
 * Console lines carry arbitrary server output, so every event is validated against the AsyncAPI
 * envelope and payload bounds before the UI sees it. Control frames target only the console
 * channel and include filters only when an expression is present.
 */
import { WS_PROTOCOL_VERSION } from '../api/generated-events';

export interface ConsoleFilters {
  readonly expression?: string;
}

export interface ConsoleLinePayload {
  readonly level: string;
  readonly message: string;
  readonly loggerName?: string;
  readonly threadName?: string;
  readonly truncated?: boolean;
}

export interface ConsoleLine {
  readonly id: string;
  readonly type: 'console.line';
  readonly sequence: number;
  readonly protocolVersion: typeof WS_PROTOCOL_VERSION;
  readonly timestamp: string;
  readonly payload: ConsoleLinePayload;
}

export interface ConsoleGapPayload {
  readonly dropped: number;
  readonly lastDeliveredSequence?: number;
}

export interface ConsoleGap {
  readonly id: string;
  readonly type: 'console.gap';
  readonly sequence: number;
  readonly protocolVersion: typeof WS_PROTOCOL_VERSION;
  readonly timestamp: string;
  readonly payload: ConsoleGapPayload;
}

export type ConsoleCommandStatus =
  | 'EXECUTED'
  | 'SCHEDULED'
  | 'FAILED'
  | 'DENIED'
  | 'UNSAFE'
  | 'RATE_LIMITED'
  | 'CONFIRMATION_REQUIRED'
  | 'CONFIRMATION_INVALID'
  | 'INVALID';

export interface ConsoleCommandResultPayload {
  readonly requestId: string;
  readonly status: ConsoleCommandStatus;
  readonly confirmationToken?: string;
  readonly detail?: string;
}

export interface ConsoleCommandResult {
  readonly id: string;
  readonly type: 'console.command.result';
  readonly sequence: number;
  readonly protocolVersion: typeof WS_PROTOCOL_VERSION;
  readonly timestamp: string;
  readonly payload: ConsoleCommandResultPayload;
}

const MAX_FRAME_LENGTH = 65_536;
const MAX_LEVEL_LENGTH = 32;
const MAX_MESSAGE_LENGTH = 16_384;
const MAX_NAME_LENGTH = 256;
const MIN_REQUEST_ID_LENGTH = 8;
const MAX_REQUEST_ID_LENGTH = 128;
const MAX_DETAIL_LENGTH = 256;
const ENVELOPE_FIELDS: ReadonlySet<string> = new Set([
  'id',
  'type',
  'sequence',
  'protocolVersion',
  'timestamp',
  'payload',
]);
const CONSOLE_LINE_FIELDS: ReadonlySet<string> = new Set([
  'level',
  'message',
  'loggerName',
  'threadName',
  'truncated',
]);
const CONSOLE_GAP_FIELDS: ReadonlySet<string> = new Set(['dropped', 'lastDeliveredSequence']);
const CONSOLE_COMMAND_RESULT_FIELDS: ReadonlySet<string> = new Set([
  'requestId',
  'status',
  'confirmationToken',
  'detail',
]);
const CONSOLE_COMMAND_STATUSES: ReadonlySet<string> = new Set([
  'EXECUTED',
  'SCHEDULED',
  'FAILED',
  'DENIED',
  'UNSAFE',
  'RATE_LIMITED',
  'CONFIRMATION_REQUIRED',
  'CONFIRMATION_INVALID',
  'INVALID',
]);
const UTC_INSTANT = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d+)?Z$/;
const CONFIRMATION_TOKEN = /^[0-9a-f]{64}$/;

interface EnvelopeBase {
  readonly id: string;
  readonly sequence: number;
  readonly timestamp: string;
  readonly payload: Record<string, unknown>;
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function hasOnlyFields(value: Record<string, unknown>, allowed: ReadonlySet<string>): boolean {
  return Object.keys(value).every((key) => allowed.has(key));
}

function boundedText(value: unknown, maxLength: number): value is string {
  return typeof value === 'string' && value.length <= maxLength;
}

function optionalBoundedText(value: unknown, maxLength: number): value is string | undefined {
  return value === undefined || boundedText(value, maxLength);
}

function isConsoleCommandStatus(value: unknown): value is ConsoleCommandStatus {
  return typeof value === 'string' && CONSOLE_COMMAND_STATUSES.has(value);
}

function optionalConfirmationToken(value: unknown): value is string | undefined {
  return value === undefined || (typeof value === 'string' && CONFIRMATION_TOKEN.test(value));
}

function boundedTimestamp(value: unknown): value is string {
  return typeof value === 'string' && UTC_INSTANT.test(value) && Number.isFinite(Date.parse(value));
}

function boundedSequence(value: unknown): value is number {
  return typeof value === 'number' && Number.isSafeInteger(value) && value >= 0;
}

function parseEnvelope(raw: string, expectedType: string): EnvelopeBase | null {
  if (typeof raw !== 'string' || raw.length === 0 || raw.length > MAX_FRAME_LENGTH) {
    return null;
  }

  let value: unknown;
  try {
    value = JSON.parse(raw);
  } catch {
    return null;
  }
  if (!isRecord(value) || !hasOnlyFields(value, ENVELOPE_FIELDS)) {
    return null;
  }
  if (
    value.type !== expectedType ||
    value.protocolVersion !== WS_PROTOCOL_VERSION ||
    typeof value.id !== 'string' ||
    value.id.length === 0 ||
    !boundedSequence(value.sequence) ||
    !boundedTimestamp(value.timestamp) ||
    !isRecord(value.payload)
  ) {
    return null;
  }

  return {
    id: value.id,
    sequence: value.sequence,
    timestamp: value.timestamp,
    payload: value.payload,
  };
}

export function subscribeConsoleFrame(id: string, filters?: ConsoleFilters): string {
  const expression = filters?.expression;
  return JSON.stringify({
    type: 'subscribe',
    id,
    channels: ['console'],
    ...(expression !== undefined ? { filters: { expression } } : {}),
  });
}

export function unsubscribeConsoleFrame(id: string): string {
  return JSON.stringify({ type: 'unsubscribe', id, channels: ['console'] });
}

export function consoleCommandFrame(id: string, command: string, confirmation?: string): string {
  return JSON.stringify({
    type: 'console.command',
    id,
    command,
    ...(confirmation !== undefined ? { confirmation } : {}),
  });
}

export function parseConsoleLineEvent(raw: string): ConsoleLine | null {
  const envelope = parseEnvelope(raw, 'console.line');
  if (envelope === null || !hasOnlyFields(envelope.payload, CONSOLE_LINE_FIELDS)) {
    return null;
  }

  const { level, message, loggerName, threadName, truncated } = envelope.payload;
  if (
    !boundedText(level, MAX_LEVEL_LENGTH) ||
    !boundedText(message, MAX_MESSAGE_LENGTH) ||
    !optionalBoundedText(loggerName, MAX_NAME_LENGTH) ||
    !optionalBoundedText(threadName, MAX_NAME_LENGTH) ||
    (truncated !== undefined && typeof truncated !== 'boolean')
  ) {
    return null;
  }

  return {
    id: envelope.id,
    type: 'console.line',
    sequence: envelope.sequence,
    protocolVersion: WS_PROTOCOL_VERSION,
    timestamp: envelope.timestamp,
    payload: {
      level,
      message,
      ...(loggerName !== undefined ? { loggerName } : {}),
      ...(threadName !== undefined ? { threadName } : {}),
      ...(truncated !== undefined ? { truncated } : {}),
    },
  };
}

export function parseConsoleGapEvent(raw: string): ConsoleGap | null {
  const envelope = parseEnvelope(raw, 'console.gap');
  if (envelope === null || !hasOnlyFields(envelope.payload, CONSOLE_GAP_FIELDS)) {
    return null;
  }

  const { dropped, lastDeliveredSequence } = envelope.payload;
  if (
    typeof dropped !== 'number' ||
    !Number.isSafeInteger(dropped) ||
    dropped < 1 ||
    (lastDeliveredSequence !== undefined &&
      (typeof lastDeliveredSequence !== 'number' ||
        !Number.isSafeInteger(lastDeliveredSequence) ||
        lastDeliveredSequence < 0))
  ) {
    return null;
  }

  return {
    id: envelope.id,
    type: 'console.gap',
    sequence: envelope.sequence,
    protocolVersion: WS_PROTOCOL_VERSION,
    timestamp: envelope.timestamp,
    payload: {
      dropped,
      ...(lastDeliveredSequence !== undefined ? { lastDeliveredSequence } : {}),
    },
  };
}

export function parseConsoleCommandResultEvent(raw: string): ConsoleCommandResult | null {
  const envelope = parseEnvelope(raw, 'console.command.result');
  if (envelope === null || !hasOnlyFields(envelope.payload, CONSOLE_COMMAND_RESULT_FIELDS)) {
    return null;
  }

  const { requestId, status, confirmationToken, detail } = envelope.payload;
  if (
    !boundedText(requestId, MAX_REQUEST_ID_LENGTH) ||
    requestId.length < MIN_REQUEST_ID_LENGTH ||
    !isConsoleCommandStatus(status) ||
    !optionalConfirmationToken(confirmationToken) ||
    !optionalBoundedText(detail, MAX_DETAIL_LENGTH)
  ) {
    return null;
  }

  return {
    id: envelope.id,
    type: 'console.command.result',
    sequence: envelope.sequence,
    protocolVersion: WS_PROTOCOL_VERSION,
    timestamp: envelope.timestamp,
    payload: {
      requestId,
      status,
      ...(confirmationToken !== undefined ? { confirmationToken } : {}),
      ...(detail !== undefined ? { detail } : {}),
    },
  };
}
