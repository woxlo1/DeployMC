/**
 * Strict, bounded access to the generated snapshot REST operations.
 *
 * Snapshot metadata and diffs can expose configuration secrets. The UI validates every path and
 * opaque id locally, accepts response fields only through bounded parsers, and never derives a
 * host path or a store blob name. Restore uses the live file entry revision as `If-Match`; when the
 * target is absent the precondition is omitted and the server pins absence under its store lock.
 */
import { ApiRequestError, apiClient, type ApiParameterValue } from './client';
import type {
  DiffContentInfo,
  DiffJarDependencyChange,
  DiffJarDescriptor,
  DiffJarMetadata,
  DiffLineChange,
  DiffLineHunk,
  DiffSemanticChange,
  DiffWordDiff,
  DiffWordSegment,
  RestoreResult,
  SnapshotDiff,
  SnapshotId,
  SnapshotList,
  SnapshotRecord,
} from './generated';
import {
  ROOT_PATH,
  isValidRelativePath,
  listFilesPage,
  parentPath,
  type FileEntry,
  type FileList,
} from './files';

export const SNAPSHOT_PAGE_LIMIT = 50;
export const MAX_HISTORY_ITEMS = 500;
export const MAX_DIFF_TEXT_BYTES = 2 * 1024 * 1024;
export const DIFF_MODES = ['auto', 'text', 'yaml', 'json', 'jar'] as const;

export type DiffMode = (typeof DIFF_MODES)[number];

const MAX_PATH_LENGTH = 4096;
const MAX_CURSOR_LENGTH = 512;
const MAX_ACTOR_LENGTH = 256;
const MAX_CAPTURE_LENGTH = 128;
const MAX_DEPLOYMENT_LENGTH = 128;
const MAX_METADATA_NAME_LENGTH = 512;
const MAX_METADATA_VERSION_LENGTH = 256;
const MAX_DESCRIPTOR_SUMMARY_LENGTH = 4096;
const MAX_NOTE_LENGTH = 512;
const MAX_LINE_TEXT_LENGTH = 1024 * 1024;
const MAX_SEMANTIC_SCALAR_LENGTH = 4096;
const MAX_SEMANTIC_TYPE_LENGTH = 64;
const MAX_SEMANTIC_PATH_LENGTH = 1024;
const MAX_ORDER_ITEMS = 1024;
const MAX_HUNKS = 4096;
const MAX_HUNK_LINES = 4096;
const MAX_WORD_DIFFS = 4096;
const MAX_WORD_SEGMENTS = 4096;
const MAX_SEMANTIC_CHANGES = 4096;
const MAX_JAR_ENTRIES = 4096;
const MAX_JAR_DESCRIPTORS = 64;
const MAX_FIELD_CHANGES = 512;
const MAX_DEPENDENCY_CHANGES = 1024;
const MAX_REVISION_PAGES = 10;
const MAX_LINE_NUMBER = 100_000;

const SNAPSHOT_ID = /^snap_[0-9a-z]{26}$/;
const REVISION = /^sha256:[0-9a-f]{64}$/;
const FILE_MODE = /^[0-7]{4}$/;
const UTC_INSTANT = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d+)?Z$/;
const KINDS = new Set(['file', 'jar', 'deleted', 'directory']);
const REASONS = new Set(['edit', 'delete', 'rename', 'deploy', 'restore']);
const STATUSES = new Set(['identical', 'changed']);
const STRATEGIES = new Set(['none', 'line', 'semantic', 'text-fallback', 'jar-metadata']);
const LINE_KINDS = new Set(['context', 'removed', 'added']);
const ENDINGS = new Set(['LF', 'CRLF', 'CR', 'EOF']);
const SEGMENT_KINDS = new Set(['unchanged', 'removed', 'added']);
const SEMANTIC_KINDS = new Set(['added', 'removed', 'changed', 'renamed', 'reordered']);
const DEPENDENCY_KINDS = new Set(['added', 'removed', 'scope-changed']);

