/**
 * Strict parser for the generated `presence.changed` payload.
 *
 * Only the sandbox-relative path and closed state are retained. Display names and other payload
 * fields are validated but never stored or rendered, so the editor shows report counts rather than
 * identities.
 */
import { isValidRelativePath } from '../api/files';

export const PRESENCE_STATES = ['viewing', 'editing', 'idle'] as const;
export type PresenceState = (typeof PRESENCE_STATES)[number];
export const MAX_PRESENCE_REPORTS = 64;

const MAX_PATH_LENGTH = 4096;
const MAX_DISPLAY_NAME_LENGTH = 256;

export interface PresenceReport {
  readonly path: string;
  readonly state: PresenceState;
}

export interface PresenceSummary {
  readonly viewing: number;
  readonly editing: number;
  readonly idle: number;
  readonly total: number;
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function hasControlCharacter(value: string): boolean {
  for (let index = 0; index < value.length; index += 1) {
    const code = value.charCodeAt(index);
    if (code <= 0x1f || code === 0x7f) {
      return true;
    }
  }
  return false;
}

/** Accepts only the closed payload shape. Identity-like fields are checked and discarded. */
export function parsePresenceReport(payload: unknown): PresenceReport | null {
  if (!isRecord(payload)) {
    return null;
  }
  const fields = new Set(['path', 'state', 'displayName']);
  if (!Object.keys(payload).every((key) => fields.has(key))) {
    return null;
  }
  if (
    typeof payload.path !== 'string' ||
    payload.path.length === 0 ||
    payload.path.length > MAX_PATH_LENGTH ||
    !isValidRelativePath(payload.path) ||
    typeof payload.state !== 'string' ||
    !(PRESENCE_STATES as readonly string[]).includes(payload.state)
  ) {
    return null;
  }
  if (
    payload.displayName !== undefined &&
    (typeof payload.displayName !== 'string' ||
      payload.displayName.length > MAX_DISPLAY_NAME_LENGTH ||
      hasControlCharacter(payload.displayName))
  ) {
    return null;
  }
  return { path: payload.path, state: payload.state as PresenceState };
}

export function emptyPresenceSummary(): PresenceSummary {
  return { viewing: 0, editing: 0, idle: 0, total: 0 };
}

/** Aggregates bounded reports into counts without exposing names, ids, or raw payload text. */
export function summarizePresence(reports: Iterable<PresenceReport>): PresenceSummary {
  let viewing = 0;
  let editing = 0;
  let idle = 0;
  let total = 0;
  for (const report of reports) {
    if (total >= MAX_PRESENCE_REPORTS) {
      break;
    }
    total += 1;
    if (report.state === 'viewing') {
      viewing += 1;
    } else if (report.state === 'editing') {
      editing += 1;
    } else {
      idle += 1;
    }
  }
  return { viewing, editing, idle, total };
}
