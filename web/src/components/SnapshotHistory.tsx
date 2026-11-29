import { useCallback, useEffect, useMemo, useRef, useState, type FormEvent } from 'react';
import type { ApiFailureReason } from '../api/client';
import {
  ROOT_PATH,
  invalidateFileCache,
  isFileRequestError,
  isValidRelativePath,
} from '../api/files';
import {
  DIFF_MODES,
  MAX_HISTORY_ITEMS,
  SNAPSHOT_PAGE_LIMIT,
  diffSnapshotIds,
  listSnapshotsPage,
  readLiveRevision,
  restoreSnapshotId,
  type DiffMode,
} from '../api/history';
import type { DiffLineChange, SnapshotDiff, SnapshotRecord } from '../api/generated';
import { useAuth } from '../auth/store';
import type { Translator } from '../i18n';
import { useModalFocus } from '../hooks/useModalFocus';
import { SNAPSHOT_KEYS } from '../i18n/keys';
import { useToast } from '../toast/context';

interface SnapshotHistoryProps {
  readonly t: Translator;
}

type DiffView = 'side-by-side' | 'inline';

const LINE_KIND_KEYS: Readonly<Record<DiffLineChange['kind'], string>> = {
  added: SNAPSHOT_KEYS.lineAdded,
  removed: SNAPSHOT_KEYS.lineRemoved,
  context: SNAPSHOT_KEYS.lineUnchanged,
};

const KIND_KEYS: Readonly<Record<SnapshotRecord['kind'], string>> = {
  file: SNAPSHOT_KEYS.kindFile,
  jar: SNAPSHOT_KEYS.kindJar,
  deleted: SNAPSHOT_KEYS.kindDeleted,
  directory: SNAPSHOT_KEYS.kindDirectory,
};

const REASON_KEYS: Readonly<Record<SnapshotRecord['reason'], string>> = {
  edit: SNAPSHOT_KEYS.reasonEdit,
  delete: SNAPSHOT_KEYS.reasonDelete,
  rename: SNAPSHOT_KEYS.reasonRename,
  deploy: SNAPSHOT_KEYS.reasonDeploy,
  restore: SNAPSHOT_KEYS.reasonRestore,
};

const MODE_KEYS: Readonly<Record<DiffMode, string>> = {
  auto: SNAPSHOT_KEYS.modeAuto,
  text: SNAPSHOT_KEYS.modeText,
  yaml: SNAPSHOT_KEYS.modeYaml,
  json: SNAPSHOT_KEYS.modeJson,
  jar: SNAPSHOT_KEYS.modeJar,
};

const STATUS_KEYS: Readonly<Record<SnapshotDiff['status'], string>> = {
  identical: SNAPSHOT_KEYS.statusIdentical,
  changed: SNAPSHOT_KEYS.statusChanged,
};

const STRATEGY_KEYS: Readonly<Record<SnapshotDiff['strategy'], string>> = {
  none: SNAPSHOT_KEYS.strategyNone,
  line: SNAPSHOT_KEYS.strategyLine,
  semantic: SNAPSHOT_KEYS.strategySemantic,
  'text-fallback': SNAPSHOT_KEYS.strategyFallback,
  'jar-metadata': SNAPSHOT_KEYS.strategyJar,
};

const NOTE_KEYS: Readonly<Record<string, string>> = {
  'diff.bom': SNAPSHOT_KEYS.noteBom,
  'diff.descriptor-invalid': SNAPSHOT_KEYS.noteDescriptorInvalid,
  'diff.descriptor-missing': SNAPSHOT_KEYS.noteDescriptorMissing,
  'diff.descriptor-duplicate': SNAPSHOT_KEYS.noteDescriptorDuplicate,
  'diff.entry-list-truncated': SNAPSHOT_KEYS.noteEntryListTruncated,
  'diff.line-ending': SNAPSHOT_KEYS.noteLineEnding,
  'diff.parse-fallback': SNAPSHOT_KEYS.noteParseFallback,
  'diff.zip64-unsupported': SNAPSHOT_KEYS.noteZip64Unsupported,
  'diff.zip-encrypted': SNAPSHOT_KEYS.noteZipEncrypted,
  'diff.zip-truncated': SNAPSHOT_KEYS.noteZipTruncated,
};

