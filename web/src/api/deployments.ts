/**
 * Strict, bounded access to the generated deployment REST operations and the
 * `deployment.state` event payload.
 *
 * Deployment records can expose sandbox-relative paths, snapshot ids, and verification
 * evidence. The UI validates every id, digest, and timestamp locally, accepts response fields
 * only through bounded parsers, and never derives a host path. No response is treated as
 * success until the caller inspects the returned record state or validation verdict.
 */
import { ApiRequestError, apiClient, type ApiParameterValue } from './client';
import type {
  DeploymentArtifactValidation,
  DeploymentBundleValidation,
  DeploymentJarChecks,
  DeploymentJarDescriptor,
  DeploymentJarFinding,
  DeploymentJarValidation,
  DeploymentList,
  DeploymentManifestItem,
  DeploymentRecord,
  DeploymentRollbackAck,
  DeploymentSafeStateAck,
  DeploymentState,
  DeploymentVerificationCheck,
} from './generated';
import { ROOT_PATH, isValidRelativePath } from './files';

/** Matches `JarValidationLimits.defaults().maxBytes()`. */
export const MAX_ARTIFACT_BYTES = 67_108_864;
/** Matches `BundleLimits.MAX_MANIFEST_BYTES`. */
export const MAX_BUNDLE_BYTES = 1_048_576;
export const MAX_DEPLOYMENTS = 1_000;
/** Matches the deployment list maximum in `openapi.yaml`. */
export const DEPLOYMENT_PAGE_LIMIT = 500;
const MAX_CURSOR_LENGTH = 512;
export const MAX_MANIFEST_ITEMS = 1_000;
export const MAX_HISTORY_ENTRIES = 500;
export const MAX_FINDINGS = 200;
export const MAX_FILENAME_LENGTH = 256;

/** Host defaults mirrored from `RollbackPolicy` for the intent preview only. */
export const DEFAULT_ROLLBACK_ATTEMPTS = 2;
export const DEFAULT_RESTART_ATTEMPTS = 2;
export const MAX_ROLLBACK_ATTEMPTS = 10;
export const MAX_RESTART_ATTEMPTS = 10;

export const DEPLOYMENT_STATES = [
  'CREATED',
  'UPLOADING',
  'VALIDATING',
  'REJECTED',
  'STAGED',
  'AWAITING_APPROVAL',
  'APPROVED',
  'SNAPSHOTTING',
  'APPLYING',
  'RESTART_PENDING',
  'RESTARTING',
  'VERIFYING',
  'SUCCEEDED',
  'FAILED',
  'ROLLING_BACK',
  'ROLLED_BACK',
  'ROLLBACK_FAILED',
  'CANCELLED',
  'SAFE_STATE',
] as const;

/** States that accept the `requester-cancel` trigger in `TransitionTable`. */
export const LEGAL_CANCEL_STATES = [
  'CREATED',
  'UPLOADING',
  'VALIDATING',
  'STAGED',
  'AWAITING_APPROVAL',
] as const;

/** States that accept a rollback attempt, before the target-writes guard. */
export const ROLLBACK_STATES = ['FAILED', 'ROLLING_BACK'] as const;

export const RESTART_MODES = ['none', 'shutdown-only', 'spigot-restart-script'] as const;
export type RestartModeName = (typeof RESTART_MODES)[number];

export const ROLLBACK_STATUSES = [
  'RESTORING',
  'RESTORED',
  'RESTARTING',
  'RESTART_PENDING',
  'VERIFYING',
  'ROLLED_BACK',
  'ROLLBACK_FAILED',
  'SAFE_STATE',
  'UNKNOWN',
] as const;

const SOURCES: ReadonlySet<string> = new Set(['ui', 'api', 'cli', 'action', 'system']);
const STATES: ReadonlySet<string> = new Set(DEPLOYMENT_STATES);
const CHECK_RESULTS: ReadonlySet<string> = new Set([
  'PASSED',
  'FAILED',
  'TIMEOUT',
  'NOT_RUN',
  'NOT_IMPLEMENTED',
  'UNKNOWN',
]);
const RECOVERY_PLANS: ReadonlySet<string> = new Set([
  'KEEP',
  'REPORT',
  'FAIL',
  'VERIFY_SNAPSHOTS',
  'VERIFY_OPERATIONS',
  'RESUME_FORWARD',
  'RESUME_COUNTDOWN',
  'VERIFY',
  'ROLLBACK',
  'RESUME_ROLLBACK',
  'SAFE',
]);
const BUNDLE_OPERATION_KINDS: ReadonlySet<string> = new Set([
  'CREATE_FILE',
  'REPLACE_FILE',
  'UPDATE_FOLDER_PLUGIN',
  'DELETE_FILE',
]);
const JAR_FAMILIES: ReadonlySet<string> = new Set(['BUKKIT', 'PAPER', 'BUNGEE', 'VELOCITY']);
const FINDING_SEVERITIES: ReadonlySet<string> = new Set(['ERROR', 'WARNING', 'INFO']);