interface TextBudget {
  remaining: number;
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function hasOnlyFields(value: Record<string, unknown>, allowed: ReadonlySet<string>): boolean {
  return Object.keys(value).every((key) => allowed.has(key));
}

function boundedText(value: unknown, max: number, budget?: TextBudget): value is string {
  if (typeof value !== 'string' || value.length > max) {
    return false;
  }
  if (budget !== undefined) {
    budget.remaining -= value.length;
    if (budget.remaining < 0) {
      return false;
    }
  }
  return true;
}

function boundedNullableText(
  value: unknown,
  max: number,
  budget?: TextBudget,
): value is string | null {
  return value === null || boundedText(value, max, budget);
}

function boundedInteger(value: unknown, max: number): value is number {
  return typeof value === 'number' && Number.isSafeInteger(value) && value >= 0 && value <= max;
}

function boundedSignedInteger(value: unknown): value is number {
  return typeof value === 'number' && Number.isSafeInteger(value);
}

function boundedLine(value: unknown): value is number | null {
  return value === null || boundedInteger(value, MAX_LINE_NUMBER);
}

function boundedUtcInstant(value: unknown): value is string {
  return typeof value === 'string' && UTC_INSTANT.test(value) && Number.isFinite(Date.parse(value));
}

/** File listings expose revisions as quoted ETags; `If-Match` carries the unquoted value. */
function normalizeRevision(value: unknown): string | null {
  if (typeof value !== 'string') {
    return null;
  }
  const unquoted =
    value.length >= 2 && value.startsWith('"') && value.endsWith('"') ? value.slice(1, -1) : value;
  return REVISION.test(unquoted) ? unquoted : null;
}

/** Opaque ids are fixed-width and never derived from a host path. */
export function isValidSnapshotId(value: unknown): value is SnapshotId {
  return typeof value === 'string' && SNAPSHOT_ID.test(value);
}

function parsePluginMetadata(value: unknown): SnapshotRecord['pluginMetadata'] | undefined {
  if (value === null) {
    return null;
  }
  const fields = new Set(['name', 'version', 'descriptor-summary']);
  if (!isRecord(value) || !hasOnlyFields(value, fields)) {
    return undefined;
  }
  const metadata: {
    name?: string;
    version?: string;
    'descriptor-summary'?: string;
  } = {};
  if (value.name !== undefined) {
    if (!boundedText(value.name, MAX_METADATA_NAME_LENGTH) || value.name.includes('\n')) {
      return undefined;
    }
    metadata.name = value.name;
  }
  if (value.version !== undefined) {
    if (!boundedText(value.version, MAX_METADATA_VERSION_LENGTH) || value.version.includes('\n')) {
      return undefined;
    }
    metadata.version = value.version;
  }
  if (value['descriptor-summary'] !== undefined) {
    const summary = value['descriptor-summary'];
    if (!boundedText(summary, MAX_DESCRIPTOR_SUMMARY_LENGTH)) {
      return undefined;
    }
    metadata['descriptor-summary'] = summary;
  }
  return metadata;
}

function parseSnapshotRecord(value: unknown, requestedPath: string | null): SnapshotRecord | null {
  const fields = new Set([
    'id',
    'capture',
    'path',
    'kind',
    'hash',
    'size',
    'mode',
    'createdAt',
    'actor',
    'reason',
    'deploymentId',
    'parent',
    'pluginMetadata',
  ]);
  if (!isRecord(value) || !hasOnlyFields(value, fields)) {
    return null;
  }
  if (
    !isValidSnapshotId(value.id) ||
    !boundedText(value.capture, MAX_CAPTURE_LENGTH) ||
    value.capture.length === 0 ||
    typeof value.path !== 'string' ||
    value.path.length > MAX_PATH_LENGTH ||
    !isValidRelativePath(value.path) ||
    (requestedPath !== null && value.path !== requestedPath) ||
    typeof value.kind !== 'string' ||
    !KINDS.has(value.kind) ||
    (value.hash !== null && (typeof value.hash !== 'string' || !REVISION.test(value.hash))) ||
    !boundedInteger(value.size, Number.MAX_SAFE_INTEGER) ||
    (value.mode !== null && (typeof value.mode !== 'string' || !FILE_MODE.test(value.mode))) ||
    !boundedUtcInstant(value.createdAt) ||
    !boundedText(value.actor, MAX_ACTOR_LENGTH) ||
    value.actor.length === 0 ||
    typeof value.reason !== 'string' ||
    !REASONS.has(value.reason) ||
    (value.deploymentId !== null && !boundedText(value.deploymentId, MAX_DEPLOYMENT_LENGTH)) ||
    (value.parent !== null && !isValidSnapshotId(value.parent))
  ) {
    return null;
  }
  const pluginMetadata = parsePluginMetadata(value.pluginMetadata);
  if (pluginMetadata === undefined) {
    return null;
  }
  return {
    id: value.id,
    capture: value.capture,
    path: value.path,
    kind: value.kind as SnapshotRecord['kind'],
    hash: value.hash as string | null,
    size: value.size,
    mode: value.mode as string | null,
    createdAt: value.createdAt,
    actor: value.actor,
    reason: value.reason as SnapshotRecord['reason'],
    deploymentId: value.deploymentId as string | null,
    parent: value.parent as string | null,
    pluginMetadata,
  };
}

function parseSnapshotList(value: unknown, path: string): SnapshotList | null {
  const fields = new Set(['path', 'items', 'nextCursor', 'total']);
  if (!isRecord(value) || !hasOnlyFields(value, fields)) {
    return null;
  }
  if (
    value.path !== path ||
    !Array.isArray(value.items) ||
    value.items.length > MAX_HISTORY_ITEMS ||
    (value.nextCursor !== null && !boundedText(value.nextCursor, MAX_CURSOR_LENGTH)) ||
    (value.total !== undefined && !boundedInteger(value.total, Number.MAX_SAFE_INTEGER))
  ) {
    return null;
  }
  const items: SnapshotRecord[] = [];
  for (const item of value.items) {
    const record = parseSnapshotRecord(item, path);
    if (record === null) {
      return null;
    }
    items.push(record);
  }
  return {
    path,
    items,
    nextCursor: value.nextCursor as string | null,
    ...(value.total === undefined ? {} : { total: value.total as number }),
  };
}

function parseContentInfo(value: unknown): DiffContentInfo | null {
  const fields = new Set(['size', 'sha256']);
  if (
    !isRecord(value) ||
    !hasOnlyFields(value, fields) ||
    !boundedInteger(value.size, Number.MAX_SAFE_INTEGER) ||
    typeof value.sha256 !== 'string' ||
    !REVISION.test(value.sha256)
  ) {
    return null;
  }
  return { size: value.size, sha256: value.sha256 };
}

function parseLineChange(value: unknown, budget: TextBudget): DiffLineChange | null {
  const fields = new Set(['kind', 'oldLine', 'newLine', 'text', 'ending']);
  if (
    !isRecord(value) ||
    !hasOnlyFields(value, fields) ||
    typeof value.kind !== 'string' ||
    !LINE_KINDS.has(value.kind) ||
    !boundedLine(value.oldLine) ||
    !boundedLine(value.newLine) ||
    !boundedText(value.text, MAX_LINE_TEXT_LENGTH, budget) ||
    typeof value.ending !== 'string' ||
    !ENDINGS.has(value.ending)
  ) {
    return null;
  }
  return {
    kind: value.kind as DiffLineChange['kind'],
    oldLine: value.oldLine as number | null,
    newLine: value.newLine as number | null,
    text: value.text,
    ending: value.ending as DiffLineChange['ending'],
  };
}

function parseLineHunk(value: unknown, budget: TextBudget): DiffLineHunk | null {
  const fields = new Set(['oldStart', 'oldLines', 'newStart', 'newLines', 'lines']);
  if (
    !isRecord(value) ||
    !hasOnlyFields(value, fields) ||
    !boundedInteger(value.oldStart, MAX_LINE_NUMBER) ||
    !boundedInteger(value.oldLines, MAX_LINE_NUMBER) ||
    !boundedInteger(value.newStart, MAX_LINE_NUMBER) ||
    !boundedInteger(value.newLines, MAX_LINE_NUMBER) ||
    !Array.isArray(value.lines) ||
    value.lines.length > MAX_HUNK_LINES
  ) {
    return null;
  }
  const lines: DiffLineChange[] = [];
  for (const line of value.lines) {
    const parsed = parseLineChange(line, budget);
    if (parsed === null) {
      return null;
    }
    lines.push(parsed);
  }
  return {
    oldStart: value.oldStart,
    oldLines: value.oldLines,
    newStart: value.newStart,
    newLines: value.newLines,
    lines,
  };
}

function parseWordSegment(value: unknown, budget: TextBudget): DiffWordSegment | null {
  const fields = new Set(['kind', 'text']);
  if (
    !isRecord(value) ||
    !hasOnlyFields(value, fields) ||
    typeof value.kind !== 'string' ||
    !SEGMENT_KINDS.has(value.kind) ||
    !boundedText(value.text, MAX_LINE_TEXT_LENGTH, budget)
  ) {
    return null;
  }
  return { kind: value.kind as DiffWordSegment['kind'], text: value.text };
}

function parseWordDiff(value: unknown, budget: TextBudget): DiffWordDiff | null {
  const fields = new Set(['oldLine', 'newLine', 'oldSegments', 'newSegments']);
  if (
    !isRecord(value) ||
    !hasOnlyFields(value, fields) ||
    !boundedInteger(value.oldLine, MAX_LINE_NUMBER) ||
    !boundedInteger(value.newLine, MAX_LINE_NUMBER) ||
    !Array.isArray(value.oldSegments) ||
    value.oldSegments.length > MAX_WORD_SEGMENTS ||
    !Array.isArray(value.newSegments) ||
    value.newSegments.length > MAX_WORD_SEGMENTS
  ) {
    return null;
  }
  const oldSegments: DiffWordSegment[] = [];
  const newSegments: DiffWordSegment[] = [];
  for (const segment of value.oldSegments) {
    const parsed = parseWordSegment(segment, budget);
    if (parsed === null) {
      return null;
    }
    oldSegments.push(parsed);
  }
  for (const segment of value.newSegments) {
    const parsed = parseWordSegment(segment, budget);
    if (parsed === null) {
      return null;
    }
    newSegments.push(parsed);
  }
  return {
    oldLine: value.oldLine,
    newLine: value.newLine,
    oldSegments,
    newSegments,
  };
}

function parseOrder(value: unknown, budget: TextBudget): readonly string[] | null | undefined {
  if (value === null) {
    return null;
  }
  if (!Array.isArray(value) || value.length > MAX_ORDER_ITEMS) {
    return undefined;
  }
  const result: string[] = [];
  for (const item of value) {
    if (!boundedText(item, MAX_SEMANTIC_PATH_LENGTH, budget)) {
      return undefined;
    }
    result.push(item);
  }
  return result;
}

function parseSemanticChange(value: unknown, budget: TextBudget): DiffSemanticChange | null {
  const fields = new Set([
    'kind',
    'path',
    'before',
    'beforeType',
    'after',
    'afterType',
    'from',
    'to',
    'value',
    'valueType',
    'beforeOrder',
    'afterOrder',
  ]);
  if (
    !isRecord(value) ||
    !hasOnlyFields(value, fields) ||
    typeof value.kind !== 'string' ||
    !SEMANTIC_KINDS.has(value.kind) ||
    !boundedNullableText(value.path, MAX_SEMANTIC_PATH_LENGTH, budget) ||
    !boundedNullableText(value.before, MAX_SEMANTIC_SCALAR_LENGTH, budget) ||
    !boundedNullableText(value.beforeType, MAX_SEMANTIC_TYPE_LENGTH, budget) ||
    !boundedNullableText(value.after, MAX_SEMANTIC_SCALAR_LENGTH, budget) ||
    !boundedNullableText(value.afterType, MAX_SEMANTIC_TYPE_LENGTH, budget) ||
    !boundedNullableText(value.from, MAX_SEMANTIC_PATH_LENGTH, budget) ||
    !boundedNullableText(value.to, MAX_SEMANTIC_PATH_LENGTH, budget) ||
    !boundedNullableText(value.value, MAX_SEMANTIC_SCALAR_LENGTH, budget) ||
    !boundedNullableText(value.valueType, MAX_SEMANTIC_TYPE_LENGTH, budget)
  ) {
    return null;
  }
  const beforeOrder = parseOrder(value.beforeOrder, budget);
  const afterOrder = parseOrder(value.afterOrder, budget);
  if (beforeOrder === undefined || afterOrder === undefined) {
    return null;
  }
  return {
    kind: value.kind as DiffSemanticChange['kind'],
    path: value.path as string | null,
    before: value.before as string | null,
    beforeType: value.beforeType as string | null,
    after: value.after as string | null,
    afterType: value.afterType as string | null,
    from: value.from as string | null,
    to: value.to as string | null,
    value: value.value as string | null,
    valueType: value.valueType as string | null,
    beforeOrder,
    afterOrder,
  };
}

function parseDependencyChange(value: unknown, budget: TextBudget): DiffJarDependencyChange | null {
  const fields = new Set(['name', 'kind', 'scope']);
  if (
    !isRecord(value) ||
    !hasOnlyFields(value, fields) ||
    !boundedText(value.name, MAX_SEMANTIC_PATH_LENGTH, budget) ||
    typeof value.kind !== 'string' ||
    !DEPENDENCY_KINDS.has(value.kind) ||
    !boundedText(value.scope, MAX_SEMANTIC_TYPE_LENGTH, budget)
  ) {
    return null;
  }
  return {
    name: value.name,
    kind: value.kind as DiffJarDependencyChange['kind'],
    scope: value.scope,
  };
}

function parseJarDescriptor(value: unknown, budget: TextBudget): DiffJarDescriptor | null {
  const fields = new Set(['name', 'status', 'fieldChanges', 'dependencyChanges']);
  if (
    !isRecord(value) ||
    !hasOnlyFields(value, fields) ||
    !boundedText(value.name, MAX_METADATA_NAME_LENGTH, budget) ||
    !boundedText(value.status, MAX_SEMANTIC_TYPE_LENGTH, budget) ||
    !Array.isArray(value.fieldChanges) ||
    value.fieldChanges.length > MAX_FIELD_CHANGES ||
    !Array.isArray(value.dependencyChanges) ||
    value.dependencyChanges.length > MAX_DEPENDENCY_CHANGES
  ) {
    return null;
  }
  const fieldChanges: DiffSemanticChange[] = [];
  const dependencyChanges: DiffJarDependencyChange[] = [];
  for (const change of value.fieldChanges) {
    const parsed = parseSemanticChange(change, budget);
    if (parsed === null) {
      return null;
    }
    fieldChanges.push(parsed);
  }
  for (const change of value.dependencyChanges) {
    const parsed = parseDependencyChange(change, budget);
    if (parsed === null) {
      return null;
    }
    dependencyChanges.push(parsed);
  }
  return {
    name: value.name,
    status: value.status,
    fieldChanges,
    dependencyChanges,
  };
}

function parseStringList(value: unknown, maxItems: number, budget: TextBudget): string[] | null {
  if (!Array.isArray(value) || value.length > maxItems) {
    return null;
  }
  const result: string[] = [];
  for (const item of value) {
    if (!boundedText(item, MAX_SEMANTIC_PATH_LENGTH, budget)) {
      return null;
    }
    result.push(item);
  }
  return result;
}

function parseJarMetadata(value: unknown, budget: TextBudget): DiffJarMetadata | null | undefined {
  if (value === null) {
    return null;
  }
  const fields = new Set([
    'hashChanged',
    'sizeDelta',
    'entriesAdded',
    'entriesRemoved',
    'descriptors',
  ]);
  if (
    !isRecord(value) ||
    !hasOnlyFields(value, fields) ||
    typeof value.hashChanged !== 'boolean' ||
    !boundedSignedInteger(value.sizeDelta)
  ) {
    return undefined;
  }
  const entriesAdded = parseStringList(value.entriesAdded, MAX_JAR_ENTRIES, budget);
  const entriesRemoved = parseStringList(value.entriesRemoved, MAX_JAR_ENTRIES, budget);
  if (
    entriesAdded === null ||
    entriesRemoved === null ||
    !Array.isArray(value.descriptors) ||
    value.descriptors.length > MAX_JAR_DESCRIPTORS
  ) {
    return undefined;
  }
  const descriptors: DiffJarDescriptor[] = [];
  for (const descriptor of value.descriptors) {
    const parsed = parseJarDescriptor(descriptor, budget);
    if (parsed === null) {
      return undefined;
    }
    descriptors.push(parsed);
  }
  return {
    hashChanged: value.hashChanged,
    sizeDelta: value.sizeDelta,
    entriesAdded,
    entriesRemoved,
    descriptors,
  };
}

function parseSnapshotDiff(value: unknown, a: SnapshotId, b: SnapshotId): SnapshotDiff | null {
  const fields = new Set([
    'a',
    'b',
    'status',
    'strategy',
    'before',
    'after',
    'notes',
    'lineHunks',
    'wordDiffs',
    'semanticChanges',
    'jarMetadata',
  ]);
  if (!isRecord(value) || !hasOnlyFields(value, fields)) {
    return null;
  }
  if (
    value.a !== a ||
    value.b !== b ||
    typeof value.status !== 'string' ||
    !STATUSES.has(value.status) ||
    typeof value.strategy !== 'string' ||
    !STRATEGIES.has(value.strategy) ||
    !Array.isArray(value.notes) ||
    value.notes.length > 64 ||
    !Array.isArray(value.lineHunks) ||
    value.lineHunks.length > MAX_HUNKS ||
    !Array.isArray(value.wordDiffs) ||
    value.wordDiffs.length > MAX_WORD_DIFFS ||
    !Array.isArray(value.semanticChanges) ||
    value.semanticChanges.length > MAX_SEMANTIC_CHANGES
  ) {
    return null;
  }
  const budget: TextBudget = { remaining: MAX_DIFF_TEXT_BYTES };
  const before = parseContentInfo(value.before);
  const after = parseContentInfo(value.after);
  if (before === null || after === null) {
    return null;
  }
  const notes: string[] = [];
  for (const note of value.notes) {
    if (!boundedText(note, MAX_NOTE_LENGTH, budget)) {
      return null;
    }
    notes.push(note);
  }
  const lineHunks: DiffLineHunk[] = [];
  for (const hunk of value.lineHunks) {
    const parsed = parseLineHunk(hunk, budget);
    if (parsed === null) {
      return null;
    }
    lineHunks.push(parsed);
  }
  const wordDiffs: DiffWordDiff[] = [];
  for (const diff of value.wordDiffs) {
    const parsed = parseWordDiff(diff, budget);
    if (parsed === null) {
      return null;
    }
    wordDiffs.push(parsed);
  }
  const semanticChanges: DiffSemanticChange[] = [];
  for (const change of value.semanticChanges) {
    const parsed = parseSemanticChange(change, budget);
    if (parsed === null) {
      return null;
    }
    semanticChanges.push(parsed);
  }
  const jarMetadata = parseJarMetadata(value.jarMetadata, budget);
  if (jarMetadata === undefined || budget.remaining < 0) {
    return null;
  }
  return {
    a,
    b,
    status: value.status as SnapshotDiff['status'],
    strategy: value.strategy as SnapshotDiff['strategy'],
    before,
    after,
    notes,
    lineHunks,
    wordDiffs,
    semanticChanges,
    jarMetadata,
  };
}

function parseRestoreResult(value: unknown, id: SnapshotId): RestoreResult | null {
  const fields = new Set(['restoredSnapshotId', 'preRestoreSnapshotId']);
  if (
    !isRecord(value) ||
    !hasOnlyFields(value, fields) ||
    value.restoredSnapshotId !== id ||
    !isValidSnapshotId(value.preRestoreSnapshotId)
  ) {
    return null;
  }
  return {
    restoredSnapshotId: id,
    preRestoreSnapshotId: value.preRestoreSnapshotId,
  };
}

/** Lists one path's immutable snapshot metadata, newest page first. */
export async function listSnapshotsPage(
  token: string,
  path: string,
  options: {
    readonly cursor?: string;
    readonly limit?: number;
    readonly signal?: AbortSignal;
  } = {},
): Promise<SnapshotList> {
  if (
    !isValidRelativePath(path) ||
    path.length > MAX_PATH_LENGTH ||
    (options.cursor !== undefined &&
      (options.cursor.length === 0 || options.cursor.length > MAX_CURSOR_LENGTH)) ||
    (options.limit !== undefined &&
      (!Number.isSafeInteger(options.limit) ||
        options.limit < 1 ||
        options.limit > MAX_HISTORY_ITEMS))
  ) {
    throw new ApiRequestError('invalid-response');
  }
  const params: Readonly<Record<string, ApiParameterValue>> = {
    path,
    limit: options.limit ?? SNAPSHOT_PAGE_LIMIT,
    ...(options.cursor === undefined ? {} : { cursor: options.cursor }),
  };
  const response = await apiClient.request<SnapshotList>('listSnapshots', {
    token,
    params,
    signal: options.signal,
    validator: (value): value is SnapshotList => parseSnapshotList(value, path) !== null,
  });
  const parsed = parseSnapshotList(response.data, path);
  if (parsed === null) {
    throw new ApiRequestError('invalid-response', {
      status: response.status,
      requestId: response.requestId,
    });
  }
  return parsed;
}

/** Reads one immutable snapshot record with strict metadata bounds. */
export async function getSnapshotRecord(
  token: string,
  id: SnapshotId,
  signal?: AbortSignal,
): Promise<SnapshotRecord> {
  if (!isValidSnapshotId(id)) {
    throw new ApiRequestError('invalid-response');
  }
  const response = await apiClient.request<SnapshotRecord>('getSnapshot', {
    token,
    params: { id },
    signal,
    validator: (value): value is SnapshotRecord => parseSnapshotRecord(value, null) !== null,
  });
  const parsed = parseSnapshotRecord(response.data, null);
  if (parsed === null || parsed.id !== id) {
    throw new ApiRequestError('invalid-response', {
      status: response.status,
      requestId: response.requestId,
    });
  }
  return parsed;
}

/** Compares any two immutable ids through the bounded server diff engine. */
export async function diffSnapshotIds(
  token: string,
  a: SnapshotId,
  b: SnapshotId,
  options: { readonly mode?: DiffMode; readonly signal?: AbortSignal } = {},
): Promise<SnapshotDiff> {
  if (
    !isValidSnapshotId(a) ||
    !isValidSnapshotId(b) ||
    (options.mode !== undefined && !DIFF_MODES.includes(options.mode))
  ) {
    throw new ApiRequestError('invalid-response');
  }
  const response = await apiClient.request<SnapshotDiff>('diffSnapshots', {
    token,
    params: { a, b, ...(options.mode === undefined ? {} : { mode: options.mode }) },
    signal: options.signal,
    validator: (value): value is SnapshotDiff => parseSnapshotDiff(value, a, b) !== null,
  });
  const parsed = parseSnapshotDiff(response.data, a, b);
  if (parsed === null) {
    throw new ApiRequestError('invalid-response', {
      status: response.status,
      requestId: response.requestId,
    });
  }
  return parsed;
}

/**
 * Finds the live file entry revision from bounded file listing pages without downloading bytes.
 * A missing path yields `null`; an unreadable parent or an unproven absence fails closed.
 */
export async function readLiveRevision(
  token: string,
  path: string,
  signal?: AbortSignal,
): Promise<string | null> {
  if (!isValidRelativePath(path) || path === ROOT_PATH) {
    throw new ApiRequestError('invalid-response');
  }
  let cursor: string | undefined;
  let listed: FileList;
  for (let page = 0; page < MAX_REVISION_PAGES; page += 1) {
    try {
      listed = await listFilesPage(token, parentPath(path), {
        depth: 1,
        limit: SNAPSHOT_PAGE_LIMIT,
        ...(cursor === undefined ? {} : { cursor }),
        ...(signal === undefined ? {} : { signal }),
      });
    } catch (error) {
      if (error instanceof ApiRequestError && error.status === 404) {
        return null;
      }
      throw error;
    }
    const match: FileEntry | undefined = listed.items.find((entry) => entry.path === path);
    if (match !== undefined) {
      const revision = normalizeRevision(match.revision);
      if (match.kind !== 'file' || revision === null) {
        throw new ApiRequestError('invalid-response');
      }
      return revision;
    }
    if (listed.nextCursor === null) {
      return null;
    }
    cursor = listed.nextCursor;
  }
  throw new ApiRequestError('invalid-response');
}

/** Restores one immutable id to its recorded path with the live revision precondition. */
export async function restoreSnapshotId(
  token: string,
  id: SnapshotId,
  options: { readonly ifMatch?: string; readonly signal?: AbortSignal } = {},
): Promise<RestoreResult> {
  if (
    !isValidSnapshotId(id) ||
    (options.ifMatch !== undefined && !REVISION.test(options.ifMatch))
  ) {
    throw new ApiRequestError('invalid-response');
  }
  const response = await apiClient.request<RestoreResult>('restoreSnapshot', {
    token,
    params: { id },
    ...(options.ifMatch === undefined ? {} : { ifMatch: options.ifMatch }),
    signal: options.signal,
    validator: (value): value is RestoreResult => parseRestoreResult(value, id) !== null,
  });
  const parsed = parseRestoreResult(response.data, id);
  if (parsed === null) {
    throw new ApiRequestError('invalid-response', {
      status: response.status,
      requestId: response.requestId,
    });
  }
  return parsed;
}