const SEMANTIC_KEYS: Readonly<Record<string, string>> = {
  added: SNAPSHOT_KEYS.semanticKindAdded,
  removed: SNAPSHOT_KEYS.semanticKindRemoved,
  changed: SNAPSHOT_KEYS.semanticKindChanged,
  renamed: SNAPSHOT_KEYS.semanticKindRenamed,
  reordered: SNAPSHOT_KEYS.semanticKindReordered,
};

const DEPENDENCY_KEYS: Readonly<Record<string, string>> = {
  added: SNAPSHOT_KEYS.dependencyAdded,
  removed: SNAPSHOT_KEYS.dependencyRemoved,
  'scope-changed': SNAPSHOT_KEYS.dependencyScopeChanged,
};

const ERROR_KEYS: Readonly<Record<ApiFailureReason, string>> = {
  unauthorized: SNAPSHOT_KEYS.errorUnauthorized,
  forbidden: SNAPSHOT_KEYS.errorForbidden,
  conflict: SNAPSHOT_KEYS.errorConflict,
  'precondition-required': SNAPSHOT_KEYS.errorConflict,
  'rate-limited': SNAPSHOT_KEYS.errorRateLimited,
  'server-error': SNAPSHOT_KEYS.errorGeneric,
  'network-error': SNAPSHOT_KEYS.errorNetwork,
  'invalid-response': SNAPSHOT_KEYS.errorInvalidResponse,
  aborted: SNAPSHOT_KEYS.errorAborted,
};

const MILLISECONDS_PER_DAY = 86_400_000;

function relativeDays(iso: string): number {
  const instant = new Date(iso).getTime();
  if (!Number.isFinite(instant)) {
    return 0;
  }
  return Math.round((instant - Date.now()) / MILLISECONDS_PER_DAY);
}

function errorKey(error: unknown): string {
  return isFileRequestError(error) ? ERROR_KEYS[error.reason] : SNAPSHOT_KEYS.errorGeneric;
}

function noteKey(note: string): string {
  return NOTE_KEYS[note] ?? SNAPSHOT_KEYS.noteUnknown;
}