const DEPLOYMENT_ID = /^dep-[0-9a-f]{32}$/;
const LOWER_HEX_64 = /^[0-9a-f]{64}$/;
const IDEMPOTENCY_KEY = /^[A-Za-z0-9._:-]{1,128}$/;
const MANIFEST_KIND = /^[a-z][a-z0-9-]*$/;
const REASON_CODE = /^deploy\.[a-z0-9-]{1,120}$/;
const SNAPSHOT_ID = /^(?:snap_[0-9a-z]{26}|[0-9a-f]{64})$/;
const UTC_INSTANT = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d+)?Z$/;

const RECORD_FIELDS: ReadonlySet<string> = new Set([
  'schemaVersion',
  'id',
  'idempotencyKey',
  'idempotencyFingerprint',
  'requester',
  'source',
  'state',
  'createdAt',
  'updatedAt',
  'manifest',
  'validationReportRef',
  'snapshots',
  'approval',
  'restart',
  'history',
  'verification',
  'rollback',
  'targetWritesOccurred',
  'recovery',
]);

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function hasExactFields(value: Record<string, unknown>, allowed: ReadonlySet<string>): boolean {
  const keys = Object.keys(value);
  return keys.length === allowed.size && keys.every((key) => allowed.has(key));
}

function hasOnlyFields(value: Record<string, unknown>, allowed: ReadonlySet<string>): boolean {
  return Object.keys(value).every((key) => allowed.has(key));
}

function hasControlCharacter(value: string): boolean {
  for (let index = 0; index < value.length; index += 1) {
    const code = value.charCodeAt(index);
    if ((code < 0x20 && code !== 0x09) || code === 0x7f) {
      return true;
    }
  }
  return false;
}

function boundedText(value: unknown, maximum: number, minimum = 1): value is string {
  return (
    typeof value === 'string' &&
    value.length >= minimum &&
    value.length <= maximum &&
    !hasControlCharacter(value)
  );
}

function boundedInteger(value: unknown, minimum: number, maximum: number): value is number {
  return (
    Number.isSafeInteger(value) && (value as number) >= minimum && (value as number) <= maximum
  );
}

function boundedInstant(value: unknown): value is string {
  return (
    typeof value === 'string' &&
    value.length <= 64 &&
    UTC_INSTANT.test(value) &&
    Number.isFinite(Date.parse(value))
  );
}

function boundedArray(value: unknown, minimum: number, maximum: number): value is unknown[] {
  return Array.isArray(value) && value.length >= minimum && value.length <= maximum;
}

function boundedStringArray(value: unknown, maximum: number): value is string[] {
  if (!Array.isArray(value) || value.length > maximum) {
    return false;
  }
  return value.every((entry) => boundedText(entry, 256));
}

export function isValidDeploymentId(value: unknown): value is string {
  return typeof value === 'string' && DEPLOYMENT_ID.test(value);
}

function isValidManifestPath(value: unknown): value is string {
  return (
    typeof value === 'string' &&
    value !== ROOT_PATH &&
    isValidRelativePath(value) &&
    value.length <= 4096
  );
}

function parseManifestItem(value: unknown): DeploymentManifestItem | null {
  if (
    !isRecord(value) ||
    !hasExactFields(value, new Set(['path', 'kind', 'artifactId', 'expectedSha256', 'idempotent']))
  ) {
    return null;
  }
  if (
    !isValidManifestPath(value.path) ||
    typeof value.kind !== 'string' ||
    !MANIFEST_KIND.test(value.kind) ||
    !boundedText(value.artifactId, 256) ||
    typeof value.expectedSha256 !== 'string' ||
    !LOWER_HEX_64.test(value.expectedSha256) ||
    typeof value.idempotent !== 'boolean'
  ) {
    return null;
  }
  return {
    path: value.path,
    kind: value.kind,
    artifactId: value.artifactId,
    expectedSha256: value.expectedSha256,
    idempotent: value.idempotent,
  };
}

