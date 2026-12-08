import {
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
  type ChangeEvent,
  type DragEvent,
} from 'react';
import { ApiRequestError, type ApiFailureReason } from '../api/client';
import {
  DEFAULT_RESTART_ATTEMPTS,
  DEFAULT_ROLLBACK_ATTEMPTS,
  MAX_ARTIFACT_BYTES,
  MAX_BUNDLE_BYTES,
  MAX_RESTART_ATTEMPTS,
  MAX_ROLLBACK_ATTEMPTS,
  RESTART_MODES,
  acknowledgeSafeState,
  buildJarManifest,
  canAcknowledgeSafeState,
  canCancel,
  canRollback,
  cancelDeployment,
  createDeployment,
  listDeployments,
  MAX_HISTORY_ENTRIES,
  parseDeploymentStateEvent,
  readDeployment,
  rollbackDeployment,
  validateDeploymentArtifact,
  type DeploymentStateEvent,
  type RestartModeName,
} from '../api/deployments';
import type {
  DeploymentArtifactValidation,
  DeploymentJarChecks,
  DeploymentRecord,
  DeploymentRollbackAck,
} from '../api/generated';
import { createRequestId } from '../app/requestId';
import { AuthContext } from '../auth/store';
import {
  WebSocketClient,
  type EventEnvelope,
  type EventGap,
  type SocketFactory,
  type SocketState,
} from '../events/socket';
import { useModalFocus } from '../hooks/useModalFocus';
import type { Translator } from '../i18n';
import { DEPLOYMENT_KEYS } from '../i18n/keys';
import { ToastContext } from '../toast/context';

interface DeploymentPanelProps {
  readonly t: Translator;
  readonly socketFactory?: SocketFactory;
}

interface SelectedArtifact {
  readonly name: string;
  readonly bytes: ArrayBuffer;
}

interface ArtifactError {
  readonly key: string;
  readonly limit?: number;
}

const ERROR_KEYS: Readonly<Record<ApiFailureReason, string>> = {
  unauthorized: DEPLOYMENT_KEYS.errorUnauthorized,
  forbidden: DEPLOYMENT_KEYS.errorForbidden,
  conflict: DEPLOYMENT_KEYS.errorConflict,
  'precondition-required': DEPLOYMENT_KEYS.errorConflict,
  'rate-limited': DEPLOYMENT_KEYS.errorRateLimited,
  'server-error': DEPLOYMENT_KEYS.errorGeneric,
  'network-error': DEPLOYMENT_KEYS.errorNetwork,
  'invalid-response': DEPLOYMENT_KEYS.errorInvalidResponse,
  aborted: DEPLOYMENT_KEYS.errorAborted,
};

const RESTART_MODE_KEYS: Readonly<Record<RestartModeName, string>> = {
  none: DEPLOYMENT_KEYS.restartNone,
  'shutdown-only': DEPLOYMENT_KEYS.restartShutdownOnly,
  'spigot-restart-script': DEPLOYMENT_KEYS.restartSpigotScript,
};

const JAR_CHECKS: ReadonlyArray<readonly [keyof DeploymentJarChecks, string]> = [
  ['zip', DEPLOYMENT_KEYS.jarCheckZip],
  ['descriptor', DEPLOYMENT_KEYS.jarCheckDescriptor],
  ['platform', DEPLOYMENT_KEYS.jarCheckPlatform],
  ['apiVersion', DEPLOYMENT_KEYS.jarCheckApiVersion],
  ['version', DEPLOYMENT_KEYS.jarCheckVersion],
  ['dependencies', DEPLOYMENT_KEYS.jarCheckDependencies],
  ['hash', DEPLOYMENT_KEYS.jarCheckHash],
  ['signature', DEPLOYMENT_KEYS.jarCheckSignature],
];

const TIMELINE_STATUS_KEYS: Readonly<Record<SocketState, string>> = {
  idle: DEPLOYMENT_KEYS.timelinePending,
  connecting: DEPLOYMENT_KEYS.timelineStatusConnecting,
  connected: DEPLOYMENT_KEYS.timelineStatusConnected,
  backoff: DEPLOYMENT_KEYS.timelineStatusBackoff,
  fatal: DEPLOYMENT_KEYS.timelineStatusFatal,
};

function errorKey(error: unknown): string {
  if (error instanceof ApiRequestError) {
    if (error.status === 501 || error.problemCode === 'NOT_IMPLEMENTED') {
      return DEPLOYMENT_KEYS.errorNotImplemented;
    }
    return ERROR_KEYS[error.reason];
  }
  return DEPLOYMENT_KEYS.errorGeneric;
}

function readFileBytes(file: File): Promise<ArrayBuffer> {
  if (typeof file.arrayBuffer === 'function') {
    return file.arrayBuffer();
  }
  return new Promise<ArrayBuffer>((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error('file-read-failed'));
    reader.onload = () => {
      if (reader.result instanceof ArrayBuffer) {
        resolve(reader.result);
      } else {
        reject(new Error('file-read-failed'));
      }
    };
    reader.readAsArrayBuffer(file);
  });
}

