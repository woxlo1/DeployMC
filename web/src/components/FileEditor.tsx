import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { ApiRequestError, type ApiFailureReason } from '../api/client';
import {
  MAX_EDITOR_FINDINGS,
  readTextFile,
  validateContent,
  writeTextFile,
  type EditorFile,
  type ValidationReport,
} from '../api/editor';
import { isFileRequestError } from '../api/files';
import { EDITOR_LANGUAGES, resolveLanguage, type EditorLanguage } from '../editor/language';
import type { LocalFinding } from '../editor/lint';
import { createLintWorker } from '../editor/worker';
import type { SocketFactory } from '../events/socket';
import type { Translator } from '../i18n';
import { EDITOR_KEYS } from '../i18n/keys';
import { useToast } from '../toast/context';
import { EditorPresence } from './EditorPresence';

interface FileEditorProps {
  readonly path: string;
  readonly token: string | null;
  readonly readOnly: boolean;
  readonly t: Translator;
  readonly socketFactory?: SocketFactory;
  readonly onDirtyChange: (dirty: boolean) => void;
  readonly onUnauthorized: () => void;
  readonly onSaved: (path: string) => void;
  readonly onClose: () => void;
}

interface ConflictState {
  readonly error: ApiRequestError;
  readonly yours: string;
  readonly theirs: string | null;
  readonly revision: string | null;
  readonly merged: string;
  readonly loading: boolean;
}

const ERROR_KEYS: Readonly<Record<ApiFailureReason, string>> = {
  unauthorized: EDITOR_KEYS.errorGeneric,
  forbidden: EDITOR_KEYS.errorForbidden,
  conflict: EDITOR_KEYS.errorConflict,
  'precondition-required': EDITOR_KEYS.errorConflict,
  'rate-limited': EDITOR_KEYS.errorRateLimited,
  'server-error': EDITOR_KEYS.errorGeneric,
  'network-error': EDITOR_KEYS.errorNetwork,
  'invalid-response': EDITOR_KEYS.errorInvalidResponse,
  aborted: EDITOR_KEYS.errorGeneric,
};

const MODE_LABEL_KEYS: Readonly<Record<EditorLanguage, string>> = {
  auto: EDITOR_KEYS.modeAuto,
  yaml: EDITOR_KEYS.modeYaml,
  json: EDITOR_KEYS.modeJson,
  toml: EDITOR_KEYS.modeToml,
  properties: EDITOR_KEYS.modeProperties,
  text: EDITOR_KEYS.modeText,
};

const LOCAL_CODE_KEYS: Readonly<Record<string, string>> = {
  'editor.lint.bracket': EDITOR_KEYS.lintBracket,
  'editor.lint.unterminatedString': EDITOR_KEYS.lintUnterminatedString,
};

const FONT_SIZES = [12, 13, 14, 16, 18] as const;
const MAX_LOCAL_FINDINGS_RENDERED = 32;

function errorKey(error: unknown): string {
  return isFileRequestError(error) ? ERROR_KEYS[error.reason] : EDITOR_KEYS.errorGeneric;
}

function isConflict(error: unknown): error is ApiRequestError {
  return (
    isFileRequestError(error) &&
    (error.reason === 'conflict' || error.reason === 'precondition-required')
  );
}