function parseHistoryEntry(value: unknown): DeploymentRecord['history'][number] | null {
  if (
    !isRecord(value) ||
    !hasExactFields(value, new Set(['state', 'at', 'actor', 'reasonCode', 'attempts']))
  ) {
    return null;
  }
  if (
    typeof value.state !== 'string' ||
    !STATES.has(value.state) ||
    !boundedInstant(value.at) ||
    !boundedText(value.actor, 256) ||
    typeof value.reasonCode !== 'string' ||
    !REASON_CODE.test(value.reasonCode) ||
    !boundedInteger(value.attempts, 0, Number.MAX_SAFE_INTEGER)
  ) {
    return null;
  }
  return {
    state: value.state as DeploymentState,
    at: value.at,
    actor: value.actor,
    reasonCode: value.reasonCode,
    attempts: value.attempts,
  };
}

function parseApproval(value: unknown): DeploymentRecord['approval'] | undefined {
  if (value === null) {
    return null;
  }
  if (
    !isRecord(value) ||
    !hasExactFields(value, new Set(['actor', 'role', 'at'])) ||
    !boundedText(value.actor, 256) ||
    !boundedText(value.role, 128) ||
    !boundedInstant(value.at)
  ) {
    return undefined;
  }
  return { actor: value.actor, role: value.role, at: value.at };
}

function parseRestart(value: unknown): DeploymentRecord['restart'] | undefined {
  if (value === null) {
    return null;
  }
  if (
    !isRecord(value) ||
    !hasExactFields(value, new Set(['mode', 'requestedAt', 'operatorRequested'])) ||
    typeof value.mode !== 'string' ||
    !(RESTART_MODES as readonly string[]).includes(value.mode) ||
    !boundedInstant(value.requestedAt) ||
    typeof value.operatorRequested !== 'boolean'
  ) {
    return undefined;
  }
  return {
    mode: value.mode as RestartModeName,
    requestedAt: value.requestedAt,
    operatorRequested: value.operatorRequested,
  };
}

function parseVerification(value: unknown): DeploymentRecord['verification'] | undefined {
  if (value === null) {
    return null;
  }
  const fields = new Set(['timeoutSeconds', 'checks']);
  if (
    !isRecord(value) ||
    !hasExactFields(value, fields) ||
    !boundedInteger(value.timeoutSeconds, 0, 1800) ||
    !boundedArray(value.checks, 0, 100)
  ) {
    return undefined;
  }
  const checks: DeploymentVerificationCheck[] = [];
  for (const entry of value.checks) {
    if (
      !isRecord(entry) ||
      !hasOnlyFields(entry, new Set(['name', 'result', 'messageKey', 'code'])) ||
      !boundedText(entry.name, 128) ||
      typeof entry.result !== 'string' ||
      !CHECK_RESULTS.has(entry.result) ||
      (entry.messageKey !== undefined && !boundedText(entry.messageKey, 128)) ||
      (entry.code !== undefined && !boundedText(entry.code, 128))
    ) {
      return undefined;
    }
    checks.push({
      name: entry.name,
      result: entry.result as DeploymentVerificationCheck['result'],
      ...(entry.messageKey === undefined ? {} : { messageKey: entry.messageKey }),
      ...(entry.code === undefined ? {} : { code: entry.code }),
    });
  }
  return { timeoutSeconds: value.timeoutSeconds, checks };
}

function parseRollbackState(value: unknown): DeploymentRecord['rollback'] | undefined {
  if (value === null) {
    return null;
  }
  if (
    !isRecord(value) ||
    !hasExactFields(value, new Set(['snapshotIds', 'attempts', 'result'])) ||
    !Array.isArray(value.snapshotIds) ||
    value.snapshotIds.length > 1_000 ||
    !value.snapshotIds.every((id) => typeof id === 'string' && SNAPSHOT_ID.test(id)) ||
    !boundedInteger(value.attempts, 0, MAX_ROLLBACK_ATTEMPTS) ||
    (value.result !== null && !boundedText(value.result, 128))
  ) {
    return undefined;
  }
  return {
    snapshotIds: value.snapshotIds as string[],
    attempts: value.attempts,
    result: value.result as string | null,
  };
}

function parseRecovery(value: unknown): DeploymentRecord['recovery'] | undefined {
  if (value === null) {
    return null;
  }
  if (
    !isRecord(value) ||
    !hasExactFields(value, new Set(['plan', 'evaluatedAt'])) ||
    typeof value.plan !== 'string' ||
    !RECOVERY_PLANS.has(value.plan) ||
    !boundedInstant(value.evaluatedAt)
  ) {
    return undefined;
  }
  return { plan: value.plan, evaluatedAt: value.evaluatedAt };
}

