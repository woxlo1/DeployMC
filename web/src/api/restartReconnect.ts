/**
 * Post-restart reconnection.
 *
 * Polls unauthenticated `/readyz` with bounded exponential backoff. No bearer token is accepted in
 * the URL or added to readiness requests. A restart is not reported verified until a caller supplies
 * a persisted deployment state of VERIFYING or SUCCEEDED.
 */

export const READYZ_PATH = '/readyz';
export const RESTART_VERIFIED_STATES = ['VERIFYING', 'SUCCEEDED'] as const;

export type PersistedRestartState = 'RESTARTING' | 'VERIFYING' | 'SUCCEEDED' | 'FAILED' | 'UNKNOWN';

export type RestartReconnectPhase =
  | 'waiting'
  | 'readyz'
  | 'verifying'
  | 'verified'
  | 'timed-out'
  | 'aborted';

export interface RestartReconnectProgress {
  readonly phase: RestartReconnectPhase;
  readonly attempt: number;
  readonly elapsedMs: number;
  readonly nextDelayMs: number;
  readonly serverReady: boolean;
  readonly transactionState: PersistedRestartState;
  readonly verified: boolean;
}

export type RestartTransactionStateProvider = () => Promise<PersistedRestartState | null>;

export interface RestartReconnectOptions {
  readonly fetch?: typeof globalThis.fetch;
  readonly transactionState?: RestartTransactionStateProvider;
  readonly sleep?: (ms: number) => Promise<void>;
  readonly now?: () => number;
  readonly onProgress?: (progress: RestartReconnectProgress) => void;
  readonly signal?: AbortSignal;
  readonly maxElapsedMs?: number;
  readonly initialDelayMs?: number;
  readonly maxDelayMs?: number;
  readonly readyzTimeoutMs?: number;
}

export const DEFAULT_RESTART_RECONNECT_MAX_ELAPSED_MS = 120_000;
export const DEFAULT_RESTART_RECONNECT_INITIAL_DELAY_MS = 250;
export const DEFAULT_RESTART_RECONNECT_MAX_DELAY_MS = 5_000;
export const DEFAULT_READYZ_TIMEOUT_MS = 5_000;

const MAX_ELAPSED_MS = 600_000;
const MAX_DELAY_MS = 60_000;
const MAX_READYZ_TIMEOUT_MS = 60_000;

function bounded(value: number | undefined, fallback: number, min: number, max: number): number {
  if (value === undefined || !Number.isFinite(value)) return fallback;
  return Math.max(min, Math.min(max, Math.floor(value)));
}

function defaultSleep(ms: number): Promise<void> {
  return new Promise((resolve) => {
    setTimeout(resolve, ms);
  });
}

async function readyzOnce(fetchImpl: typeof globalThis.fetch, timeoutMs: number): Promise<boolean> {
  // `/readyz` is the only readiness URL; no query, token, or bearer parameter is appended.
  const request = Promise.resolve()
    .then(() =>
      fetchImpl(READYZ_PATH, {
        method: 'GET',
        headers: { Accept: 'text/plain' },
        cache: 'no-store',
        credentials: 'same-origin',
      }),
    )
    .then(
      (response) => response.ok,
      () => false,
    );
  const timeout = new Promise<boolean>((resolve) => {
    setTimeout(() => resolve(false), timeoutMs);
  });
  return Promise.race([request, timeout]);
}

function normalizeTransactionState(value: PersistedRestartState | null): PersistedRestartState {
  if (
    value === 'RESTARTING' ||
    value === 'VERIFYING' ||
    value === 'SUCCEEDED' ||
    value === 'FAILED'
  ) {
    return value;
  }
  return 'UNKNOWN';
}

export async function reconnectAfterRestart(
  options: RestartReconnectOptions = {},
): Promise<RestartReconnectProgress> {
  const fetchImpl = options.fetch ?? globalThis.fetch;
  const sleep = options.sleep ?? defaultSleep;
  const now = options.now ?? Date.now;
  const maxElapsedMs = bounded(
    options.maxElapsedMs,
    DEFAULT_RESTART_RECONNECT_MAX_ELAPSED_MS,
    0,
    MAX_ELAPSED_MS,
  );
  const initialDelayMs = bounded(
    options.initialDelayMs,
    DEFAULT_RESTART_RECONNECT_INITIAL_DELAY_MS,
    0,
    MAX_DELAY_MS,
  );
  const maxDelayMs = Math.max(
    initialDelayMs,
    bounded(options.maxDelayMs, DEFAULT_RESTART_RECONNECT_MAX_DELAY_MS, 0, MAX_DELAY_MS),
  );
  const readyzTimeoutMs = bounded(
    options.readyzTimeoutMs,
    DEFAULT_READYZ_TIMEOUT_MS,
    1,
    MAX_READYZ_TIMEOUT_MS,
  );

  const startedAt = now();
  let attempt = 0;
  let lastProgress: RestartReconnectProgress = {
    phase: 'waiting',
    attempt: 0,
    elapsedMs: 0,
    nextDelayMs: 0,
    serverReady: false,
    transactionState: 'UNKNOWN',
    verified: false,
  };

  function publish(progress: RestartReconnectProgress): void {
    lastProgress = progress;
    options.onProgress?.(progress);
  }

  while (true) {
    if (options.signal?.aborted) {
      const progress: RestartReconnectProgress = {
        ...lastProgress,
        phase: 'aborted',
        elapsedMs: Math.max(0, now() - startedAt),
        verified: false,
      };
      publish(progress);
      return progress;
    }

    const elapsedMs = Math.max(0, now() - startedAt);
    if (elapsedMs >= maxElapsedMs) {
      const progress: RestartReconnectProgress = {
        ...lastProgress,
        phase: 'timed-out',
        elapsedMs,
        nextDelayMs: 0,
        verified: false,
      };
      publish(progress);
      return progress;
    }

    attempt += 1;
    const readyzTimeoutForAttempt = Math.max(
      1,
      Math.min(readyzTimeoutMs, maxElapsedMs - elapsedMs),
    );
    const serverReady = await readyzOnce(fetchImpl, readyzTimeoutForAttempt);
    let transactionState: PersistedRestartState = 'UNKNOWN';
    if (serverReady && options.transactionState !== undefined) {
      try {
        transactionState = normalizeTransactionState(await options.transactionState());
      } catch {
        transactionState = 'UNKNOWN';
      }
    }

    const verified =
      serverReady && RESTART_VERIFIED_STATES.some((state) => state === transactionState);
    const currentElapsedMs = Math.max(0, now() - startedAt);
    const nextDelayMs = verified
      ? 0
      : Math.min(maxDelayMs, initialDelayMs * 2 ** Math.max(0, attempt - 1));

    const progress: RestartReconnectProgress = {
      phase: verified
        ? 'verified'
        : serverReady
          ? transactionState === 'UNKNOWN'
            ? 'readyz'
            : 'verifying'
          : 'waiting',
      attempt,
      elapsedMs: currentElapsedMs,
      nextDelayMs,
      serverReady,
      transactionState,
      verified,
    };
    publish(progress);

    if (verified) return progress;
    if (currentElapsedMs >= maxElapsedMs) {
      const timedOut: RestartReconnectProgress = {
        ...progress,
        phase: 'timed-out',
        nextDelayMs: 0,
        verified: false,
      };
      publish(timedOut);
      return timedOut;
    }

    const remainingMs = Math.max(0, maxElapsedMs - currentElapsedMs);
    await sleep(Math.min(nextDelayMs, remainingMs));
  }
}
