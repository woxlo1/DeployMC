import { afterEach, describe, expect, it, vi } from 'vitest';
import { createLintWorker } from './worker';

class FakeWorker {
  static last: FakeWorker | null = null;

  readonly requests: unknown[] = [];
  onmessage: ((event: MessageEvent) => void) | null = null;
  onerror: ((event: ErrorEvent) => void) | null = null;

  constructor() {
    FakeWorker.last = this;
  }

  postMessage(message: unknown): void {
    this.requests.push(message);
  }

  terminate(): void {
    this.requests.length = 0;
  }

  emit(data: unknown): void {
    this.onmessage?.({ data } as MessageEvent);
  }

  fail(): void {
    this.onerror?.({} as ErrorEvent);
  }
}

afterEach(() => {
  vi.unstubAllGlobals();
  FakeWorker.last = null;
});

describe('editor lint worker', () => {
  it('falls back to the local lint when Worker is unavailable', async () => {
    vi.stubGlobal('Worker', undefined);
    const client = createLintWorker();
    expect(client.usesWorker).toBe(false);
    await expect(client.lint('value: [1\n', 'yaml')).resolves.toEqual([
      { code: 'editor.lint.bracket', line: 1, column: 8, offset: 7 },
    ]);
    expect(() => client.dispose()).not.toThrow();
  });

  it('uses a same-origin module worker and validates its response', async () => {
    vi.stubGlobal('Worker', FakeWorker as unknown as typeof Worker);
    const client = createLintWorker();
    const fake = FakeWorker.last;
    expect(client.usesWorker).toBe(true);
    expect(fake).not.toBeNull();

    const promise = client.lint('{"a": 1}', 'json');
    expect(fake?.requests).toEqual([{ id: 1, text: '{"a": 1}', language: 'json' }]);
    fake?.emit({ id: 1, findings: [] });
    await expect(promise).resolves.toEqual([]);

    const fallback = client.lint('value: [1\n', 'yaml');
    fake?.emit({ id: 2, findings: [{ code: 'BAD' }] });
    await expect(fallback).resolves.toEqual([
      { code: 'editor.lint.bracket', line: 1, column: 8, offset: 7 },
    ]);
    client.dispose();
  });

  it('settles pending requests locally after a worker error', async () => {
    vi.stubGlobal('Worker', FakeWorker as unknown as typeof Worker);
    const client = createLintWorker();
    const promise = client.lint('value: [1\n', 'yaml');
    FakeWorker.last?.fail();
    await expect(promise).resolves.toEqual([
      { code: 'editor.lint.bracket', line: 1, column: 8, offset: 7 },
    ]);
  });
});