function parseSnapshots(value: unknown): Record<string, string> | null {
  if (!isRecord(value) || Object.keys(value).length > 1_000) {
    return null;
  }
  const snapshots: Record<string, string> = {};
  for (const [path, id] of Object.entries(value)) {
    if (
      !isValidManifestPath(path) ||
      typeof id !== 'string' ||
      (id !== 'absent' && !SNAPSHOT_ID.test(id))
    ) {
      return null;
    }
    snapshots[path] = id;
  }
  return snapshots;
}

/** Parses one bounded deployment record; unknown or missing fields fail closed. */
export function parseDeploymentRecord(value: unknown): DeploymentRecord | null {
  if (!isRecord(value) || !hasExactFields(value, RECORD_FIELDS) || value.schemaVersion !== 1) {
    return null;
  }
  if (
    !isValidDeploymentId(value.id) ||
    typeof value.idempotencyKey !== 'string' ||
    !IDEMPOTENCY_KEY.test(value.idempotencyKey) ||
    typeof value.idempotencyFingerprint !== 'string' ||
    !LOWER_HEX_64.test(value.idempotencyFingerprint) ||
    !boundedText(value.requester, 256) ||
    typeof value.source !== 'string' ||
    !SOURCES.has(value.source) ||
    typeof value.state !== 'string' ||
    !STATES.has(value.state) ||
    !boundedInstant(value.createdAt) ||
    !boundedInstant(value.updatedAt) ||
    !boundedArray(value.manifest, 1, MAX_MANIFEST_ITEMS) ||
    (value.validationReportRef !== null && !boundedText(value.validationReportRef, 1_024)) ||
    typeof value.targetWritesOccurred !== 'boolean'
  ) {
    return null;
  }
  const manifest: DeploymentManifestItem[] = [];
  for (const item of value.manifest) {
    const parsed = parseManifestItem(item);
    if (parsed === null) {
      return null;
    }
    manifest.push(parsed);
  }
  const snapshots = parseSnapshots(value.snapshots);
  const approval = parseApproval(value.approval);
  const restart = parseRestart(value.restart);
  const verification = parseVerification(value.verification);
  const rollback = parseRollbackState(value.rollback);
  const recovery = parseRecovery(value.recovery);
  if (
    snapshots === null ||
    approval === undefined ||
    restart === undefined ||
    verification === undefined ||
    rollback === undefined ||
    recovery === undefined ||
    !boundedArray(value.history, 1, MAX_HISTORY_ENTRIES)
  ) {
    return null;
  }
  const history: DeploymentRecord['history'][number][] = [];
  for (const entry of value.history) {
    const parsed = parseHistoryEntry(entry);
    if (parsed === null) {
      return null;
    }
    history.push(parsed);
  }
  if (history[0]?.state !== 'CREATED' || history[0].reasonCode !== 'deploy.created') {
    return null;
  }
  return {
    schemaVersion: 1,
    id: value.id,
    idempotencyKey: value.idempotencyKey,
    idempotencyFingerprint: value.idempotencyFingerprint,
    requester: value.requester,
    source: value.source as DeploymentRecord['source'],
    state: value.state as DeploymentState,
    createdAt: value.createdAt,
    updatedAt: value.updatedAt,
    manifest,
    validationReportRef: value.validationReportRef as string | null,
    snapshots,
    approval,
    restart,
    history,
    verification,
    rollback,
    targetWritesOccurred: value.targetWritesOccurred,
    recovery,
  };
}

/** Parses `DeploymentList`; a single malformed record rejects the whole page. */
export function parseDeploymentList(value: unknown): DeploymentList | null {
  if (
    !isRecord(value) ||
    !hasOnlyFields(value, new Set(['items', 'nextCursor'])) ||
    !boundedArray(value.items, 0, MAX_DEPLOYMENTS)
  ) {
    return null;
  }
  if (
    value.nextCursor !== undefined &&
    value.nextCursor !== null &&
    !boundedText(value.nextCursor, MAX_CURSOR_LENGTH)
  ) {
    return null;
  }
  const items: DeploymentRecord[] = [];
  for (const item of value.items) {
    const parsed = parseDeploymentRecord(item);
    if (parsed === null) {
      return null;
    }
    items.push(parsed);
  }
  return value.nextCursor === undefined
    ? { items }
    : { items, nextCursor: value.nextCursor as string | null };
}

