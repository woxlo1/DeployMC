/**
 * Strict, bounded content boundary for the text editor.
 *
 * Every path is checked with the same sandbox-relative validator as the file explorer. Content is
 * read as raw bytes, decoded as strict UTF-8, and bounded before it reaches React state. Writes send
 * UTF-8 bytes with the revision returned by the read as `If-Match`; the server remains authoritative
 * for validation and concurrency.
 */
import { ApiRequestError, apiClient } from './client';
import { isValidRelativePath, type FileEntry } from './files';

export const MAX_EDITOR_BYTES = 2 * 1024 * 1024;
export const MAX_EDITOR_CODE_POINTS = 1_000_000;
export const MAX_EDITOR_LINES = 50_000;
export const MAX_EDITOR_FINDINGS = 200;

const MAX_CODE_LENGTH = 128;
const MAX_DETAIL_LENGTH = 512;
const MAX_POINTER_LENGTH = 512;
const MAX_PARAMETERS = 8;
const MAX_PARAMETER_LENGTH = 128;
const REVISION = /^sha256:[0-9a-f]{64}$/;
const CODE = /^[a-z][a-z0-9]*(?:\.[a-z0-9-]+)+$/;
const UTC_INSTANT = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d+)?Z$/;
const FORMATS = ['yaml', 'json', 'toml', 'properties', null] as const;

export type EditorFormat = (typeof FORMATS)[number];

export interface EditorFile {
  readonly path: string;
  readonly text: string;
  readonly revision: string;
  readonly etag: string;
  readonly size: number;
}

export interface EditorFinding {
  readonly severity: 'ERROR' | 'WARNING';
  readonly code: string;
  readonly pointer: string;
  readonly line: number;
  readonly column: number;
  readonly offset: number;
  readonly detail: string;
  readonly parameters: readonly string[];
}

export interface ValidationReport {
  readonly path: string;
  readonly matched: boolean;
  readonly format: EditorFormat;
  readonly valid: boolean;
  readonly findings: readonly EditorFinding[];
}