function boundedAttempts(value: string, fallback: number, maximum: number): number {
  const parsed = Number.parseInt(value, 10);
  if (!Number.isSafeInteger(parsed) || parsed < 0) {
    return fallback;
  }
  return Math.min(parsed, maximum);
}

function matchesQuery(record: DeploymentRecord, query: string): boolean {
  const needle = query.trim().toLowerCase();
  if (needle.length === 0) {
    return true;
  }
  const fields = [
    record.id,
    record.state,
    record.source,
    record.requester,
    ...record.history.map((entry) => entry.reasonCode),
  ];
  return fields.some((field) => field.toLowerCase().includes(needle));
}

/** Server-authoritative deployment list, validation, create, and recovery actions. */
export function DeploymentPanel({ t, socketFactory }: DeploymentPanelProps) {
  const auth = useContext(AuthContext);
  const toast = useContext(ToastContext);
  const token = auth?.token ?? null;

  const [items, setItems] = useState<readonly DeploymentRecord[]>([]);
  const [listLoading, setListLoading] = useState(false);
  const [listError, setListError] = useState<string | null>(null);
  const [listNonce, setListNonce] = useState(0);

  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [detailError, setDetailError] = useState<string | null>(null);

  const [artifact, setArtifact] = useState<SelectedArtifact | null>(null);
  const [artifactError, setArtifactError] = useState<ArtifactError | null>(null);
  const [validation, setValidation] = useState<DeploymentArtifactValidation | null>(null);
  const [validating, setValidating] = useState(false);
  const [validationError, setValidationError] = useState<string | null>(null);

  const [restartMode, setRestartMode] = useState<RestartModeName>('none');
  const [rollbackAttempts, setRollbackAttempts] = useState(String(DEFAULT_ROLLBACK_ATTEMPTS));
  const [restartAttempts, setRestartAttempts] = useState(String(DEFAULT_RESTART_ATTEMPTS));

  const [createOpen, setCreateOpen] = useState(false);
  const [creating, setCreating] = useState(false);
  const [createError, setCreateError] = useState<string | null>(null);

  const [cancelOpen, setCancelOpen] = useState(false);
  const [cancelling, setCancelling] = useState(false);
  const [cancelError, setCancelError] = useState<string | null>(null);

  const [rollbackOpen, setRollbackOpen] = useState(false);
  const [rollingBack, setRollingBack] = useState(false);
  const [rollbackError, setRollbackError] = useState<string | null>(null);
  const [rollbackAck, setRollbackAck] = useState<DeploymentRollbackAck | null>(null);

  const [acknowledging, setAcknowledging] = useState(false);
  const [safeStateError, setSafeStateError] = useState<string | null>(null);
  const [safeStateAckId, setSafeStateAckId] = useState<string | null>(null);

  const [historyQuery, setHistoryQuery] = useState('');

  const clientRef = useRef<WebSocketClient | null>(null);
  const [socketState, setSocketState] = useState<SocketState>('idle');
  const [liveEvents, setLiveEvents] = useState<readonly DeploymentStateEvent[]>([]);
  const [lastGap, setLastGap] = useState<EventGap | null>(null);
  const [invalidEnvelope, setInvalidEnvelope] = useState(false);
  const [reconnectAttempt, setReconnectAttempt] = useState(0);
  const [reconnectDelayMs, setReconnectDelayMs] = useState(0);

  const createDialogRef = useRef<HTMLDivElement>(null);
  const createCancelRef = useRef<HTMLButtonElement>(null);
  const cancelDialogRef = useRef<HTMLDivElement>(null);
  const cancelDismissRef = useRef<HTMLButtonElement>(null);
  const rollbackDialogRef = useRef<HTMLDivElement>(null);
  const rollbackDismissRef = useRef<HTMLButtonElement>(null);

  const createKeyDown = useModalFocus(createDialogRef, {
    active: createOpen,
    onClose: () => setCreateOpen(false),
    initialFocusRef: createCancelRef,
  });
  const cancelKeyDown = useModalFocus(cancelDialogRef, {
    active: cancelOpen,
    onClose: () => setCancelOpen(false),
    initialFocusRef: cancelDismissRef,
  });
  const rollbackKeyDown = useModalFocus(rollbackDialogRef, {
    active: rollbackOpen,
    onClose: () => setRollbackOpen(false),
    initialFocusRef: rollbackDismissRef,
  });

  const selected = useMemo(
    () => items.find((record) => record.id === selectedId) ?? null,
    [items, selectedId],
  );

  const filtered = useMemo(
    () => items.filter((record) => matchesQuery(record, historyQuery)),
    [items, historyQuery],
  );

  const selectedLiveEvents = useMemo(
    () =>
      selected === null ? [] : liveEvents.filter((event) => event.deploymentId === selected.id),
    [liveEvents, selected],
  );

  useEffect(() => {
    if (token === null) {
      setItems([]);
      setSelectedId(null);
      setListError(null);
      setListLoading(false);
      return;
    }
    const controller = new AbortController();
    setListLoading(true);
    setListError(null);
    listDeployments(token, controller.signal)
      .then((list) => {
        if (controller.signal.aborted) return;
        setItems(list.items);
        setListLoading(false);
      })
      .catch((error: unknown) => {
        if (controller.signal.aborted) return;
        setListError(errorKey(error));
        setListLoading(false);
      });
    return () => controller.abort();
  }, [token, listNonce]);

  useEffect(() => {
    if (token === null || selectedId === null) {
      setDetailError(null);
      setDetailLoading(false);
      return;
    }
    const controller = new AbortController();
    setDetailLoading(true);
    setDetailError(null);
    readDeployment(token, selectedId, controller.signal)
      .then((record) => {
        if (controller.signal.aborted) return;
        setItems((current) => current.map((item) => (item.id === record.id ? record : item)));
        setDetailLoading(false);
      })
      .catch((error: unknown) => {
        if (controller.signal.aborted) return;
        setDetailError(errorKey(error));
        setDetailLoading(false);
      });
    return () => controller.abort();
  }, [token, selectedId]);

  useEffect(() => {
    if (artifact === null || token === null) {
      return;
    }
    const controller = new AbortController();
    setValidating(true);
    setValidation(null);
    setValidationError(null);
    validateDeploymentArtifact(token, artifact.name, artifact.bytes, controller.signal)
      .then((report) => {
        if (controller.signal.aborted) return;
        setValidation(report);
        setValidating(false);
      })
      .catch((error: unknown) => {
        if (controller.signal.aborted) return;
        setValidationError(errorKey(error));
        setValidating(false);
      });
    return () => controller.abort();
  }, [artifact, token]);

  const handleStateChange = useCallback((state: SocketState, attempt: number, delayMs: number) => {
    setSocketState(state);
    if (state === 'backoff') {
      setReconnectAttempt(attempt);
      setReconnectDelayMs(delayMs);
    }
  }, []);

  const handleEvent = useCallback((event: EventEnvelope) => {
    if (event.type !== 'deployment.state') {
      return;
    }
    const parsed = parseDeploymentStateEvent(event.payload, event.timestamp);
    if (parsed === null) {
      setInvalidEnvelope(true);
      return;
    }
    setLiveEvents((current) => {
      const last = current[current.length - 1];
      if (
        last !== undefined &&
        last.deploymentId === parsed.deploymentId &&
        last.to === parsed.to &&
        last.reasonCode === parsed.reasonCode &&
        last.at === parsed.at
      ) {
        return current;
      }
      const next = [...current, parsed];
      return next.length > MAX_HISTORY_ENTRIES
        ? next.slice(next.length - MAX_HISTORY_ENTRIES)
        : next;
    });
  }, []);

  const handleGap = useCallback((gap: EventGap) => {
    setLastGap(gap);
    setLiveEvents([]);
    setListNonce((value) => value + 1);
  }, []);

  const handleInvalidEnvelope = useCallback(() => {
    setInvalidEnvelope(true);
  }, []);

  useEffect(() => {
    if (token === null) {
      return;
    }
    if (socketFactory === undefined && typeof WebSocket === 'undefined') {
      return;
    }
    const client = new WebSocketClient({
      socketFactory,
      onStateChange: handleStateChange,
      onEvent: handleEvent,
      onGap: handleGap,
      onInvalidEnvelope: handleInvalidEnvelope,
    });
    clientRef.current = client;
    client.subscribe(['deployments']);
    client.connect();
    return () => {
      client.disconnect();
      if (clientRef.current === client) {
        clientRef.current = null;
      }
    };
  }, [token, socketFactory, handleStateChange, handleEvent, handleGap, handleInvalidEnvelope]);

  const acceptFile = useCallback((file: File | undefined) => {
    setArtifactError(null);
    setValidation(null);
    setValidationError(null);
    setCreateError(null);
    setSafeStateError(null);
    setSafeStateAckId(null);
    setRollbackAck(null);
    if (file === undefined) {
      return;
    }
    const lower = file.name.toLowerCase();
    const isJar = lower.endsWith('.jar');
    const isBundle = lower.endsWith('.json');
    if (!isJar && !isBundle) {
      setArtifact(null);
      setArtifactError({ key: DEPLOYMENT_KEYS.artifactUnsupported });
      return;
    }
    const limit = isJar ? MAX_ARTIFACT_BYTES : MAX_BUNDLE_BYTES;
    if (file.size > limit) {
      setArtifact(null);
      setArtifactError({ key: DEPLOYMENT_KEYS.artifactTooLarge, limit });
      return;
    }
    readFileBytes(file)
      .then((bytes) => {
        setArtifact({ name: file.name, bytes });
      })
      .catch(() => {
        setArtifact(null);
        setArtifactError({ key: DEPLOYMENT_KEYS.errorGeneric });
      });
  }, []);

  const onDrop = (event: DragEvent<HTMLDivElement>) => {
    event.preventDefault();
    acceptFile(event.dataTransfer.files.item(0) ?? undefined);
  };

  const onFileChange = (event: ChangeEvent<HTMLInputElement>) => {
    acceptFile(event.target.files?.[0] ?? undefined);
  };

  const canCreate =
    token !== null &&
    validation !== null &&
    validation.kind === 'jar' &&
    validation.verdict === 'ALLOW' &&
    !creating;

  const openCreate = () => {
    setCreateError(null);
    setCreateOpen(true);
  };

  const submitCreate = () => {
    if (token === null || validation === null || validation.kind !== 'jar') {
      return;
    }
    const sha256 = validation.sha256;
    const filename = validation.filename;
    setCreating(true);
    setCreateError(null);
    createDeployment(token, {
      idempotencyKey: createRequestId(),
      idempotencyFingerprint: sha256,
      source: 'ui',
      manifest: buildJarManifest(filename, sha256),
    })
      .then((record) => {
        setItems((current) => [record, ...current.filter((item) => item.id !== record.id)]);
        setSelectedId(record.id);
        setCreateOpen(false);
        setArtifact(null);
        setValidation(null);
        setCreating(false);
        toast?.show({
          messageKey: DEPLOYMENT_KEYS.createSuccess,
          values: { id: record.id },
          tone: 'success',
        });
      })
      .catch((error: unknown) => {
        setCreateError(errorKey(error));
        setCreating(false);
      });
  };

  const submitCancel = () => {
    if (token === null || selected === null) {
      return;
    }
    const id = selected.id;
    setCancelling(true);
    setCancelError(null);
    cancelDeployment(token, id)
      .then((record) => {
        setItems((current) => current.map((item) => (item.id === record.id ? record : item)));
        setCancelOpen(false);
        setCancelling(false);
      })
      .catch((error: unknown) => {
        setCancelError(errorKey(error));
        setCancelling(false);
      });
  };

  const submitRollback = () => {
    if (token === null || selected === null) {
      return;
    }
    const id = selected.id;
    setRollingBack(true);
    setRollbackError(null);
    setRollbackAck(null);
    rollbackDeployment(token, id)
      .then((ack) => {
        setRollbackAck(ack);
        setRollbackOpen(false);
        setRollingBack(false);
      })
      .catch((error: unknown) => {
        setRollbackError(errorKey(error));
        setRollingBack(false);
      });
  };

  const submitSafeStateAck = () => {
    if (token === null || selected === null || !canAcknowledgeSafeState(selected)) {
      return;
    }
    const evidence = selected.validationReportRef;
    if (evidence === null || evidence === 'UNKNOWN') {
      return;
    }
    setAcknowledging(true);
    setSafeStateError(null);
    acknowledgeSafeState(token, selected.id, evidence)
      .then((ack) => {
        setSafeStateAckId(ack.acknowledgmentId);
        setAcknowledging(false);
        toast?.show({
          messageKey: DEPLOYMENT_KEYS.safeStateAcked,
          values: { id: ack.acknowledgmentId },
          tone: 'success',
        });
      })
      .catch((error: unknown) => {
        setSafeStateError(errorKey(error));
        setAcknowledging(false);
      });
  };

  const manifestPath =
    validation !== null && validation.kind === 'jar' ? `plugins/${validation.filename}` : null;
  const jarReport =
    validation !== null && validation.kind === 'jar' ? (validation.jar ?? null) : null;
  const bundleReport =
    validation !== null && validation.kind === 'bundle' ? (validation.bundle ?? null) : null;
  const jarDescriptor = jarReport?.descriptor ?? null;

  const rollbackStatusKey = (status: DeploymentRollbackAck['status']): string =>
    status === 'UNKNOWN' ? DEPLOYMENT_KEYS.rollbackUnknown : DEPLOYMENT_KEYS.rollbackStatus;

  return (
    <section aria-label={t(DEPLOYMENT_KEYS.title)} className="deployment-panel">
      <header>
        <h2>{t(DEPLOYMENT_KEYS.title)}</h2>
        <button
          type="button"
          onClick={() => setListNonce((value) => value + 1)}
          disabled={token === null || listLoading}
        >
          {t(DEPLOYMENT_KEYS.refresh)}
        </button>
      </header>

      {token === null ? <p role="status">{t(DEPLOYMENT_KEYS.signInRequired)}</p> : null}
      {listLoading && items.length === 0 ? (
        <p role="status">{t(DEPLOYMENT_KEYS.loadingList)}</p>
      ) : null}
      {!listLoading && token !== null && items.length === 0 && listError === null ? (
        <p>{t(DEPLOYMENT_KEYS.emptyList)}</p>
      ) : null}
      {listError === null ? null : <p role="alert">{t(listError)}</p>}

      <div
        onDragOver={(event) => event.preventDefault()}
        onDrop={onDrop}
        className="deployment-dropzone"
        aria-label={t(DEPLOYMENT_KEYS.dropLabel)}
      >
        <label>
          {t(DEPLOYMENT_KEYS.dropLabel)}
          <input type="file" accept=".jar,.json" onChange={onFileChange} />
        </label>
        {artifact === null ? null : (
          <p>{t(DEPLOYMENT_KEYS.selectedArtifact, { name: artifact.name })}</p>
        )}
        {artifactError === null ? null : (
          <p role="alert">
            {t(
              artifactError.key,
              artifactError.limit === undefined ? undefined : { limit: artifactError.limit },
            )}
          </p>
        )}
        {validating ? <p role="status">{t(DEPLOYMENT_KEYS.validating)}</p> : null}
        {validationError === null ? null : <p role="alert">{t(validationError)}</p>}
      </div>

      <section aria-label={t(DEPLOYMENT_KEYS.validationTitle)}>
        <h3>{t(DEPLOYMENT_KEYS.validationTitle)}</h3>
        {validation === null ? (
          <p>{t(DEPLOYMENT_KEYS.validationEmpty)}</p>
        ) : (
          <>
            <p role="status">
              <strong>
                {t(
                  validation.verdict === 'ALLOW'
                    ? DEPLOYMENT_KEYS.verdictAllow
                    : DEPLOYMENT_KEYS.verdictReject,
                )}
              </strong>
            </p>
            <p>{t(DEPLOYMENT_KEYS.validationSha, { sha256: validation.sha256 })}</p>
            <p>{t(DEPLOYMENT_KEYS.validationSize, { size: validation.size })}</p>
            <p>{t(DEPLOYMENT_KEYS.validationStaticOnly)}</p>

            {jarReport !== null ? (
              <>
                <h4>{t(DEPLOYMENT_KEYS.jarChecksTitle)}</h4>
                <ul>
                  {JAR_CHECKS.map(([check, label]) => (
                    <li key={check}>
                      {t(label)}:{' '}
                      {t(
                        jarReport.checks[check]
                          ? DEPLOYMENT_KEYS.valueYes
                          : DEPLOYMENT_KEYS.valueNo,
                      )}
                    </li>
                  ))}
                </ul>
                {jarDescriptor === null ? null : (
                  <>
                    <h4>{t(DEPLOYMENT_KEYS.jarDescriptorTitle)}</h4>
                    <dl>
                      <dt>{t(DEPLOYMENT_KEYS.jarDescriptorFamily)}</dt>
                      <dd>{jarDescriptor.family}</dd>
                      <dt>{t(DEPLOYMENT_KEYS.jarDescriptorEntry)}</dt>
                      <dd>{jarDescriptor.entryName}</dd>
                      <dt>{t(DEPLOYMENT_KEYS.jarDescriptorName)}</dt>
                      <dd>{jarDescriptor.name}</dd>
                      <dt>{t(DEPLOYMENT_KEYS.jarDescriptorVersion)}</dt>
                      <dd>{jarDescriptor.version}</dd>
                      <dt>{t(DEPLOYMENT_KEYS.jarDescriptorMain)}</dt>
                      <dd>{jarDescriptor.main}</dd>
                      {jarDescriptor.apiVersion === null ? null : (
                        <>
                          <dt>{t(DEPLOYMENT_KEYS.jarDescriptorApiVersion)}</dt>
                          <dd>{jarDescriptor.apiVersion}</dd>
                        </>
                      )}
                      {jarDescriptor.load === null ? null : (
                        <>
                          <dt>{t(DEPLOYMENT_KEYS.jarDescriptorLoad)}</dt>
                          <dd>{jarDescriptor.load}</dd>
                        </>
                      )}
                    </dl>
                  </>
                )}
                <h4>{t(DEPLOYMENT_KEYS.jarFindingsTitle)}</h4>
                {jarReport.findings.length === 0 ? (
                  <p>{t(DEPLOYMENT_KEYS.jarNoFindings)}</p>
                ) : (
                  <ul>
                    {jarReport.findings.map((finding, index) => (
                      <li key={`${finding.code}-${index}`}>
                        {finding.severity} {finding.code} {finding.pointer}
                        {finding.parameters.length === 0
                          ? null
                          : ` (${finding.parameters.join(', ')})`}
                      </li>
                    ))}
                  </ul>
                )}
              </>
            ) : bundleReport !== null ? (
              <>
                <h4>{t(DEPLOYMENT_KEYS.bundleTitle)}</h4>
                <dl>
                  <dt>{t(DEPLOYMENT_KEYS.bundleVersion)}</dt>
                  <dd>{bundleReport.version}</dd>
                  <dt>{t(DEPLOYMENT_KEYS.bundleDeploymentId)}</dt>
                  <dd>{bundleReport.deploymentId}</dd>
                  <dt>{t(DEPLOYMENT_KEYS.bundleOperations)}</dt>
                  <dd>{bundleReport.operationCount}</dd>
                  <dt>{t(DEPLOYMENT_KEYS.bundleOperationKinds)}</dt>
                  <dd>{bundleReport.operationKinds.join(', ')}</dd>
                  <dt>{t(DEPLOYMENT_KEYS.bundleHealthChecks)}</dt>
                  <dd>{bundleReport.healthCheckCount}</dd>
                </dl>
                <p>{t(DEPLOYMENT_KEYS.bundleCreateUnsupported)}</p>
              </>
            ) : null}
          </>
        )}
      </section>

      <section aria-label={t(DEPLOYMENT_KEYS.planTitle)}>
        <h3>{t(DEPLOYMENT_KEYS.planTitle)}</h3>
        <p>{t(DEPLOYMENT_KEYS.planIntentNote)}</p>
        {validation === null ? null : (
          <p>
            {t(DEPLOYMENT_KEYS.planSize, {
              count: jarReport !== null ? 1 : (bundleReport?.operationCount ?? 0),
            })}
          </p>
        )}
        {manifestPath === null ? null : (
          <p>{t(DEPLOYMENT_KEYS.planManifestPath, { path: manifestPath })}</p>
        )}

        <fieldset>
          <legend>{t(DEPLOYMENT_KEYS.restartOptions)}</legend>
          {RESTART_MODES.map((mode) => (
            <label key={mode}>
              <input
                type="radio"
                name="deployment-restart-mode"
                value={mode}
                checked={restartMode === mode}
                onChange={() => setRestartMode(mode)}
              />
              {t(RESTART_MODE_KEYS[mode])}
            </label>
          ))}
        </fieldset>

        <label>
          {t(DEPLOYMENT_KEYS.planRollbackAttempts)}
          <input
            type="number"
            min={0}
            max={MAX_ROLLBACK_ATTEMPTS}
            value={rollbackAttempts}
            onChange={(event) => setRollbackAttempts(event.target.value)}
            onBlur={() =>
              setRollbackAttempts(
                String(
                  boundedAttempts(
                    rollbackAttempts,
                    DEFAULT_ROLLBACK_ATTEMPTS,
                    MAX_ROLLBACK_ATTEMPTS,
                  ),
                ),
              )
            }
          />
        </label>
        <label>
          {t(DEPLOYMENT_KEYS.planRestartAttempts)}
          <input
            type="number"
            min={0}
            max={MAX_RESTART_ATTEMPTS}
            value={restartAttempts}
            onChange={(event) => setRestartAttempts(event.target.value)}
            onBlur={() =>
              setRestartAttempts(
                String(
                  boundedAttempts(restartAttempts, DEFAULT_RESTART_ATTEMPTS, MAX_RESTART_ATTEMPTS),
                ),
              )
            }
          />
        </label>
        <p>{t(DEPLOYMENT_KEYS.planHostAuthoritative)}</p>

        <button type="button" onClick={openCreate} disabled={!canCreate}>
          {t(DEPLOYMENT_KEYS.confirmOpen)}
        </button>
        {creating ? <p role="status">{t(DEPLOYMENT_KEYS.createBusy)}</p> : null}
        {createError === null ? null : <p role="alert">{t(createError)}</p>}
      </section>

      {createOpen && validation !== null && validation.kind === 'jar' && manifestPath !== null ? (
        <div
          ref={createDialogRef}
          role="alertdialog"
          aria-modal="true"
          aria-labelledby="deployment-create-title"
          onKeyDown={createKeyDown}
          tabIndex={-1}
        >
          <h3 id="deployment-create-title">{t(DEPLOYMENT_KEYS.confirmTitle)}</h3>
          <p>
            {t(DEPLOYMENT_KEYS.confirmBody, {
              path: manifestPath,
              sha256: validation.sha256,
            })}
          </p>
          {createError === null ? null : <p role="alert">{t(createError)}</p>}
          <button type="button" onClick={submitCreate} disabled={creating}>
            {t(DEPLOYMENT_KEYS.confirmSubmit)}
          </button>
          <button ref={createCancelRef} type="button" onClick={() => setCreateOpen(false)}>
            {t(DEPLOYMENT_KEYS.confirmCancel)}
          </button>
        </div>
      ) : null}

      <section aria-label={t(DEPLOYMENT_KEYS.timelineTitle)}>
        <h3>{t(DEPLOYMENT_KEYS.timelineTitle)}</h3>
        <p data-socket-state={socketState} role="status">
          {socketState === 'backoff'
            ? t(DEPLOYMENT_KEYS.timelineStatusBackoff, {
                seconds: String(Math.max(1, Math.ceil(reconnectDelayMs / 1000))),
                attempt: String(Math.max(1, reconnectAttempt)),
              })
            : t(TIMELINE_STATUS_KEYS[socketState])}
        </p>
        {socketState === 'fatal' ? (
          <p role="alert">{t(DEPLOYMENT_KEYS.timelineStatusFatal)}</p>
        ) : null}
        {lastGap === null ? null : <p role="status">{t(DEPLOYMENT_KEYS.timelineGap)}</p>}
        {invalidEnvelope ? <p role="status">{t(DEPLOYMENT_KEYS.timelineInvalid)}</p> : null}
        {selected === null ? (
          <p>{t(DEPLOYMENT_KEYS.timelineEmpty)}</p>
        ) : selectedLiveEvents.length > 0 ? (
          <ol>
            {[...selectedLiveEvents].reverse().map((event, index) => (
              <li key={`${event.at}-${event.to}-${index}`}>
                {event.to} {event.reasonCode} ({event.at})
              </li>
            ))}
          </ol>
        ) : (
          <ol>
            {[...selected.history].reverse().map((entry, index) => (
              <li key={`${entry.at}-${index}`}>
                {entry.state} {entry.reasonCode} ({entry.actor}) {entry.at}
              </li>
            ))}
          </ol>
        )}
      </section>

      <section aria-label={t(DEPLOYMENT_KEYS.historyTitle)}>
        <h3>{t(DEPLOYMENT_KEYS.historyTitle)}</h3>
        <label>
          {t(DEPLOYMENT_KEYS.historySearch)}
          <input value={historyQuery} onChange={(event) => setHistoryQuery(event.target.value)} />
        </label>
        {items.length === 0 ? (
          <p>{t(DEPLOYMENT_KEYS.historyEmpty)}</p>
        ) : filtered.length === 0 ? (
          <p>{t(DEPLOYMENT_KEYS.historyNoMatches)}</p>
        ) : (
          <ul>
            {filtered.map((record) => (
              <li key={record.id}>
                <button
                  type="button"
                  aria-pressed={record.id === selectedId}
                  onClick={() => setSelectedId(record.id)}
                >
                  {record.id} {record.state} {record.requester}
                </button>
              </li>
            ))}
          </ul>
        )}
      </section>

      <section aria-label={t(DEPLOYMENT_KEYS.detailTitle)}>
        <h3>{t(DEPLOYMENT_KEYS.detailTitle)}</h3>
        {detailLoading ? <p role="status">{t(DEPLOYMENT_KEYS.loadingList)}</p> : null}
        {detailError === null ? null : <p role="alert">{t(detailError)}</p>}
        {selected === null ? (
          <p>{t(DEPLOYMENT_KEYS.detailEmpty)}</p>
        ) : (
          <>
            <dl>
              <dt>{t(DEPLOYMENT_KEYS.detailState)}</dt>
              <dd>{selected.state}</dd>
              <dt>{t(DEPLOYMENT_KEYS.detailSource)}</dt>
              <dd>{selected.source}</dd>
              <dt>{t(DEPLOYMENT_KEYS.detailRequester)}</dt>
              <dd>{selected.requester}</dd>
              <dt>{t(DEPLOYMENT_KEYS.detailTargetWrites)}</dt>
              <dd>
                {t(
                  selected.targetWritesOccurred
                    ? DEPLOYMENT_KEYS.detailWritesYes
                    : DEPLOYMENT_KEYS.detailWritesNo,
                )}
              </dd>
            </dl>

            <h4>{t(DEPLOYMENT_KEYS.detailManifest)}</h4>
            <ul>
              {selected.manifest.map((item) => (
                <li key={`${item.path}-${item.expectedSha256}`}>
                  {item.path} {item.kind} {item.expectedSha256}{' '}
                  {t(item.idempotent ? DEPLOYMENT_KEYS.valueYes : DEPLOYMENT_KEYS.valueNo)}
                </li>
              ))}
            </ul>

            <h4>{t(DEPLOYMENT_KEYS.detailHistory)}</h4>
            <ol>
              {selected.history.map((entry, index) => (
                <li key={`${entry.at}-${index}`}>
                  {entry.state} {entry.reasonCode} ({entry.actor}) {entry.at}
                </li>
              ))}
            </ol>

            <h4>{t(DEPLOYMENT_KEYS.detailVerification)}</h4>
            {selected.verification === null || selected.verification.checks.length === 0 ? (
              <p>{t(DEPLOYMENT_KEYS.detailVerificationEmpty)}</p>
            ) : (
              <ul>
                {selected.verification.checks.map((check, index) => (
                  <li key={`${check.name}-${index}`}>
                    {check.name}: {check.result}
                    {check.messageKey === undefined ? '' : ` ${check.messageKey}`}
                    {check.code === undefined ? '' : ` ${check.code}`}
                  </li>
                ))}
              </ul>
            )}

            <h4>{t(DEPLOYMENT_KEYS.detailRollback)}</h4>
            {selected.rollback === null ? (
              <p>{t(DEPLOYMENT_KEYS.detailEmpty)}</p>
            ) : (
              <p>
                {selected.rollback.snapshotIds.join(', ')} {selected.rollback.attempts}
                {selected.rollback.result === null ? '' : ` ${selected.rollback.result}`}
              </p>
            )}

            <h4>{t(DEPLOYMENT_KEYS.detailSnapshots)}</h4>
            {Object.keys(selected.snapshots).length === 0 ? (
              <p>{t(DEPLOYMENT_KEYS.detailSnapshotsEmpty)}</p>
            ) : (
              <ul>
                {Object.entries(selected.snapshots).map(([path, id]) => (
                  <li key={path}>
                    {path}: {id}
                  </li>
                ))}
              </ul>
            )}

            {selected.validationReportRef === null ? null : (
              <p>
                {t(DEPLOYMENT_KEYS.detailValidationRef, {
                  ref: selected.validationReportRef,
                })}
              </p>
            )}

            {rollbackAck === null ? null : (
              <p role="status">
                {t(rollbackStatusKey(rollbackAck.status), { status: rollbackAck.status })}
              </p>
            )}

            {canCancel(selected) ? (
              <button
                type="button"
                onClick={() => {
                  setCancelError(null);
                  setCancelOpen(true);
                }}
              >
                {t(DEPLOYMENT_KEYS.cancellation)}
              </button>
            ) : null}

            {canRollback(selected) ? (
              <button
                type="button"
                onClick={() => {
                  setRollbackError(null);
                  setRollbackOpen(true);
                }}
              >
                {t(DEPLOYMENT_KEYS.rollback)}
              </button>
            ) : null}

            {selected.state === 'SAFE_STATE' ? (
              <div>
                <h4>{t(DEPLOYMENT_KEYS.safeStateTitle)}</h4>
                <p>{t(DEPLOYMENT_KEYS.safeStateBody)}</p>
                {canAcknowledgeSafeState(selected) ? (
                  <p>
                    {t(DEPLOYMENT_KEYS.safeStateEvidence)}: {selected.validationReportRef}
                  </p>
                ) : (
                  <p>{t(DEPLOYMENT_KEYS.evidenceUnknown)}</p>
                )}
                <button
                  type="button"
                  onClick={submitSafeStateAck}
                  disabled={!canAcknowledgeSafeState(selected) || acknowledging}
                >
                  {t(DEPLOYMENT_KEYS.safeStateAcknowledge)}
                </button>
                {safeStateError === null ? null : <p role="alert">{t(safeStateError)}</p>}
                {safeStateAckId === null ? null : (
                  <p role="status">{t(DEPLOYMENT_KEYS.safeStateAcked, { id: safeStateAckId })}</p>
                )}
              </div>
            ) : null}
          </>
        )}
      </section>

      {cancelOpen && selected !== null ? (
        <div
          ref={cancelDialogRef}
          role="alertdialog"
          aria-modal="true"
          aria-labelledby="deployment-cancel-title"
          onKeyDown={cancelKeyDown}
          tabIndex={-1}
        >
          <h3 id="deployment-cancel-title">{t(DEPLOYMENT_KEYS.cancelConfirmTitle)}</h3>
          <p>{t(DEPLOYMENT_KEYS.cancelConfirmBody, { id: selected.id })}</p>
          {cancelError === null ? null : <p role="alert">{t(cancelError)}</p>}
          <button type="button" onClick={submitCancel} disabled={cancelling}>
            {t(DEPLOYMENT_KEYS.cancelConfirmSubmit)}
          </button>
          <button ref={cancelDismissRef} type="button" onClick={() => setCancelOpen(false)}>
            {t(DEPLOYMENT_KEYS.cancelConfirmCancel)}
          </button>
        </div>
      ) : null}

      {rollbackOpen && selected !== null ? (
        <div
          ref={rollbackDialogRef}
          role="alertdialog"
          aria-modal="true"
          aria-labelledby="deployment-rollback-title"
          onKeyDown={rollbackKeyDown}
          tabIndex={-1}
        >
          <h3 id="deployment-rollback-title">{t(DEPLOYMENT_KEYS.rollbackConfirmTitle)}</h3>
          <p>{t(DEPLOYMENT_KEYS.rollbackConfirmBody, { id: selected.id })}</p>
          {rollbackError === null ? null : <p role="alert">{t(rollbackError)}</p>}
          <button type="button" onClick={submitRollback} disabled={rollingBack}>
            {t(DEPLOYMENT_KEYS.rollbackConfirmSubmit)}
          </button>
          <button ref={rollbackDismissRef} type="button" onClick={() => setRollbackOpen(false)}>
            {t(DEPLOYMENT_KEYS.rollbackConfirmCancel)}
          </button>
        </div>
      ) : null}
    </section>
  );
}