/** Parses `DeploymentRollbackAck`; `UNKNOWN` is reported as-is and never as success. */
export function parseRollbackAck(value: unknown): DeploymentRollbackAck | null {
  if (
    !isRecord(value) ||
    !hasExactFields(value, new Set(['status'])) ||
    typeof value.status !== 'string' ||
    !(ROLLBACK_STATUSES as readonly string[]).includes(value.status)
  ) {
    return null;
  }
  return { status: value.status as DeploymentRollbackAck['status'] };
}

/** Parses `DeploymentSafeStateAck`; acknowledgment must be explicitly true. */
export function parseSafeStateAck(value: unknown): DeploymentSafeStateAck | null {
  if (
    !isRecord(value) ||
    !hasExactFields(value, new Set(['acknowledged', 'acknowledgmentId'])) ||
    value.acknowledged !== true ||
    !boundedText(value.acknowledgmentId, 256)
  ) {
    return null;
  }
  return { acknowledged: true, acknowledgmentId: value.acknowledgmentId };
}

function parseJarChecks(value: unknown): DeploymentJarChecks | null {
  const fields = new Set([
    'zip',
    'descriptor',
    'platform',
    'apiVersion',
    'version',
    'dependencies',
    'hash',
    'signature',
  ]);
  if (!isRecord(value) || !hasExactFields(value, fields)) {
    return null;
  }
  for (const key of fields) {
    if (typeof value[key] !== 'boolean') {
      return null;
    }
  }
  return value as unknown as DeploymentJarChecks;
}

function parseJarDescriptor(value: unknown): DeploymentJarDescriptor | null | undefined {
  if (value === null) {
    return null;
  }
  const fields = new Set([
    'family',
    'entryName',
    'name',
    'version',
    'main',
    'apiVersion',
    'load',
    'dependencies',
    'softDependencies',
    'loadBefore',
  ]);
  if (!isRecord(value) || !hasExactFields(value, fields)) {
    return undefined;
  }
  if (
    typeof value.family !== 'string' ||
    !JAR_FAMILIES.has(value.family) ||
    !boundedText(value.entryName, 256) ||
    !boundedText(value.name, 256) ||
    !boundedText(value.version, 256) ||
    !boundedText(value.main, 256) ||
    (value.apiVersion !== null && !boundedText(value.apiVersion, 64)) ||
    (value.load !== null && !boundedText(value.load, 64)) ||
    !boundedStringArray(value.dependencies, 64) ||
    !boundedStringArray(value.softDependencies, 64) ||
    !boundedStringArray(value.loadBefore, 64)
  ) {
    return undefined;
  }
  return {
    family: value.family as DeploymentJarDescriptor['family'],
    entryName: value.entryName,
    name: value.name,
    version: value.version,
    main: value.main,
    apiVersion: value.apiVersion as string | null,
    load: value.load as string | null,
    dependencies: value.dependencies,
    softDependencies: value.softDependencies,
    loadBefore: value.loadBefore,
  };
}

function parseJarFinding(value: unknown): DeploymentJarFinding | null {
  if (
    !isRecord(value) ||
    !hasExactFields(value, new Set(['severity', 'code', 'pointer', 'parameters'])) ||
    typeof value.severity !== 'string' ||
    !FINDING_SEVERITIES.has(value.severity) ||
    !boundedText(value.code, 128) ||
    !boundedText(value.pointer, 512) ||
    !boundedStringArray(value.parameters, 32)
  ) {
    return null;
  }
  return {
    severity: value.severity as DeploymentJarFinding['severity'],
    code: value.code,
    pointer: value.pointer,
    parameters: value.parameters,
  };
}

function parseJarValidation(value: unknown): DeploymentJarValidation | null {
  if (
    !isRecord(value) ||
    !hasExactFields(value, new Set(['checks', 'descriptor', 'findings'])) ||
    !boundedArray(value.findings, 0, MAX_FINDINGS)
  ) {
    return null;
  }
  const checks = parseJarChecks(value.checks);
  const descriptor = parseJarDescriptor(value.descriptor);
  if (checks === null || descriptor === undefined) {
    return null;
  }
  const findings: DeploymentJarFinding[] = [];
  for (const finding of value.findings) {
    const parsed = parseJarFinding(finding);
    if (parsed === null) {
      return null;
    }
    findings.push(parsed);
  }
  return { checks, descriptor, findings };
}

