import { useEffect, useMemo, useRef, useState } from 'react';
import {
  MAX_PRESENCE_REPORTS,
  parsePresenceReport,
  summarizePresence,
  type PresenceReport,
} from '../editor/presence';
import { WebSocketClient, type EventEnvelope, type SocketFactory } from '../events/socket';
import type { Translator } from '../i18n';
import { EDITOR_KEYS } from '../i18n/keys';

interface EditorPresenceProps {
  readonly path: string;
  readonly t: Translator;
  readonly socketFactory?: SocketFactory;
}

/**
 * Displays only bounded presence counts for the open file. The WebSocket payload is parsed before
 * state, and no display name or raw event text is rendered.
 */
export function EditorPresence({ path, t, socketFactory }: EditorPresenceProps) {
  const [reports, setReports] = useState<ReadonlyMap<string, PresenceReport>>(new Map());
  const pathRef = useRef(path);
  pathRef.current = path;

  useEffect(() => {
    setReports(new Map());
  }, [path]);

  const options = useMemo(
    () => ({
      socketFactory,
      onEvent: (event: EventEnvelope) => {
        if (event.type !== 'presence.changed') {
          return;
        }
        const report = parsePresenceReport(event.payload);
        if (report === null || report.path !== pathRef.current) {
          return;
        }
        setReports((previous) => {
          if (previous.get(event.id)?.state === report.state) {
            return previous;
          }
          const next = new Map(previous);
          next.set(event.id, report);
          while (next.size > MAX_PRESENCE_REPORTS) {
            const oldest = next.keys().next().value;
            if (oldest === undefined) {
              break;
            }
            next.delete(oldest);
          }
          return next;
        });
      },
    }),
    [socketFactory],
  );

  useEffect(() => {
    if (socketFactory === undefined && typeof WebSocket === 'undefined') {
      return;
    }
    const client = new WebSocketClient(options);
    client.subscribe(['presence']);
    client.connect();
    return () => client.disconnect();
  }, [options, socketFactory]);

  const summary = useMemo(() => summarizePresence(reports.values()), [reports]);

  return (
    <section className="editor__presence" aria-label={t(EDITOR_KEYS.presenceLabel, { count: 0 })}>
      <p>
        {summary.total === 0
          ? t(EDITOR_KEYS.presenceNone)
          : t(EDITOR_KEYS.presenceLabel, { count: summary.total })}
      </p>
      {summary.viewing === 0 ? null : (
        <p>{t(EDITOR_KEYS.presenceViewing, { count: summary.viewing })}</p>
      )}
      {summary.editing === 0 ? null : (
        <p>{t(EDITOR_KEYS.presenceEditing, { count: summary.editing })}</p>
      )}
      {summary.idle === 0 ? null : <p>{t(EDITOR_KEYS.presenceIdle, { count: summary.idle })}</p>}
    </section>
  );
}