export interface EditorWriteResult {
  readonly entry: FileEntry;
  readonly validation: ValidationReport | null;
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function hasOnlyFields(value: Record<string, unknown>, allowed: ReadonlySet<string>): boolean {
  return Object.keys(value).every((key) => allowed.has(key));
}

function boundedText(value: unknown, max: number): value is string {
  return typeof value === 'string' && value.length <= max;
}

function boundedInteger(value: unknown, max: number): value is number {
  return typeof value === 'number' && Number.isSafeInteger(value) && value >= 0 && value <= max;
}

function checkTextBounds(text: string): void {
  let codePoints = 0;
  for (let index = 0; index < text.length; index += 1) {
    const codePoint = text.codePointAt(index) ?? 0;
    if (codePoint > 0xffff) {
      index += 1;
    }
    codePoints += 1;
    if (codePoints > MAX_EDITOR_CODE_POINTS) {
      throw new ApiRequestError('invalid-response');
    }
  }
  let lines = 1;
  for (let index = 0; index < text.length; index += 1) {
    if (text.charCodeAt(index) === 0x0a) {
      lines += 1;
      if (lines > MAX_EDITOR_LINES) {
        throw new ApiRequestError('invalid-response');
      }
    }
  }
}

function parseFinding(value: unknown): EditorFinding | null {
  const fields = new Set([
    'severity',
    'code',
    'pointer',
    'detail',
    'line',
    'column',
    'offset',
    'parameters',
  ]);
  if (!isRecord(value) || !hasOnlyFields(value, fields)) {
    return null;
  }
  if (
    (value.severity !== 'ERROR' && value.severity !== 'WARNING') ||
    !boundedText(value.code, MAX_CODE_LENGTH) ||
    !CODE.test(value.code) ||
    !boundedText(value.pointer, MAX_POINTER_LENGTH) ||
    (value.pointer !== '' && !value.pointer.startsWith('/')) ||
    !boundedText(value.detail, MAX_DETAIL_LENGTH) ||
    !boundedInteger(value.line, MAX_EDITOR_LINES) ||
    !boundedInteger(value.column, MAX_EDITOR_CODE_POINTS) ||
    !boundedInteger(value.offset, MAX_EDITOR_CODE_POINTS)
  ) {
    return null;
  }
  let parameters: readonly string[] = [];
  if (value.parameters !== undefined) {
    if (
      !Array.isArray(value.parameters) ||
      value.parameters.length > MAX_PARAMETERS ||
      !value.parameters.every(
        (item) => boundedText(item, MAX_PARAMETER_LENGTH) && !item.includes('\n'),
      )
    ) {
      return null;
    }
    parameters = value.parameters as readonly string[];
  }
  return {
    severity: value.severity,
    code: value.code,
    pointer: value.pointer,
    line: value.line,
    column: value.column,
    offset: value.offset,
    detail: value.detail,
    parameters,
  };
}

function parseValidation(value: unknown, path: string): ValidationReport | null {
  const fields = new Set(['path', 'matched', 'format', 'valid', 'issues']);
  if (!isRecord(value) || !hasOnlyFields(value, fields)) {
    return null;
  }
  if (
    value.path !== path ||
    typeof value.matched !== 'boolean' ||
    typeof value.valid !== 'boolean' ||
    !FORMATS.includes(value.format as EditorFormat) ||
    !Array.isArray(value.issues) ||
    value.issues.length > MAX_EDITOR_FINDINGS
  ) {
    return null;
  }
  const findings: EditorFinding[] = [];
  for (const issue of value.issues) {
    const finding = parseFinding(issue);
    if (finding === null) {
      return null;
    }
    findings.push(finding);
  }
  return {
    path,
    matched: value.matched,
    format: value.format as EditorFormat,
    valid: value.valid,
    findings,
  };
}

function parseFileEntry(value: unknown, path: string): FileEntry | null {
  const fields = new Set(['path', 'kind', 'size', 'revision', 'lastModified']);
  if (!isRecord(value) || !hasOnlyFields(value, fields)) {
    return null;
  }
  if (
    value.path !== path ||
    value.kind !== 'file' ||
    !boundedInteger(value.size, MAX_EDITOR_BYTES * 4) ||
    typeof value.revision !== 'string' ||
    !REVISION.test(value.revision) ||
    typeof value.lastModified !== 'string' ||
    !UTC_INSTANT.test(value.lastModified) ||
    !Number.isFinite(Date.parse(value.lastModified))
  ) {
    return null;
  }
  return {
    path,
    kind: 'file',
    size: value.size,
    revision: value.revision,
    lastModified: value.lastModified,
  };
}

function parseWriteResult(value: unknown, path: string): EditorWriteResult | null {
  const fields = new Set(['entry', 'validation']);
  if (!isRecord(value) || !hasOnlyFields(value, fields)) {
    return null;
  }
  const entry = parseFileEntry(value.entry, path);
  if (entry === null) {
    return null;
  }
  if (value.validation === null) {
    return { entry, validation: null };
  }
  const validation = parseValidation(value.validation, path);
  return validation === null ? null : { entry, validation };
}

function revisionFromEtag(etag: string | null): string | null {
  if (etag === null) {
    return null;
  }
  const revision = etag.replace(/^W\//, '').replace(/^"|"$/g, '');
  return REVISION.test(revision) ? revision : null;
}

/** Reads a bounded UTF-8 text file and returns the full-file revision used for the next write. */
export async function readTextFile(
  token: string,
  path: string,
  signal?: AbortSignal,
): Promise<EditorFile> {
  if (!isValidRelativePath(path)) {
    throw new ApiRequestError('invalid-response');
  }
  const response = await apiClient.request('readFileContent', {
    token,
    params: { path },
    signal,
    responseFormat: 'arrayBuffer',
  });
  if (response.bytes === null || response.notModified || response.etag === null) {
    throw new ApiRequestError('invalid-response', {
      status: response.status,
      requestId: response.requestId,
    });
  }
  if (response.bytes.byteLength > MAX_EDITOR_BYTES) {
    throw new ApiRequestError('invalid-response', {
      status: response.status,
      requestId: response.requestId,
    });
  }
  const revision = revisionFromEtag(response.etag);
  if (revision === null) {
    throw new ApiRequestError('invalid-response', {
      status: response.status,
      requestId: response.requestId,
    });
  }
  let text: string;
  try {
    text = new TextDecoder('utf-8', { fatal: true }).decode(response.bytes);
  } catch {
    throw new ApiRequestError('invalid-response', {
      status: response.status,
      requestId: response.requestId,
    });
  }
  checkTextBounds(text);
  return {
    path,
    text,
    revision,
    etag: response.etag,
    size: response.bytes.byteLength,
  };
}

/** Asks the server to validate unsaved content. The response never writes a file. */
export async function validateContent(
  token: string,
  path: string,
  text: string,
  signal?: AbortSignal,
): Promise<ValidationReport> {
  if (!isValidRelativePath(path)) {
    throw new ApiRequestError('invalid-response');
  }
  checkTextBounds(text);
  const response = await apiClient.request<ValidationReport>('validateFileContent', {
    token,
    body: JSON.stringify({ path, content: text }),
    contentType: 'application/json',
    signal,
    validator: (value): value is ValidationReport => parseValidation(value, path) !== null,
  });
  const parsed = parseValidation(response.data, path);
  if (parsed === null) {
    throw new ApiRequestError('invalid-response', {
      status: response.status,
      requestId: response.requestId,
    });
  }
  return parsed;
}

/** Writes UTF-8 bytes with the revision from the read, keeping concurrency checks on the server. */
export async function writeTextFile(
  token: string,
  path: string,
  text: string,
  revision: string,
  signal?: AbortSignal,
): Promise<EditorWriteResult> {
  if (!isValidRelativePath(path) || !REVISION.test(revision)) {
    throw new ApiRequestError('invalid-response');
  }
  checkTextBounds(text);
  const bytes = new TextEncoder().encode(text).buffer;
  if (bytes.byteLength > MAX_EDITOR_BYTES) {
    throw new ApiRequestError('invalid-response');
  }
  const response = await apiClient.request<EditorWriteResult>('writeFileContent', {
    token,
    params: { path },
    body: bytes,
    contentType: 'application/octet-stream',
    ifMatch: revision,
    signal,
    validator: (value): value is EditorWriteResult => parseWriteResult(value, path) !== null,
  });
  const parsed = parseWriteResult(response.data, path);
  if (parsed === null || revisionFromEtag(response.etag) !== parsed.entry.revision) {
    throw new ApiRequestError('invalid-response', {
      status: response.status,
      requestId: response.requestId,
    });
  }
  return parsed;
}