function parseBundleValidation(value: unknown): DeploymentBundleValidation | null {
  const fields = new Set([
    'version',
    'deploymentId',
    'createdAt',
    'operationCount',
    'operationKinds',
    'healthCheckCount',
  ]);
  if (
    !isRecord(value) ||
    !hasOnlyFields(value, fields) ||
    !boundedInteger(value.version, 1, Number.MAX_SAFE_INTEGER) ||
    !boundedText(value.deploymentId, 128) ||
    (value.createdAt !== undefined && !boundedInstant(value.createdAt)) ||
    !boundedInteger(value.operationCount, 0, 64) ||
    !boundedArray(value.operationKinds, 0, 64) ||
    !boundedInteger(value.healthCheckCount, 0, 16)
  ) {
    return null;
  }
  const operationKinds: DeploymentBundleValidation['operationKinds'][number][] = [];
  for (const kind of value.operationKinds) {
    if (typeof kind !== 'string' || !BUNDLE_OPERATION_KINDS.has(kind)) {
      return null;
    }
    operationKinds.push(kind as DeploymentBundleValidation['operationKinds'][number]);
  }
  return {
    version: value.version,
    deploymentId: value.deploymentId,
    ...(value.createdAt === undefined ? {} : { createdAt: value.createdAt }),
    operationCount: value.operationCount,
    operationKinds,
    healthCheckCount: value.healthCheckCount,
  };
}

/** Parses `DeploymentArtifactValidation`; matching kind evidence is required. */
export function parseArtifactValidation(value: unknown): DeploymentArtifactValidation | null {
  const fields = new Set([
    'kind',
    'filename',
    'sha256',
    'size',
    'verdict',
    'staticOnly',
    'jar',
    'bundle',
  ]);
  if (
    !isRecord(value) ||
    !hasExactFields(value, fields) ||
    (value.kind !== 'jar' && value.kind !== 'bundle') ||
    !boundedText(value.filename, MAX_FILENAME_LENGTH) ||
    typeof value.sha256 !== 'string' ||
    !LOWER_HEX_64.test(value.sha256) ||
    !boundedInteger(value.size, 0, MAX_ARTIFACT_BYTES) ||
    (value.verdict !== 'ALLOW' && value.verdict !== 'REJECT') ||
    typeof value.staticOnly !== 'boolean'
  ) {
    return null;
  }
  if (value.kind === 'jar') {
    if (value.bundle !== undefined && value.bundle !== null) {
      return null;
    }
    const jar = parseJarValidation(value.jar);
    if (jar === null) {
      return null;
    }
    return {
      kind: 'jar',
      filename: value.filename,
      sha256: value.sha256,
      size: value.size,
      verdict: value.verdict,
      staticOnly: value.staticOnly,
      jar,
      bundle: null,
    };
  }
  if (value.jar !== undefined && value.jar !== null) {
    return null;
  }
  const bundle = parseBundleValidation(value.bundle);
  if (bundle === null) {
    return null;
  }
  return {
    kind: 'bundle',
    filename: value.filename,
    sha256: value.sha256,
    size: value.size,
    verdict: value.verdict,
    staticOnly: value.staticOnly,
    jar: null,
    bundle,
  };
}

export interface DeploymentStateEvent {
  readonly deploymentId: string;
  readonly from: DeploymentState;
  readonly to: DeploymentState;
  readonly reasonCode: string;
  readonly at: string;
}

/** Parses the `deployment.state` event payload; unmapped states are rejected, not guessed. */
export function parseDeploymentStateEvent(
  value: unknown,
  timestamp: unknown,
): DeploymentStateEvent | null {
  if (
    !isRecord(value) ||
    !hasExactFields(value, new Set(['deploymentId', 'from', 'to', 'reasonCode'])) ||
    !isValidDeploymentId(value.deploymentId) ||
    typeof value.from !== 'string' ||
    !STATES.has(value.from) ||
    typeof value.to !== 'string' ||
    !STATES.has(value.to) ||
    typeof value.reasonCode !== 'string' ||
    !REASON_CODE.test(value.reasonCode) ||
    !boundedInstant(timestamp)
  ) {
    return null;
  }
  return {
    deploymentId: value.deploymentId,
    from: value.from as DeploymentState,
    to: value.to as DeploymentState,
    reasonCode: value.reasonCode,
    at: timestamp,
  };
}

/** True when the record accepts `requester-cancel` and no target write has occurred. */
export function canCancel(record: DeploymentRecord): boolean {
  return (
    !record.targetWritesOccurred &&
    (LEGAL_CANCEL_STATES as readonly string[]).includes(record.state)
  );
}

/** True when the record is a failed apply with target writes that can be rolled back. */
export function canRollback(record: DeploymentRecord): boolean {
  return (
    record.targetWritesOccurred && (ROLLBACK_STATES as readonly string[]).includes(record.state)
  );
}

