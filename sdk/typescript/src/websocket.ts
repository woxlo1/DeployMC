import { SERVER_EVENT_TYPES, type ServerEventType } from './generated-events.js';

export type TypedServerEvent = { readonly type: ServerEventType; readonly sequence: number; readonly payload: Readonly<Record<string, unknown>> };

export function parseServerEvent(input: unknown, maxBytes = 256 * 1024): TypedServerEvent {
  const text = typeof input === 'string' ? input : JSON.stringify(input);
  if (text.length > maxBytes) throw new TypeError('WebSocket frame is oversized');
  let value: any;
  try { value = typeof input === 'string' ? JSON.parse(input) : input; } catch { throw new TypeError('WebSocket frame is invalid'); }
  if (!value || typeof value !== 'object' || !SERVER_EVENT_TYPES.includes(value.type) ||
      !Number.isSafeInteger(value.sequence) || value.sequence < 0 ||
      !value.payload || typeof value.payload !== 'object' || Array.isArray(value.payload)) {
    throw new TypeError('WebSocket event is invalid');
  }
  return Object.freeze({ type: value.type, sequence: value.sequence, payload: Object.freeze({ ...value.payload }) });
}

export interface ReconnectPolicy { readonly maxAttempts?: number; readonly delaysMs?: readonly number[]; }
export function reconnectDelay(attempt: number, policy: ReconnectPolicy = {}): number {
  const delays = policy.delaysMs ?? [250, 500, 1000, 2000, 4000];
  return Math.min(Math.max(0, delays[Math.min(Math.max(0, attempt), delays.length - 1)] ?? 30000), 30000);
}
