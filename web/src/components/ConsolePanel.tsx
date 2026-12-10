import { useCallback, useEffect, useMemo, useRef, useState, type CSSProperties } from 'react';
import {
  WebSocketClient,
  type EventEnvelope,
  type SocketFactory,
  type SocketState,
} from '../events/socket';
import {
  consoleCommandFrame,
  type ConsoleCommandResultPayload,
  type ConsoleCommandStatus,
  type ConsoleLine,
  type ConsoleLinePayload,
} from '../events/console';
import { WS_PROTOCOL_VERSION } from '../api/generated-events';
import { CONSOLE_KEYS } from '../i18n/keys';
import type { Translator } from '../i18n';
import { parseAnsi, type AnsiRun } from '../console/ansi';
import {
  ConsoleBuffer,
  formatEntriesForExport,
  toEntry,
  type ConsoleEntry,
} from '../console/records';
import { CommandHistory, type ConsoleStorage } from '../console/history';
import {
  EMPTY_FILTER,
  deletePreset,
  isValidRegex,
  loadPresets,
  matchesFilter,
  savePreset,
  type ConsoleFilter,
  type SavedPreset,
} from '../console/filters';

interface ConsolePanelProps {
  readonly t: Translator;
  readonly socketFactory?: SocketFactory;
  readonly onFatal?: (code: number, reason: string) => void;
}