/**
 * True only when the record is in SAFE_STATE and carries a non-UNKNOWN evidence digest.
 * The digest is the verification evidence reference the host persisted, never a guess.
 */
export function canAcknowledgeSafeState(record: DeploymentRecord): boolean {
  return (
    record.state === 'SAFE_STATE' &&
    record.validationReportRef !== null &&
    record.validationReportRef !== 'UNKNOWN'
  );
}

/** Builds the single-JAR manifest used by the UI; identifiers stay sandbox-relative. */
export function buildJarManifest(
  filename: string,
  sha256: string,
  path = `plugins/${filename}`,
): DeploymentManifestItem[] {
  return [
    {
      path,
      kind: 'jar',
      artifactId: sha256,
      expectedSha256: sha256,
      idempotent: false,
    },
  ];
}

export interface DeploymentCreateBody {
  readonly idempotencyKey: string;
  readonly idempotencyFingerprint: string;
  readonly source: 'ui';
  readonly manifest: readonly DeploymentManifestItem[];
}

function serializeCreateBody(body: DeploymentCreateBody): string {
  return JSON.stringify({
    idempotencyKey: body.idempotencyKey,
    idempotencyFingerprint: body.idempotencyFingerprint,
    source: body.source,
    manifest: body.manifest.map((item) => ({
      path: item.path,
      kind: item.kind,
      artifactId: item.artifactId,
      expectedSha256: item.expectedSha256,
      idempotent: item.idempotent,
    })),
  });
}

/** Lists bounded deployment records, following opaque cursors up to `MAX_DEPLOYMENTS`. */
export async function listDeployments(
  token: string,
  signal?: AbortSignal,
): Promise<DeploymentList> {
  const items: DeploymentRecord[] = [];
  let cursor: string | null = null;
  do {
    const params: Readonly<Record<string, ApiParameterValue>> =
      cursor === null ? { limit: DEPLOYMENT_PAGE_LIMIT } : { cursor, limit: DEPLOYMENT_PAGE_LIMIT };
    const response = await apiClient.request<DeploymentList>('listDeployments', {
      token,
      params,
      ...(signal === undefined ? {} : { signal }),
      validator: (value): value is DeploymentList => parseDeploymentList(value) !== null,
    });
    const parsed = parseDeploymentList(response.data);
    if (parsed === null) {
      throw new ApiRequestError('invalid-response', {
        status: response.status,
        requestId: response.requestId,
      });
    }
    for (const item of parsed.items) {
      if (items.length === MAX_DEPLOYMENTS) {
        return { items };
      }
      items.push(item);
    }
    const next = parsed.nextCursor ?? null;
    if (next !== null && next === cursor) {
      throw new ApiRequestError('invalid-response', {
        status: response.status,
        requestId: response.requestId,
      });
    }
    cursor = next;
  } while (cursor !== null && items.length < MAX_DEPLOYMENTS);
  return { items };
}

/** Reads one deployment record by its opaque id. */
export async function readDeployment(
  token: string,
  id: string,
  signal?: AbortSignal,
): Promise<DeploymentRecord> {
  if (!isValidDeploymentId(id)) {
    throw new ApiRequestError('invalid-response');
  }
  const response = await apiClient.request<DeploymentRecord>('readDeployment', {
    token,
    params: { id },
    ...(signal === undefined ? {} : { signal }),
    validator: (value): value is DeploymentRecord => parseDeploymentRecord(value) !== null,
  });
  const parsed = parseDeploymentRecord(response.data);
  if (parsed === null || parsed.id !== id) {
    throw new ApiRequestError('invalid-response', {
      status: response.status,
      requestId: response.requestId,
    });
  }
  return parsed;
}

/** Creates a deployment record; the server remains authoritative for every transition. */
export async function createDeployment(
  token: string,
  body: DeploymentCreateBody,
  signal?: AbortSignal,
): Promise<DeploymentRecord> {
  if (
    !IDEMPOTENCY_KEY.test(body.idempotencyKey) ||
    !LOWER_HEX_64.test(body.idempotencyFingerprint) ||
    body.manifest.length < 1 ||
    body.manifest.length > MAX_MANIFEST_ITEMS ||
    body.manifest.some((item) => parseManifestItem(item) === null)
  ) {
    throw new ApiRequestError('invalid-response');
  }
  const response = await apiClient.request<DeploymentRecord>('createDeployment', {
    token,
    body: serializeCreateBody(body),
    ...(signal === undefined ? {} : { signal }),
    validator: (value): value is DeploymentRecord => parseDeploymentRecord(value) !== null,
  });
  const parsed = parseDeploymentRecord(response.data);
  if (parsed === null) {
    throw new ApiRequestError('invalid-response', {
      status: response.status,
      requestId: response.requestId,
    });
  }
  return parsed;
}