/** Server-authoritative history, diff, and restore UI. All display strings come from catalogs. */
export function SnapshotHistory({ t }: SnapshotHistoryProps) {
  const auth = useAuth();
  const toast = useToast();
  const [pathInput, setPathInput] = useState<string>(ROOT_PATH);
  const [activePath, setActivePath] = useState<string | null>(null);
  const [items, setItems] = useState<readonly SnapshotRecord[]>([]);
  const [nextCursor, setNextCursor] = useState<string | null>(null);
  const [total, setTotal] = useState<number | null>(null);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);
  const [before, setBefore] = useState('');
  const [after, setAfter] = useState('');
  const [mode, setMode] = useState<DiffMode>('auto');
  const [diff, setDiff] = useState<SnapshotDiff | null>(null);
  const [diffBusy, setDiffBusy] = useState(false);
  const [view, setView] = useState<DiffView>('side-by-side');
  const [restoreTarget, setRestoreTarget] = useState<SnapshotRecord | null>(null);
  const [restoring, setRestoring] = useState(false);
  const loadController = useRef<AbortController | null>(null);
  const diffController = useRef<AbortController | null>(null);
  const restoreDialogRef = useRef<HTMLDivElement>(null);
  const restoreCancelRef = useRef<HTMLButtonElement>(null);

  const handleRestoreDialogKeyDown = useModalFocus(restoreDialogRef, {
    active: restoreTarget !== null,
    onClose: () => setRestoreTarget(null),
    initialFocusRef: restoreCancelRef,
  });

  const handleError = useCallback(
    (error: unknown): void => {
      if (isFileRequestError(error) && error.reason === 'unauthorized') {
        auth.reportUnauthorized();
      }
      setNotice(errorKey(error));
    },
    [auth],
  );

  const loadPage = useCallback(
    async (path: string, append: boolean, cursor?: string): Promise<void> => {
      if (auth.token === null) {
        setNotice(SNAPSHOT_KEYS.signInRequired);
        return;
      }
      if (!isValidRelativePath(path)) {
        setNotice(SNAPSHOT_KEYS.invalidPath);
        return;
      }
      loadController.current?.abort();
      const controller = new AbortController();
      loadController.current = controller;
      setLoading(true);
      setNotice(null);
      try {
        const page = await listSnapshotsPage(auth.token, path, {
          limit: SNAPSHOT_PAGE_LIMIT,
          ...(cursor === undefined ? {} : { cursor }),
          signal: controller.signal,
        });
        if (controller.signal.aborted) {
          return;
        }
        setItems((previous) =>
          append
            ? [...previous, ...page.items].slice(0, MAX_HISTORY_ITEMS)
            : page.items.slice(0, MAX_HISTORY_ITEMS),
        );
        setNextCursor(page.nextCursor);
        setTotal(page.total ?? null);
        if (!append) {
          setBefore(page.items[0]?.id ?? '');
          setAfter(page.items[1]?.id ?? '');
          setDiff(null);
        }
      } catch (error) {
        if (!controller.signal.aborted) {
          if (!append) {
            setItems([]);
            setNextCursor(null);
            setTotal(null);
            setBefore('');
            setAfter('');
            setDiff(null);
          }
          handleError(error);
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
          loadController.current = null;
        }
      }
    },
    [auth.token, handleError],
  );

  useEffect(
    () => () => {
      loadController.current?.abort();
      diffController.current?.abort();
    },
    [],
  );

  const options = useMemo(() => items.map((record) => ({ id: record.id, record })), [items]);

  function submitPath(event: FormEvent<HTMLFormElement>): void {
    event.preventDefault();
    if (!isValidRelativePath(pathInput)) {
      setNotice(SNAPSHOT_KEYS.invalidPath);
      return;
    }
    setActivePath(pathInput);
    void loadPage(pathInput, false);
  }

  async function compare(): Promise<void> {
    if (auth.token === null || before === '' || after === '') {
      setNotice(SNAPSHOT_KEYS.selectTwo);
      return;
    }
    diffController.current?.abort();
    const controller = new AbortController();
    diffController.current = controller;
    setDiffBusy(true);
    setNotice(null);
    setDiff(null);
    try {
      const result = await diffSnapshotIds(auth.token, before, after, {
        mode,
        signal: controller.signal,
      });
      if (!controller.signal.aborted) {
        setDiff(result);
      }
    } catch (error) {
      if (!controller.signal.aborted) {
        handleError(error);
      }
    } finally {
      if (!controller.signal.aborted) {
        setDiffBusy(false);
        diffController.current = null;
      }
    }
  }

  async function confirmRestore(): Promise<void> {
    if (auth.token === null || restoreTarget === null || restoring) {
      return;
    }
    const target = restoreTarget;
    setRestoring(true);
    setNotice(null);
    try {
      const revision = await readLiveRevision(auth.token, target.path);
      await restoreSnapshotId(auth.token, target.id, {
        ...(revision === null ? {} : { ifMatch: revision }),
      });
      invalidateFileCache(auth.scope);
      setRestoreTarget(null);
      toast.show({ messageKey: SNAPSHOT_KEYS.restoreSuccess, tone: 'success' });
      if (activePath !== null) {
        void loadPage(activePath, false);
      }
    } catch (error) {
      handleError(error);
    } finally {
      setRestoring(false);
    }
  }

  function renderLineChange(line: DiffLineChange, key: string) {
    return (
      <tr key={key} data-kind={line.kind}>
        <td>
          <span className="sr-only">{t(LINE_KIND_KEYS[line.kind])}</span>
          {line.kind === 'added' ? null : (
            <>
              <span className="snapshot-history__line-number">{line.oldLine ?? ''}</span>
              <pre>{line.text}</pre>
            </>
          )}
        </td>
        <td>
          {line.kind === 'removed' ? null : (
            <>
              <span className="snapshot-history__line-number">{line.newLine ?? ''}</span>
              <pre>{line.text}</pre>
            </>
          )}
        </td>
      </tr>
    );
  }

  function renderInlineChange(line: DiffLineChange, key: string) {
    const marker = line.kind === 'removed' ? '-' : line.kind === 'added' ? '+' : ' ';
    return (
      <div key={key} className="snapshot-history__inline-row" data-kind={line.kind}>
        <code aria-hidden="true">{marker}</code>
        <span className="sr-only">{t(LINE_KIND_KEYS[line.kind])}</span>
        <pre>{line.text}</pre>
      </div>
    );
  }

  return (
    <section className="app__panel snapshot-history" aria-labelledby="snapshot-history-heading">
      <h2 id="snapshot-history-heading">{t(SNAPSHOT_KEYS.heading)}</h2>

      {auth.token === null ? (
        <p className="snapshot-history__notice" role="status">
          {t(SNAPSHOT_KEYS.signInRequired)}
        </p>
      ) : null}

      <form className="snapshot-history__form" onSubmit={submitPath}>
        <label>
          <span>{t(SNAPSHOT_KEYS.pathLabel)}</span>
          <input
            type="text"
            value={pathInput}
            onChange={(event) => setPathInput(event.target.value)}
            autoComplete="off"
          />
        </label>
        <button type="submit" disabled={auth.token === null || loading}>
          {t(SNAPSHOT_KEYS.load)}
        </button>
        <p>{t(SNAPSHOT_KEYS.pathHelp)}</p>
      </form>

      {notice === null ? null : (
        <p className="snapshot-history__notice" role="alert">
          {t(notice)}
        </p>
      )}
      {loading ? <p role="status">{t(SNAPSHOT_KEYS.loading)}</p> : null}

      {activePath !== null && !loading && items.length === 0 ? (
        <p>{t(SNAPSHOT_KEYS.empty)}</p>
      ) : null}

      {items.length === 0 ? null : (
        <>
          <p>{t(SNAPSHOT_KEYS.count, { count: total ?? items.length })}</p>
          <ol className="snapshot-history__timeline" aria-label={t(SNAPSHOT_KEYS.timelineLabel)}>
            {options.map(({ id, record }) => (
              <li key={id} className="snapshot-history__record" data-kind={record.kind}>
                <div className="snapshot-history__record-heading">
                  <strong>{id}</strong>
                  <span>{t(KIND_KEYS[record.kind])}</span>
                </div>
                <dl>
                  <dt>
                    {t(SNAPSHOT_KEYS.created, {
                      value: record.createdAt,
                      relativeDays: relativeDays(record.createdAt),
                    })}
                  </dt>
                  <dt>{t(SNAPSHOT_KEYS.actor, { value: record.actor })}</dt>
                  <dt>{t(SNAPSHOT_KEYS.reasonLabel, { value: t(REASON_KEYS[record.reason]) })}</dt>
                  <dt>{t(SNAPSHOT_KEYS.size, { value: record.size })}</dt>
                  <dt>
                    {t(SNAPSHOT_KEYS.revision, { value: record.hash ?? t(SNAPSHOT_KEYS.none) })}
                  </dt>
                  <dt>
                    {t(SNAPSHOT_KEYS.deployment, {
                      value: record.deploymentId ?? t(SNAPSHOT_KEYS.noDeployment),
                    })}
                  </dt>
                  {record.pluginMetadata === null ? null : (
                    <>
                      <dt>
                        {t(SNAPSHOT_KEYS.pluginMetadata, {
                          value: [
                            record.pluginMetadata.name,
                            record.pluginMetadata.version,
                            record.pluginMetadata['descriptor-summary'],
                          ]
                            .filter((value): value is string => value !== undefined)
                            .join(' · '),
                        })}
                      </dt>
                      <dd>
                        {[
                          record.pluginMetadata.name,
                          record.pluginMetadata.version,
                          record.pluginMetadata['descriptor-summary'],
                        ]
                          .filter((value): value is string => value !== undefined)
                          .join(' · ')}
                      </dd>
                    </>
                  )}
                </dl>
                {record.kind === 'directory' ? (
                  <span className="snapshot-history__hint">
                    {t(SNAPSHOT_KEYS.restoreDirectory)}
                  </span>
                ) : (
                  <button
                    type="button"
                    onClick={() => setRestoreTarget(record)}
                    aria-label={`${t(SNAPSHOT_KEYS.restoreAction)} ${id}`}
                  >
                    {t(SNAPSHOT_KEYS.restoreAction)}
                  </button>
                )}
              </li>
            ))}
          </ol>
        </>
      )}

      {nextCursor !== null && items.length < MAX_HISTORY_ITEMS ? (
        <button type="button" onClick={() => void loadPage(activePath as string, true, nextCursor)}>
          {t(SNAPSHOT_KEYS.loadMore)}
        </button>
      ) : null}
      {items.length >= MAX_HISTORY_ITEMS && nextCursor !== null ? (
        <p>{t(SNAPSHOT_KEYS.limitReached, { count: MAX_HISTORY_ITEMS })}</p>
      ) : null}

      {items.length < 2 ? (
        <p>{t(SNAPSHOT_KEYS.selectTwo)}</p>
      ) : (
        <fieldset className="snapshot-history__compare" disabled={diffBusy}>
          <legend>{t(SNAPSHOT_KEYS.compareTitle)}</legend>
          <label>
            <span>{t(SNAPSHOT_KEYS.beforeLabel)}</span>
            <select value={before} onChange={(event) => setBefore(event.target.value)}>
              {options.map(({ id }) => (
                <option key={id} value={id}>
                  {id}
                </option>
              ))}
            </select>
          </label>
          <label>
            <span>{t(SNAPSHOT_KEYS.afterLabel)}</span>
            <select value={after} onChange={(event) => setAfter(event.target.value)}>
              {options.map(({ id }) => (
                <option key={id} value={id}>
                  {id}
                </option>
              ))}
            </select>
          </label>
          <label>
            <span>{t(SNAPSHOT_KEYS.modeLabel)}</span>
            <select value={mode} onChange={(event) => setMode(event.target.value as DiffMode)}>
              {DIFF_MODES.map((value) => (
                <option key={value} value={value}>
                  {t(MODE_KEYS[value])}
                </option>
              ))}
            </select>
          </label>
          <button
            type="button"
            onClick={() => void compare()}
            disabled={diffBusy || before === '' || after === ''}
          >
            {t(SNAPSHOT_KEYS.compare)}
          </button>
        </fieldset>
      )}

      {diff === null ? null : (
        <section className="snapshot-history__result" aria-labelledby="snapshot-diff-heading">
          <h3 id="snapshot-diff-heading">{t(SNAPSHOT_KEYS.diffTitle)}</h3>
          <dl>
            <dt>{t(SNAPSHOT_KEYS.status)}</dt>
            <dd data-status={diff.status}>{t(STATUS_KEYS[diff.status])}</dd>
            <dt>{t(SNAPSHOT_KEYS.strategy)}</dt>
            <dd>{t(STRATEGY_KEYS[diff.strategy])}</dd>
          </dl>
          {diff.notes.length === 0 ? null : (
            <div>
              <h4>{t(SNAPSHOT_KEYS.notes)}</h4>
              <ul>
                {diff.notes.map((note) => (
                  <li key={note}>
                    {t(
                      noteKey(note),
                      noteKey(note) === SNAPSHOT_KEYS.noteUnknown ? { code: note } : {},
                    )}
                  </li>
                ))}
              </ul>
            </div>
          )}

          <label className="snapshot-history__view">
            <span>{t(SNAPSHOT_KEYS.viewLabel)}</span>
            <select value={view} onChange={(event) => setView(event.target.value as DiffView)}>
              <option value="side-by-side">{t(SNAPSHOT_KEYS.viewSideBySide)}</option>
              <option value="inline">{t(SNAPSHOT_KEYS.viewInline)}</option>
            </select>
          </label>

          {diff.lineHunks.length === 0 ? null : (
            <div className="snapshot-history__diff">
              {view === 'side-by-side' ? (
                <table>
                  <thead>
                    <tr>
                      <th scope="col">{t(SNAPSHOT_KEYS.beforeLabel)}</th>
                      <th scope="col">{t(SNAPSHOT_KEYS.afterLabel)}</th>
                    </tr>
                  </thead>
                  <tbody>
                    {diff.lineHunks.flatMap((hunk, hunkIndex) =>
                      hunk.lines.map((line, lineIndex) =>
                        renderLineChange(line, `${hunk.oldStart}-${hunkIndex}-${lineIndex}`),
                      ),
                    )}
                  </tbody>
                </table>
              ) : (
                <div>
                  {diff.lineHunks.flatMap((hunk, hunkIndex) =>
                    hunk.lines.map((line, lineIndex) =>
                      renderInlineChange(line, `${hunk.newStart}-${hunkIndex}-${lineIndex}`),
                    ),
                  )}
                </div>
              )}
            </div>
          )}

          {diff.wordDiffs.length === 0 ? null : (
            <div>
              <h4>{t(SNAPSHOT_KEYS.wordDiffs)}</h4>
              <ol>
                {diff.wordDiffs.map((wordDiff, index) => (
                  <li key={`${wordDiff.oldLine}-${index}`}>
                    <div>
                      {wordDiff.oldSegments.map((segment, segmentIndex) => (
                        <span key={`old-${segmentIndex}`} data-kind={segment.kind}>
                          {segment.text}
                        </span>
                      ))}
                    </div>
                    <div>
                      {wordDiff.newSegments.map((segment, segmentIndex) => (
                        <span key={`new-${segmentIndex}`} data-kind={segment.kind}>
                          {segment.text}
                        </span>
                      ))}
                    </div>
                  </li>
                ))}
              </ol>
            </div>
          )}

          {diff.semanticChanges.length === 0 ? null : (
            <div>
              <h4>{t(SNAPSHOT_KEYS.semanticChanges)}</h4>
              <table>
                <thead>
                  <tr>
                    <th scope="col">{t(SNAPSHOT_KEYS.diffTitle)}</th>
                    <th scope="col">{t(SNAPSHOT_KEYS.pathLabel)}</th>
                    <th scope="col">{t(SNAPSHOT_KEYS.semanticBefore)}</th>
                    <th scope="col">{t(SNAPSHOT_KEYS.semanticAfter)}</th>
                  </tr>
                </thead>
                <tbody>
                  {diff.semanticChanges.map((change, index) => (
                    <tr key={`${change.kind}-${index}`}>
                      <td>{t(SEMANTIC_KEYS[change.kind] ?? SNAPSHOT_KEYS.noteUnknown)}</td>
                      <td>{change.path ?? t(SNAPSHOT_KEYS.none)}</td>
                      <td>
                        {change.from === null
                          ? null
                          : `${t(SNAPSHOT_KEYS.semanticFrom)} ${change.from}`}
                        {change.before === null
                          ? null
                          : `${t(SNAPSHOT_KEYS.semanticBefore)} ${change.before}`}
                      </td>
                      <td>
                        {change.to === null ? null : `${t(SNAPSHOT_KEYS.semanticTo)} ${change.to}`}
                        {change.after === null
                          ? null
                          : `${t(SNAPSHOT_KEYS.semanticAfter)} ${change.after}`}
                        {change.value === null
                          ? null
                          : `${t(SNAPSHOT_KEYS.semanticValue)} ${change.value}`}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {diff.jarMetadata === null ? null : (
            <div>
              <h4>{t(SNAPSHOT_KEYS.jarMetadata)}</h4>
              <dl>
                <dt>{t(SNAPSHOT_KEYS.jarHashChanged)}</dt>
                <dd>{t(diff.jarMetadata.hashChanged ? SNAPSHOT_KEYS.yes : SNAPSHOT_KEYS.no)}</dd>
                <dt>{t(SNAPSHOT_KEYS.jarSizeDelta)}</dt>
                <dd>{diff.jarMetadata.sizeDelta}</dd>
              </dl>
              <h5>{t(SNAPSHOT_KEYS.jarEntriesAdded)}</h5>
              <ul>
                {diff.jarMetadata.entriesAdded.map((entry) => (
                  <li key={`added-${entry}`}>{entry}</li>
                ))}
              </ul>
              <h5>{t(SNAPSHOT_KEYS.jarEntriesRemoved)}</h5>
              <ul>
                {diff.jarMetadata.entriesRemoved.map((entry) => (
                  <li key={`removed-${entry}`}>{entry}</li>
                ))}
              </ul>
              <h5>{t(SNAPSHOT_KEYS.jarDescriptors)}</h5>
              <ol>
                {diff.jarMetadata.descriptors.map((descriptor, index) => (
                  <li key={`${descriptor.name}-${index}`}>
                    <strong>{descriptor.name}</strong>
                    <span>{t(SNAPSHOT_KEYS.jarStatus, { value: descriptor.status })}</span>
                    <ul>
                      {descriptor.fieldChanges.map((change, changeIndex) => (
                        <li key={`field-${changeIndex}`}>
                          {t(SEMANTIC_KEYS[change.kind] ?? SNAPSHOT_KEYS.noteUnknown)}:{' '}
                          {change.path ?? t(SNAPSHOT_KEYS.none)}
                        </li>
                      ))}
                      {descriptor.dependencyChanges.map((dependency, dependencyIndex) => (
                        <li key={`dependency-${dependencyIndex}`}>
                          {t(DEPENDENCY_KEYS[dependency.kind] ?? SNAPSHOT_KEYS.noteUnknown)}:{' '}
                          {dependency.name} ({dependency.scope})
                        </li>
                      ))}
                    </ul>
                  </li>
                ))}
              </ol>
            </div>
          )}
        </section>
      )}

      {restoreTarget === null ? null : (
        <div className="file-explorer__dialog-backdrop">
          <div
            ref={restoreDialogRef}
            className="file-explorer__dialog"
            role="dialog"
            aria-modal="true"
            aria-labelledby="snapshot-restore-title"
            tabIndex={-1}
            onKeyDown={handleRestoreDialogKeyDown}
          >
            <h3 id="snapshot-restore-title">{t(SNAPSHOT_KEYS.restoreTitle)}</h3>
            <p>
              {t(SNAPSHOT_KEYS.restoreBody, {
                id: restoreTarget.id,
                path: restoreTarget.path,
              })}
            </p>
            {restoring ? <p role="status">{t(SNAPSHOT_KEYS.restoreChecking)}</p> : null}
            <div className="file-explorer__dialog-actions">
              <button
                ref={restoreCancelRef}
                type="button"
                onClick={() => setRestoreTarget(null)}
                disabled={restoring}
              >
                {t(SNAPSHOT_KEYS.restoreCancel)}
              </button>
              <button type="button" onClick={() => void confirmRestore()} disabled={restoring}>
                {t(SNAPSHOT_KEYS.restoreConfirm)}
              </button>
            </div>
          </div>
        </div>
      )}
    </section>
  );
}
