import { describe, expect, it, vi } from 'vitest';
import { WebSocketClient, type WebSocketLike } from './socket';

const MIN_BACKOFF_MS = 10;
const MAX_BACKOFF_MS = 40;
const MAX_ATTEMPTS = 5;
const STORM_CYCLES = 100;

interface ScheduledJob {
  readonly callback: () => void;
  readonly delayMs: number;
  cancelled: boolean;
  done: boolean;
}

function createScheduler() {
  const jobs: ScheduledJob[] = [];
  const overlaps: number[] = [];
  return {
    schedule: (callback: () => void, delayMs: number) => {
      // The client must cancel the previous reconnect before scheduling the next one.
      overlaps.push(jobs.filter((job) => !job.cancelled && !job.done).length);
      const job: ScheduledJob = { callback, delayMs, cancelled: false, done: false };
      jobs.push(job);
      return () => {
        job.cancelled = true;
      };
    },
    pending: () => jobs.filter((job) => !job.cancelled && !job.done),
    delays: () => jobs.map((job) => job.delayMs),
    overlaps: () => overlaps.slice(),
    runNext: () => {
      const job = jobs.find((entry) => !entry.cancelled && !entry.done);
      if (job === undefined) {
        throw new Error('no scheduled reconnect');
      }
      job.done = true;
      job.callback();
      return job.delayMs;
    },
  };
}

class FakeSocket implements WebSocketLike {
  readyState = 0;
  onopen: (() => void) | null = null;
  onmessage: ((event: { data: string }) => void) | null = null;
  onerror: (() => void) | null = null;
  onclose: ((event: { code: number; reason: string; wasClean: boolean }) => void) | null = null;
  readonly sent: string[] = [];

  constructor(readonly url: string) {}

  /** Fails the connection without ever reaching OPEN, like an unreachable server. */
  fail(code = 1006, reason = 'network'): void {
    this.readyState = 3;
    this.onerror?.();
    this.onclose?.({ code, reason, wasClean: false });
  }

  close(code = 1000, reason = 'client-disconnect'): void {
    this.readyState = 3;
    this.onclose?.({ code, reason, wasClean: code === 1000 });
  }

  send(data: string): void {
    this.sent.push(data);
  }
}

function createClient(scheduler: ReturnType<typeof createScheduler>) {
  const sockets: FakeSocket[] = [];
  const states: string[] = [];
  const onFatal = vi.fn();
  const client = new WebSocketClient({
    socketFactory: (url) => {
      const socket = new FakeSocket(url);
      sockets.push(socket);
      return socket;
    },
    schedule: scheduler.schedule,
    minBackoffMs: MIN_BACKOFF_MS,
    maxBackoffMs: MAX_BACKOFF_MS,
    maxAttempts: MAX_ATTEMPTS,
    onStateChange: (state) => states.push(state),
    onFatal,
  });
  return { client, sockets, states, onFatal };
}

describe('WebSocketClient reconnect storm', () => {
  it('bounds 100 rapid failure cycles to the attempt budget', () => {
    const scheduler = createScheduler();
    const { client, sockets, states, onFatal } = createClient(scheduler);

    client.connect();
    sockets[0]!.fail();

    let reconnects = 0;
    let maxPending = 0;
    for (let cycle = 0; cycle < STORM_CYCLES; cycle += 1) {
      maxPending = Math.max(maxPending, scheduler.pending().length);
      if (scheduler.pending().length === 0) {
        continue;
      }
      scheduler.runNext();
      reconnects += 1;
      sockets[sockets.length - 1]!.fail();
      maxPending = Math.max(maxPending, scheduler.pending().length);
    }

    expect(reconnects).toBe(MAX_ATTEMPTS);
    expect(sockets).toHaveLength(1 + MAX_ATTEMPTS);
    expect(client.getState()).toMatchObject({ state: 'fatal' });
    expect(states[states.length - 1]).toBe('fatal');
    expect(onFatal).toHaveBeenCalledWith(0, 'max-attempts');
    expect(maxPending).toBe(1);
    expect(scheduler.overlaps().every((count) => count === 0)).toBe(true);
    expect(scheduler.delays().every((delay) => delay <= MAX_BACKOFF_MS)).toBe(true);
    expect(scheduler.delays()).toEqual([10, 20, 40, 40, 40]);
    expect(scheduler.pending()).toHaveLength(0);
  });

  it('cancels a pending reconnect on disconnect and ignores its callback', () => {
    const scheduler = createScheduler();
    const { client, sockets } = createClient(scheduler);

    client.connect();
    sockets[0]!.fail();
    const [pending] = scheduler.pending();
    expect(pending).toBeDefined();

    client.disconnect();
    expect(scheduler.pending()).toHaveLength(0);
    expect(client.getState().state).toBe('idle');

    const created = sockets.length;
    pending?.callback();
    expect(sockets).toHaveLength(created);
    expect(client.getState().state).toBe('idle');
    expect(scheduler.pending()).toHaveLength(0);
  });
});