/** Bounded text editor. The server remains authoritative for validation and concurrency. */
export function FileEditor({
  path,
  token,
  readOnly,
  t,
  socketFactory,
  onDirtyChange,
  onUnauthorized,
  onSaved,
  onClose,
}: FileEditorProps) {
  const toast = useToast();
  const lint = useMemo(() => createLintWorker(), []);
  const [baseline, setBaseline] = useState<EditorFile | null>(null);
  const [text, setText] = useState('');
  const [mode, setMode] = useState<EditorLanguage>('auto');
  const [wrap, setWrap] = useState(true);
  const [fontSize, setFontSize] = useState<number>(14);
  const [validation, setValidation] = useState<ValidationReport | null>(null);
  const [localFindings, setLocalFindings] = useState<readonly LocalFinding[]>([]);
  const [busy, setBusy] = useState<'validating' | 'saving' | null>(null);
  const [loading, setLoading] = useState(true);
  const [notice, setNotice] = useState<string | null>(null);
  const [conflict, setConflict] = useState<ConflictState | null>(null);
  const readController = useRef<AbortController | null>(null);
  const writeController = useRef<AbortController | null>(null);

  const dirty = baseline !== null && text !== baseline.text;
  const language = resolveLanguage(mode, path);

  useEffect(() => {
    onDirtyChange(dirty);
  }, [dirty, onDirtyChange]);

  useEffect(() => () => lint.dispose(), [lint]);

  useEffect(() => {
    if (token === null) {
      setLoading(false);
      setNotice(EDITOR_KEYS.errorGeneric);
      return;
    }
    const controller = new AbortController();
    readController.current = controller;
    setLoading(true);
    setNotice(null);
    setValidation(null);
    setConflict(null);
    setBaseline(null);
    setText('');
    void readTextFile(token, path, controller.signal)
      .then((file) => {
        if (controller.signal.aborted) {
          return;
        }
        setBaseline(file);
        setText(file.text);
      })
      .catch((error: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        if (isFileRequestError(error) && error.reason === 'unauthorized') {
          onUnauthorized();
        }
        setNotice(errorKey(error));
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      });
    return () => {
      controller.abort();
      if (readController.current === controller) {
        readController.current = null;
      }
    };
  }, [onUnauthorized, path, token]);

  useEffect(() => {
    let active = true;
    void lint.lint(text, language).then((findings) => {
      if (active) {
        setLocalFindings(findings.slice(0, MAX_LOCAL_FINDINGS_RENDERED));
      }
    });
    return () => {
      active = false;
    };
  }, [language, lint, text]);

  const handleError = useCallback(
    (error: unknown): void => {
      if (isFileRequestError(error) && error.reason === 'unauthorized') {
        onUnauthorized();
      }
      setNotice(errorKey(error));
    },
    [onUnauthorized],
  );

  const writeContent = useCallback(
    async (content: string, revision: string): Promise<boolean> => {
      if (token === null) {
        setNotice(EDITOR_KEYS.errorGeneric);
        return false;
      }
      const controller = new AbortController();
      writeController.current = controller;
      setBusy('validating');
      try {
        const report = await validateContent(token, path, content, controller.signal);
        setValidation(report);
        if (!report.valid) {
          setNotice(EDITOR_KEYS.validationFailed);
          return false;
        }
        if (!report.matched) {
          setNotice(EDITOR_KEYS.validationUnmatched);
        }
        setBusy('saving');
        const result = await writeTextFile(token, path, content, revision, controller.signal);
        const savedRevision = result.entry.revision;
        if (savedRevision === null) {
          throw new ApiRequestError('invalid-response');
        }
        setConflict(null);
        setBaseline({
          path,
          text: content,
          revision: savedRevision,
          etag: `"${savedRevision}"`,
          size: result.entry.size,
        });
        setText(content);
        setNotice(null);
        onDirtyChange(false);
        onSaved(path);
        toast.show({ messageKey: EDITOR_KEYS.saved, tone: 'success' });
        return true;
      } catch (error) {
        if (isConflict(error)) {
          const currentText = content;
          setConflict({
            error,
            yours: currentText,
            theirs: null,
            revision: null,
            merged: content,
            loading: true,
          });
          try {
            const current = await readTextFile(token, path, controller.signal);
            setConflict((previous) =>
              previous === null
                ? null
                : {
                    ...previous,
                    theirs: current.text,
                    revision: current.revision,
                    loading: false,
                  },
            );
          } catch (loadError) {
            handleError(loadError);
            setConflict((previous) => (previous === null ? null : { ...previous, loading: false }));
          }
          return false;
        }
        handleError(error);
        return false;
      } finally {
        setBusy(null);
        writeController.current = null;
      }
    },
    [handleError, onDirtyChange, onSaved, path, toast, token],
  );

  useEffect(
    () => () => {
      readController.current?.abort();
      writeController.current?.abort();
    },
    [],
  );

  const serverFindings = validation?.findings.slice(0, MAX_EDITOR_FINDINGS) ?? [];
  const blockSave =
    readOnly ||
    loading ||
    busy !== null ||
    baseline === null ||
    conflict !== null ||
    validation?.valid === false;

  return (
    <section className="app__panel editor" aria-labelledby="editor-heading">
      <div className="editor__header">
        <h2 id="editor-heading">{t(EDITOR_KEYS.heading)}</h2>
        <p>{t(EDITOR_KEYS.path, { path })}</p>
        <p data-dirty={dirty ? 'true' : 'false'}>
          {readOnly ? t(EDITOR_KEYS.readonly) : dirty ? t(EDITOR_KEYS.dirty) : t(EDITOR_KEYS.clean)}
        </p>
      </div>

      <EditorPresence path={path} t={t} socketFactory={socketFactory} />

      {readOnly ? <p className="editor__readonly">{t(EDITOR_KEYS.readonlyBody)}</p> : null}
      {notice === null ? null : (
        <p className="editor__notice" role="alert">
          {t(notice)}
        </p>
      )}
      {loading ? (
        <p role="status">{t(EDITOR_KEYS.loading)}</p>
      ) : (
        <>
          <div className="editor__settings">
            <label>
              <span>{t(EDITOR_KEYS.modeLabel)}</span>
              <select
                value={mode}
                onChange={(event) => setMode(event.target.value as EditorLanguage)}
              >
                {EDITOR_LANGUAGES.map((value) => (
                  <option key={value} value={value}>
                    {t(MODE_LABEL_KEYS[value])}
                  </option>
                ))}
              </select>
            </label>
            <label>
              <span>{t(EDITOR_KEYS.fontSize)}</span>
              <select
                value={fontSize}
                onChange={(event) => {
                  const next = Number(event.target.value);
                  if ((FONT_SIZES as readonly number[]).includes(next)) {
                    setFontSize(next);
                  }
                }}
              >
                {FONT_SIZES.map((size) => (
                  <option key={size} value={size}>
                    {size}
                  </option>
                ))}
              </select>
            </label>
            <label>
              <input
                type="checkbox"
                checked={wrap}
                onChange={(event) => setWrap(event.target.checked)}
              />
              <span>{t(EDITOR_KEYS.wrap)}</span>
            </label>
            {baseline === null ? null : <p>{t(EDITOR_KEYS.size, { size: baseline.size })}</p>}
          </div>

          <textarea
            className="editor__textarea"
            aria-label={t(EDITOR_KEYS.heading)}
            data-wrap={wrap ? 'true' : 'false'}
            spellCheck={false}
            readOnly={readOnly || busy !== null}
            value={text}
            style={{ fontSize: `${fontSize}px` }}
            onChange={(event) => {
              setText(event.target.value);
              setValidation(null);
              setNotice(null);
            }}
          />

          <div className="editor__actions">
            <button
              type="button"
              disabled={loading || busy !== null || token === null}
              onClick={() => {
                if (token === null) {
                  setNotice(EDITOR_KEYS.errorGeneric);
                  return;
                }
                setBusy('validating');
                void validateContent(token, path, text)
                  .then((report) => {
                    setValidation(report);
                    setNotice(
                      report.valid ? EDITOR_KEYS.validationOk : EDITOR_KEYS.validationFailed,
                    );
                  })
                  .catch(handleError)
                  .finally(() => setBusy(null));
              }}
            >
              {busy === 'validating' ? t(EDITOR_KEYS.validating) : t(EDITOR_KEYS.validate)}
            </button>
            <button
              type="button"
              disabled={blockSave}
              onClick={() => {
                if (conflict !== null) {
                  return;
                }
                void writeContent(text, baseline?.revision ?? '');
              }}
            >
              {busy === 'saving' ? t(EDITOR_KEYS.saving) : t(EDITOR_KEYS.save)}
            </button>
            <button type="button" onClick={onClose}>
              {t(EDITOR_KEYS.close)}
            </button>
          </div>

          {validation === null ? null : (
            <div className="editor__findings">
              <h3>{t(EDITOR_KEYS.serverFindings)}</h3>
              <p>
                {validation.valid ? t(EDITOR_KEYS.validationOk) : t(EDITOR_KEYS.validationFailed)}
              </p>
              {validation.matched ? null : <p>{t(EDITOR_KEYS.validationUnmatched)}</p>}
              {serverFindings.length === 0 ? (
                <p>{t(EDITOR_KEYS.noFindings)}</p>
              ) : (
                <ul>
                  {serverFindings.map((finding, index) => (
                    <li key={`${index}-${finding.code}-${finding.offset}`}>
                      {t(EDITOR_KEYS.finding, {
                        code: finding.code,
                        line: finding.line,
                        column: finding.column,
                        pointer: finding.pointer,
                      })}
                    </li>
                  ))}
                </ul>
              )}
              {validation.findings.length > serverFindings.length ? (
                <p>{t(EDITOR_KEYS.limitReached, { count: MAX_EDITOR_FINDINGS })}</p>
              ) : null}
            </div>
          )}

          <div className="editor__findings">
            <h3>{t(EDITOR_KEYS.localFindings)}</h3>
            {localFindings.length === 0 ? (
              <p>{t(EDITOR_KEYS.noFindings)}</p>
            ) : (
              <ul>
                {localFindings.map((finding, index) => (
                  <li key={`${index}-${finding.code}-${finding.offset}`}>
                    {t(EDITOR_KEYS.localFinding, {
                      code: t(LOCAL_CODE_KEYS[finding.code] ?? EDITOR_KEYS.errorGeneric),
                      line: finding.line,
                      column: finding.column,
                    })}
                  </li>
                ))}
              </ul>
            )}
          </div>

          {conflict === null ? null : (
            <div className="app__panel editor__conflict" role="alert">
              <h3>{t(EDITOR_KEYS.conflictTitle)}</h3>
              <p>{t(EDITOR_KEYS.conflictBody)}</p>
              {conflict.error.requestId === null ? null : (
                <p>{t('shell.requestId', { requestId: conflict.error.requestId })}</p>
              )}
              {conflict.loading ? <p>{t(EDITOR_KEYS.conflictLoading)}</p> : null}
              <label>
                <span>{t(EDITOR_KEYS.yours)}</span>
                <textarea readOnly value={conflict.yours} />
              </label>
              <label>
                <span>{t(EDITOR_KEYS.theirs)}</span>
                <textarea readOnly value={conflict.theirs ?? ''} />
              </label>
              <label>
                <span>{t(EDITOR_KEYS.merged)}</span>
                <textarea
                  aria-label={t(EDITOR_KEYS.merged)}
                  value={conflict.merged}
                  onChange={(event) =>
                    setConflict((previous) =>
                      previous === null ? null : { ...previous, merged: event.target.value },
                    )
                  }
                />
              </label>
              <div className="editor__actions">
                <button
                  type="button"
                  onClick={() =>
                    setConflict((previous) =>
                      previous === null ? null : { ...previous, merged: previous.yours },
                    )
                  }
                >
                  {t(EDITOR_KEYS.useYours)}
                </button>
                <button
                  type="button"
                  disabled={conflict.theirs === null}
                  onClick={() =>
                    setConflict((previous) =>
                      previous === null || previous.theirs === null
                        ? null
                        : { ...previous, merged: previous.theirs },
                    )
                  }
                >
                  {t(EDITOR_KEYS.useTheirs)}
                </button>
                <button
                  type="button"
                  disabled={conflict.revision === null || busy !== null}
                  onClick={() => {
                    if (conflict.revision !== null) {
                      void writeContent(conflict.merged, conflict.revision);
                    }
                  }}
                >
                  {t(EDITOR_KEYS.saveMerged)}
                </button>
              </div>
            </div>
          )}
        </>
      )}
    </section>
  );
}