const ROW_HEIGHT = 20;
const OVERSCAN = 8;
const VIEWPORT_HEIGHT = 320;
const LEVELS = ['TRACE', 'DEBUG', 'INFO', 'WARN', 'ERROR', 'FATAL'] as const;
const COMMAND_STATUSES: ReadonlySet<string> = new Set<ConsoleCommandStatus>([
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

let requestCounter = 0;

function nextRequestId(): string {
  requestCounter += 1;
  return `cmd-${requestCounter.toString(16).padStart(8, '0')}`;
}

function asLinePayload(payload: unknown): ConsoleLinePayload | null {
  if (typeof payload !== 'object' || payload === null) {
    return null;
  }
  const value = payload as Record<string, unknown>;
  if (typeof value.level !== 'string' || typeof value.message !== 'string') {
    return null;
  }
  if (value.loggerName !== undefined && typeof value.loggerName !== 'string') {
    return null;
  }
  if (value.threadName !== undefined && typeof value.threadName !== 'string') {
    return null;
  }
  if (value.truncated !== undefined && typeof value.truncated !== 'boolean') {
    return null;
  }
  return {
    level: value.level,
    message: value.message,
    loggerName: value.loggerName as string | undefined,
    threadName: value.threadName as string | undefined,
    truncated: value.truncated as boolean | undefined,
  };
}

function asCommandResult(payload: unknown): ConsoleCommandResultPayload | null {
  if (typeof payload !== 'object' || payload === null) {
    return null;
  }
  const value = payload as Record<string, unknown>;
  if (typeof value.requestId !== 'string' || typeof value.status !== 'string') {
    return null;
  }
  if (!COMMAND_STATUSES.has(value.status)) {
    return null;
  }
  if (value.confirmationToken !== undefined && typeof value.confirmationToken !== 'string') {
    return null;
  }
  if (value.detail !== undefined && typeof value.detail !== 'string') {
    return null;
  }
  return {
    requestId: value.requestId,
    status: value.status as ConsoleCommandStatus,
    confirmationToken: value.confirmationToken as string | undefined,
    detail: value.detail as string | undefined,
  };
}

function gapDropped(payload: unknown): number {
  if (typeof payload !== 'object' || payload === null) {
    return 1;
  }
  const value = (payload as Record<string, unknown>).dropped;
  return typeof value === 'number' && Number.isInteger(value) && value > 0 ? value : 1;
}

function ansiStyle(className: string | null): CSSProperties {
  if (className === null) {
    return {};
  }
  const style: CSSProperties = {};
  for (const token of className.split(' ')) {
    if (token === 'ansi-bold') {
      style.fontWeight = 600;
    } else if (token === 'ansi-underline') {
      style.textDecoration = 'underline';
    } else if (token.startsWith('ansi-fg-')) {
      style.color = ANSI_COLORS[token.slice('ansi-fg-'.length)] ?? 'inherit';
    } else if (token.startsWith('ansi-bg-')) {
      style.backgroundColor = ANSI_COLORS[token.slice('ansi-bg-'.length)] ?? 'transparent';
    }
  }
  return style;
}

const ANSI_COLORS: Readonly<Record<string, string>> = {
  black: '#1b1b1b',
  red: '#c0392b',
  green: '#27ae60',
  yellow: '#b8860b',
  blue: '#2980b9',
  magenta: '#8e44ad',
  cyan: '#16a085',
  white: '#7f8c8d',
  'bright-black': '#7f8c8d',
  'bright-red': '#e74c3c',
  'bright-green': '#2ecc71',
  'bright-yellow': '#f1c40f',
  'bright-blue': '#3498db',
  'bright-magenta': '#9b59b6',
  'bright-cyan': '#1abc9c',
  'bright-white': '#ecf0f1',
};

function browserStorage(): ConsoleStorage | null {
  try {
    return window.localStorage;
  } catch {
    return null;
  }
}

function memoryStorage(): ConsoleStorage {
  const values = new Map<string, string>();
  return {
    getItem: (key) => values.get(key) ?? null,
    setItem: (key, value) => {
      values.set(key, value);
    },
    removeItem: (key) => {
      values.delete(key);
    },
  };
}

function renderAnsi(text: string) {
  const runs: AnsiRun[] = parseAnsi(text);
  return runs.map((run, index) => (
    <span key={index} style={ansiStyle(run.className)}>
      {run.text}
    </span>
  ));
}

function firstLine(message: string): string {
  const newline = message.indexOf('\n');
  return newline < 0 ? message : message.slice(0, newline);
}

function isMultiline(entry: ConsoleEntry): boolean {
  return entry.message.indexOf('\n') >= 0;
}

/**
 * Console screen: live log view with bounded client buffering, shared filters and presets,
 * pause/resume auto-scroll, stack folding, ANSI rendering, copy/export, and command input.
 */
export function ConsolePanel({ t, socketFactory, onFatal }: ConsolePanelProps) {
  const clientRef = useRef<WebSocketClient | null>(null);
  const lastSentCommand = useRef('');
  const bufferRef = useRef<ConsoleBuffer | null>(null);
  if (bufferRef.current === null) {
    bufferRef.current = new ConsoleBuffer();
  }
  const storage = useMemo(() => browserStorage() ?? memoryStorage(), []);
  const history = useMemo(() => new CommandHistory(storage), [storage]);
  const listRef = useRef<HTMLDivElement | null>(null);

  const [entries, setEntries] = useState<readonly ConsoleEntry[]>([]);
  const [state, setState] = useState<SocketState>('idle');
  const [gapCount, setGapCount] = useState(0);
  const [filter, setFilter] = useState<ConsoleFilter>(EMPTY_FILTER);
  const [presets, setPresets] = useState<SavedPreset[]>(() => loadPresets(storage));
  const [presetName, setPresetName] = useState('');
  const [paused, setPaused] = useState(false);
  const [expandedId, setExpandedId] = useState<string | null>(null);
  const [selected, setSelected] = useState<ReadonlySet<string>>(new Set());
  const [command, setCommand] = useState('');
  const [lastResult, setLastResult] = useState<ConsoleCommandResultPayload | null>(null);
  const [pendingConfirmation, setPendingConfirmation] = useState<{
    readonly token: string;
    readonly command: string;
  } | null>(null);
  const [copied, setCopied] = useState(false);
  const [scrollTop, setScrollTop] = useState(0);

  const handleFatal = useCallback(
    (code: number, reason: string) => {
      onFatal?.(code, reason);
    },
    [onFatal],
  );

  const options = useMemo(
    () => ({
      socketFactory,
      onStateChange: (next: SocketState) => setState(next),
      onEvent: (event: EventEnvelope) => {
        const buffer = bufferRef.current;
        if (buffer === null) {
          return;
        }
        if (event.type === 'console.line') {
          const payload = asLinePayload(event.payload);
          if (payload !== null) {
            const line: ConsoleLine = {
              id: event.id,
              type: 'console.line',
              sequence: event.sequence,
              protocolVersion: WS_PROTOCOL_VERSION,
              timestamp: event.timestamp,
              payload,
            };
            if (buffer.add(toEntry(event, line))) {
              setEntries(buffer.entries());
            }
          }
        } else if (event.type === 'console.gap') {
          buffer.noteGap(gapDropped(event.payload));
          setGapCount(buffer.dropped());
        } else if (event.type === 'console.command.result') {
          const result = asCommandResult(event.payload);
          if (result !== null) {
            setLastResult(result);
            if (result.status === 'CONFIRMATION_REQUIRED' && result.confirmationToken) {
              setPendingConfirmation({
                token: result.confirmationToken,
                command: lastSentCommand.current,
              });
            } else if (result.status !== 'CONFIRMATION_REQUIRED') {
              setPendingConfirmation(null);
            }
          }
        }
      },
      onGap: () => setGapCount((current) => current + 1),
      onFatal: handleFatal,
    }),
    [handleFatal, socketFactory],
  );

  useEffect(() => {
    const client = new WebSocketClient(options);
    clientRef.current = client;
    client.subscribe(['console']);
    client.connect();
    return () => {
      client.disconnect();
      if (clientRef.current === client) {
        clientRef.current = null;
      }
    };
  }, [options]);

  const filtered = useMemo(
    () =>
      entries.filter((entry) =>
        matchesFilter(
          {
            id: entry.id,
            type: 'console.line',
            sequence: entry.sequence,
            protocolVersion: '1',
            timestamp: entry.timestamp,
            payload: {
              level: entry.level,
              message: entry.message,
              loggerName: entry.loggerName,
              threadName: entry.threadName,
              truncated: entry.truncated,
            },
          },
          filter,
        ),
      ),
    [entries, filter],
  );

  useEffect(() => {
    const list = listRef.current;
    if (!paused && list !== null) {
      list.scrollTop = list.scrollHeight;
    }
  }, [filtered.length, paused]);

  const start = Math.max(0, Math.floor(scrollTop / ROW_HEIGHT) - OVERSCAN);
  const end = Math.min(
    filtered.length,
    Math.ceil((scrollTop + VIEWPORT_HEIGHT) / ROW_HEIGHT) + OVERSCAN,
  );
  const visible = filtered.slice(start, end);
  const regexInvalid = filter.regex && filter.text.length > 0 && !isValidRegex(filter.text);

  function toggleLevel(level: string) {
    setFilter((current) => {
      const levels = new Set(current.levels);
      if (levels.has(level)) {
        levels.delete(level);
      } else {
        levels.add(level);
      }
      return { ...current, levels };
    });
  }

  function saveCurrentPreset() {
    const name = presetName.trim();
    if (name.length === 0) {
      return;
    }
    setPresets(savePreset(storage, name, filter));
    setPresetName('');
  }

  function copyLogs() {
    const text = formatEntriesForExport(selectedEntries());
    const clipboard = navigator.clipboard;
    if (clipboard !== undefined) {
      void clipboard.writeText(text).then(() => setCopied(true));
    }
  }

  function exportLogs() {
    const text = formatEntriesForExport(selectedEntries());
    const blob = new Blob([text], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = 'deploymc-console.log';
    anchor.click();
    URL.revokeObjectURL(url);
  }

  function selectedEntries(): readonly ConsoleEntry[] {
    return selected.size === 0 ? filtered : filtered.filter((entry) => selected.has(entry.id));
  }

  function submitCommand(confirmation?: string) {
    const client = clientRef.current;
    const trimmed = command.trim();
    if (client === null || trimmed.length === 0) {
      return;
    }
    const requestId = nextRequestId();
    if (client.sendFrame(consoleCommandFrame(requestId, trimmed, confirmation))) {
      history.add(trimmed);
      lastSentCommand.current = trimmed;
      if (confirmation !== undefined) {
        setCommand('');
      }
    }
  }

  function confirmCommand() {
    const pending = pendingConfirmation;
    const client = clientRef.current;
    if (pending === null || client === null) {
      return;
    }
    if (client.sendFrame(consoleCommandFrame(nextRequestId(), pending.command, pending.token))) {
      history.add(pending.command);
      setPendingConfirmation(null);
      setCommand('');
    }
  }

  const unavailable = state === 'fatal';

  return (
    <div aria-label={t(CONSOLE_KEYS.heading)}>
      <header>
        <h2>{t(CONSOLE_KEYS.heading)}</h2>
        <span role="status">
          {t(
            state === 'connected'
              ? 'events.status.connected'
              : state === 'connecting'
                ? 'events.status.connecting'
                : state === 'backoff'
                  ? 'events.status.backoff'
                  : state === 'fatal'
                    ? 'events.status.fatal'
                    : 'events.status.idle',
          )}
        </span>
      </header>
      {unavailable ? (
        <p role="alert">{t(CONSOLE_KEYS.unavailable)}</p>
      ) : (
        <>
          <div aria-label={t(CONSOLE_KEYS.filterLevel)}>
            {LEVELS.map((level) => (
              <label key={level}>
                <input
                  type="checkbox"
                  checked={filter.levels.has(level)}
                  onChange={() => toggleLevel(level)}
                />
                {level}
              </label>
            ))}
            <input
              aria-label={t(CONSOLE_KEYS.filterLogger)}
              placeholder={t(CONSOLE_KEYS.filterLogger)}
              value={filter.logger}
              onChange={(event) =>
                setFilter((current) => ({ ...current, logger: event.target.value }))
              }
            />
            <input
              aria-label={t(CONSOLE_KEYS.filterText)}
              placeholder={t(CONSOLE_KEYS.filterText)}
              value={filter.text}
              onChange={(event) =>
                setFilter((current) => ({ ...current, text: event.target.value }))
              }
            />
            <label>
              <input
                type="checkbox"
                checked={filter.regex}
                onChange={(event) =>
                  setFilter((current) => ({ ...current, regex: event.target.checked }))
                }
              />
              {t(CONSOLE_KEYS.filterRegex)}
            </label>
            {regexInvalid ? <span role="alert">{t(CONSOLE_KEYS.filterInvalidRegex)}</span> : null}
          </div>

          <div>
            <label>
              {t(CONSOLE_KEYS.presets)}
              <select
                aria-label={t(CONSOLE_KEYS.presets)}
                value=""
                onChange={(event) => {
                  const preset = presets.find((item) => item.name === event.target.value);
                  if (preset !== undefined) {
                    setFilter(preset.filter);
                  }
                }}
              >
                <option value="">{presets.length === 0 ? t(CONSOLE_KEYS.presetNone) : '-'}</option>
                {presets.map((preset) => (
                  <option key={preset.name} value={preset.name}>
                    {preset.name}
                  </option>
                ))}
              </select>
            </label>
            <input
              aria-label={t(CONSOLE_KEYS.presetName)}
              placeholder={t(CONSOLE_KEYS.presetName)}
              value={presetName}
              onChange={(event) => setPresetName(event.target.value)}
            />
            <button type="button" onClick={saveCurrentPreset}>
              {t(CONSOLE_KEYS.presetSave)}
            </button>
            <button
              type="button"
              onClick={() => setPresets(deletePreset(storage, presetName.trim()))}
              disabled={presetName.trim().length === 0}
            >
              {t(CONSOLE_KEYS.presetDelete)}
            </button>
          </div>

          <div>
            <button type="button" onClick={() => setPaused((current) => !current)}>
              {t(paused ? CONSOLE_KEYS.resume : CONSOLE_KEYS.pause)}
            </button>
            <button
              type="button"
              onClick={() => {
                bufferRef.current?.clear();
                setEntries([]);
                setGapCount(0);
                setSelected(new Set());
              }}
            >
              {t(CONSOLE_KEYS.clear)}
            </button>
            <button type="button" onClick={copyLogs}>
              {t(copied ? CONSOLE_KEYS.copied : CONSOLE_KEYS.copy)}
            </button>
            <button type="button" onClick={exportLogs}>
              {t(CONSOLE_KEYS.exportLog)}
            </button>
            {gapCount > 0 ? (
              <span role="status">{t(CONSOLE_KEYS.gap, { count: gapCount })}</span>
            ) : null}
          </div>

          <div
            ref={listRef}
            role="log"
            aria-live={paused ? 'off' : 'polite'}
            onScroll={(event) => setScrollTop(event.currentTarget.scrollTop)}
            style={{ height: VIEWPORT_HEIGHT, overflowY: 'auto', fontFamily: 'monospace' }}
          >
            {filtered.length === 0 ? (
              <p>{t(CONSOLE_KEYS.empty)}</p>
            ) : (
              <div style={{ height: filtered.length * ROW_HEIGHT, position: 'relative' }}>
                {visible.map((entry, index) => (
                  <div
                    key={entry.id}
                    data-testid="console-row"
                    onClick={() =>
                      setSelected((current) => {
                        const next = new Set(current);
                        if (next.has(entry.id)) {
                          next.delete(entry.id);
                        } else {
                          next.add(entry.id);
                        }
                        return next;
                      })
                    }
                    onDoubleClick={() =>
                      setExpandedId((current) => (current === entry.id ? null : entry.id))
                    }
                    style={{
                      position: 'absolute',
                      top: (start + index) * ROW_HEIGHT,
                      height: ROW_HEIGHT,
                      whiteSpace: 'nowrap',
                      overflow: 'hidden',
                      textOverflow: 'ellipsis',
                      backgroundColor: selected.has(entry.id) ? '#ddeeff' : undefined,
                      cursor: 'pointer',
                    }}
                  >
                    <span>{new Date(entry.timestamp).toLocaleTimeString()}</span>{' '}
                    <span>{entry.level}</span> <span>{entry.loggerName}</span>{' '}
                    {renderAnsi(firstLine(entry.message))}
                    {isMultiline(entry) ? (
                      <button
                        type="button"
                        aria-label={t(
                          expandedId === entry.id ? CONSOLE_KEYS.collapse : CONSOLE_KEYS.expand,
                        )}
                        onClick={(event) => {
                          event.stopPropagation();
                          setExpandedId((current) => (current === entry.id ? null : entry.id));
                        }}
                      >
                        {expandedId === entry.id ? '▾' : '▸'}
                      </button>
                    ) : null}
                  </div>
                ))}
              </div>
            )}
          </div>

          {expandedId !== null ? (
            <pre style={{ maxHeight: 160, overflow: 'auto' }}>
              {filtered.find((entry) => entry.id === expandedId)?.message ?? ''}
            </pre>
          ) : null}

          <div>
            <label>
              {t(CONSOLE_KEYS.command)}
              <input
                aria-label={t(CONSOLE_KEYS.command)}
                placeholder={t(CONSOLE_KEYS.commandPlaceholder)}
                value={command}
                onChange={(event) => setCommand(event.target.value)}
                onKeyDown={(event) => {
                  if (event.key === 'Enter') {
                    submitCommand();
                  }
                }}
              />
            </label>
            <button type="button" onClick={() => submitCommand()}>
              {t(CONSOLE_KEYS.commandSend)}
            </button>
            {command.length > 0 ? (
              <ul aria-label={t(CONSOLE_KEYS.commandSuggestions)}>
                {history.suggestions(command).map((suggestion) => (
                  <li key={suggestion}>
                    <button type="button" onClick={() => setCommand(suggestion)}>
                      {suggestion}
                    </button>
                  </li>
                ))}
              </ul>
            ) : null}
          </div>

          {pendingConfirmation !== null ? (
            <div role="alert">
              <p>{t(CONSOLE_KEYS.commandConfirmation)}</p>
              <button type="button" onClick={confirmCommand}>
                {t(CONSOLE_KEYS.commandConfirm)}
              </button>
              <button type="button" onClick={() => setPendingConfirmation(null)}>
                {t(CONSOLE_KEYS.commandCancel)}
              </button>
            </div>
          ) : null}

          {lastResult !== null ? (
            <p role="status">{t(CONSOLE_KEYS.commandResult, { status: lastResult.status })}</p>
          ) : null}
        </>
      )}
    </div>
  );
}
