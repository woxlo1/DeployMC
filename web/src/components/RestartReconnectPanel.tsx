import { useEffect, useState } from 'react';
import {
  reconnectAfterRestart,
  type PersistedRestartState,
  type RestartReconnectProgress,
} from '../api/restartReconnect';
import type { Translator } from '../i18n';

export interface RestartReconnectPanelProps {
  readonly t: Translator;
  readonly active: boolean;
  readonly transactionState?: () => Promise<PersistedRestartState | null>;
  readonly maxElapsedMs?: number;
}

const INITIAL: RestartReconnectProgress = {
  phase: 'waiting',
  attempt: 0,
  elapsedMs: 0,
  nextDelayMs: 0,
  serverReady: false,
  transactionState: 'UNKNOWN',
  verified: false,
};

function phaseKey(progress: RestartReconnectProgress): string {
  if (progress.verified) return 'restart.reconnect.phase.verified';
  switch (progress.phase) {
    case 'readyz':
      return 'restart.reconnect.phase.readyz';
    case 'verifying':
      return 'restart.reconnect.phase.verifying';
    case 'timed-out':
      return 'restart.reconnect.phase.timedOut';
    case 'aborted':
      return 'restart.reconnect.phase.aborted';
    default:
      return 'restart.reconnect.phase.waiting';
  }
}

/** Progress UI for RESTARTING. It never claims verified restart from readiness alone. */
export function RestartReconnectPanel({
  t,
  active,
  transactionState,
  maxElapsedMs,
}: RestartReconnectPanelProps) {
  const [progress, setProgress] = useState<RestartReconnectProgress>(INITIAL);

  useEffect(() => {
    if (!active) {
      setProgress(INITIAL);
      return undefined;
    }
    const controller = new AbortController();
    setProgress(INITIAL);
    void reconnectAfterRestart({
      signal: controller.signal,
      transactionState,
      maxElapsedMs,
      onProgress: setProgress,
    });
    return () => controller.abort();
  }, [active, transactionState, maxElapsedMs]);

  return (
    <section
      className="app__panel restart-reconnect"
      aria-labelledby="restart-reconnect-heading"
      aria-busy={active && !progress.verified && progress.phase !== 'timed-out'}
    >
      <h2 id="restart-reconnect-heading">{t('restart.reconnect.heading')}</h2>
      <p
        role="status"
        aria-live="polite"
        data-phase={progress.phase}
        data-verified={progress.verified}
      >
        {t(phaseKey(progress))}
      </p>
      <dl>
        <div>
          <dt>{t('restart.reconnect.attempt')}</dt>
          <dd>{progress.attempt}</dd>
        </div>
        <div>
          <dt>{t('restart.reconnect.elapsed')}</dt>
          <dd>{progress.elapsedMs}</dd>
        </div>
        <div>
          <dt>{t('restart.reconnect.nextRetry')}</dt>
          <dd>{progress.nextDelayMs}</dd>
        </div>
        <div>
          <dt>{t('restart.reconnect.serverReady')}</dt>
          <dd>{t(progress.serverReady ? 'restart.reconnect.yes' : 'restart.reconnect.no')}</dd>
        </div>
        <div>
          <dt>{t('restart.reconnect.transactionState')}</dt>
          <dd data-transaction-state={progress.transactionState}>{progress.transactionState}</dd>
        </div>
      </dl>
      {!progress.verified && <p>{t('restart.reconnect.notVerified')}</p>}
    </section>
  );
}
