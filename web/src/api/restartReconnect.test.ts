import { describe, expect, it, vi } from 'vitest';
import {
  READYZ_PATH,
  reconnectAfterRestart,
  type RestartReconnectProgress,
} from './restartReconnect';

function readyFetch() {
  return vi.fn<typeof globalThis.fetch>(async () => ({ ok: true }) as Response);
}

describe('restart reconnect', () => {
  it('polls unauthenticated /readyz with bounded exponential backoff', async () => {
    const fetch = readyFetch();
    const progress: RestartReconnectProgress[] = [];
    let time = 0;
    const transactionState = vi.fn(async () => 'RESTARTING' as const);

    const result = await reconnectAfterRestart({
      fetch,
      transactionState,
      sleep: async (ms) => {
        time += ms;
      },
      now: () => time,
      maxElapsedMs: 10_000,
      initialDelayMs: 100,
      maxDelayMs: 250,
      readyzTimeoutMs: 1_000,
      onProgress: (value) => progress.push(value),
    });

    // Attempts stop at max elapsed; no restart success is claimed from readiness.
    expect(result.verified).toBe(false);
    expect(result.phase).toBe('timed-out');
    expect(result.serverReady).toBe(true);
    expect(result.transactionState).toBe('RESTARTING');
    expect(progress.map((value) => value.nextDelayMs).slice(0, 4)).toEqual([100, 200, 250, 250]);
    expect(fetch.mock.calls.length).toBeGreaterThan(1);
    for (const call of fetch.mock.calls) {
      expect(call[0]).toBe(READYZ_PATH);
      expect(call[0]).toBe('/readyz');
      expect(call[0]).not.toContain('token');
      expect(call[0]).not.toContain('Bearer');
      const init = call[1];
      expect(init?.headers).toEqual({ Accept: 'text/plain' });
      expect(init?.headers).not.toHaveProperty('Authorization');
    }
  });

  it('never claims verified restart from readyz alone', async () => {
    const result = await reconnectAfterRestart({
      fetch: readyFetch(),
      sleep: async () => {},
      now: () => 0,
      maxElapsedMs: 0,
    });

    expect(result.serverReady).toBe(false);
    expect(result.verified).toBe(false);
    expect(result.phase).not.toBe('verified');
  });

  it.each(['VERIFYING', 'SUCCEEDED'] as const)(
    'reports verified only after persisted %s state',
    async (state) => {
      const fetch = readyFetch();
      const result = await reconnectAfterRestart({
        fetch,
        transactionState: async () => state,
        sleep: async () => {},
        now: () => 0,
      });

      expect(result.serverReady).toBe(true);
      expect(result.transactionState).toBe(state);
      expect(result.verified).toBe(true);
      expect(result.phase).toBe('verified');
      expect(result.nextDelayMs).toBe(0);
      expect(fetch).toHaveBeenCalledWith(
        '/readyz',
        expect.objectContaining({ method: 'GET', cache: 'no-store' }),
      );
    },
  );

  it('treats a missing persisted transaction state as not verified', async () => {
    const result = await reconnectAfterRestart({
      fetch: readyFetch(),
      transactionState: async () => null,
      sleep: async () => {},
      now: () => 0,
      maxElapsedMs: 0,
    });

    expect(result.verified).toBe(false);
    expect(result.transactionState).toBe('UNKNOWN');
  });
});