/** Cancels a deployment through the legal `requester-cancel` transition. */
export async function cancelDeployment(
  token: string,
  id: string,
  signal?: AbortSignal,
): Promise<DeploymentRecord> {
  if (!isValidDeploymentId(id)) {
    throw new ApiRequestError('invalid-response');
  }
  const response = await apiClient.request<DeploymentRecord>('cancelDeployment', {
    token,
    params: { id },
    ...(signal === undefined ? {} : { signal }),
    validator: (value): value is DeploymentRecord => parseDeploymentRecord(value) !== null,
  });
  const parsed = parseDeploymentRecord(response.data);
  if (parsed === null || parsed.id !== id) {
    throw new ApiRequestError('invalid-response', {
      status: response.status,
      requestId: response.requestId,
    });
  }
  return parsed;
}

/** Requests rollback; the returned status is reported verbatim, including UNKNOWN. */
export async function rollbackDeployment(
  token: string,
  id: string,
  signal?: AbortSignal,
): Promise<DeploymentRollbackAck> {
  if (!isValidDeploymentId(id)) {
    throw new ApiRequestError('invalid-response');
  }
  const response = await apiClient.request<DeploymentRollbackAck>('rollbackDeployment', {
    token,
    params: { id },
    ...(signal === undefined ? {} : { signal }),
    validator: (value): value is DeploymentRollbackAck => parseRollbackAck(value) !== null,
  });
  const parsed = parseRollbackAck(response.data);
  if (parsed === null) {
    throw new ApiRequestError('invalid-response', {
      status: response.status,
      requestId: response.requestId,
    });
  }
  return parsed;
}

/** Acknowledges SAFE_STATE with the persisted evidence digest; never accepts UNKNOWN. */
export async function acknowledgeSafeState(
  token: string,
  id: string,
  evidenceDigest: string,
  signal?: AbortSignal,
): Promise<DeploymentSafeStateAck> {
  if (
    !isValidDeploymentId(id) ||
    !boundedText(evidenceDigest, 256) ||
    evidenceDigest === 'UNKNOWN'
  ) {
    throw new ApiRequestError('invalid-response');
  }
  const response = await apiClient.request<DeploymentSafeStateAck>('acknowledgeSafeState', {
    token,
    params: { id },
    body: JSON.stringify({
      reason: 'safe-state-acknowledged',
      scope: 'deployment',
      evidenceDigest,
    }),
    ...(signal === undefined ? {} : { signal }),
    validator: (value): value is DeploymentSafeStateAck => parseSafeStateAck(value) !== null,
  });
  const parsed = parseSafeStateAck(response.data);
  if (parsed === null) {
    throw new ApiRequestError('invalid-response', {
      status: response.status,
      requestId: response.requestId,
    });
  }
  return parsed;
}

/**
 * Validates one dropped artifact through the authenticated server boundary. JARs use the
 * `core.jar` metadata validator and bundle JSON uses `core.bundle`; the UI never executes the
 * artifact and never treats `REJECT` as a transport error.
 */
export async function validateDeploymentArtifact(
  token: string,
  filename: string,
  bytes: ArrayBuffer,
  signal?: AbortSignal,
): Promise<DeploymentArtifactValidation> {
  const lower = filename.toLowerCase();
  const isJar = lower.endsWith('.jar');
  const isBundle = lower.endsWith('.json');
  const limit = isJar ? MAX_ARTIFACT_BYTES : MAX_BUNDLE_BYTES;
  if (
    !boundedText(filename, MAX_FILENAME_LENGTH) ||
    (!isJar && !isBundle) ||
    bytes.byteLength > limit
  ) {
    throw new ApiRequestError('invalid-response');
  }
  const params: Readonly<Record<string, ApiParameterValue>> = { filename };
  const response = await apiClient.request<DeploymentArtifactValidation>(
    'validateDeploymentArtifact',
    {
      token,
      params,
      body: bytes,
      contentType: 'application/octet-stream',
      ...(signal === undefined ? {} : { signal }),
      validator: (value): value is DeploymentArtifactValidation =>
        parseArtifactValidation(value) !== null,
    },
  );
  const parsed = parseArtifactValidation(response.data);
  if (parsed === null || parsed.filename !== filename) {
    throw new ApiRequestError('invalid-response', {
      status: response.status,
      requestId: response.requestId,
    });
  }
  return parsed;
}
