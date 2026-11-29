import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { App } from '../App';
import { queryCache } from '../api/queryCache';
import type { SnapshotId } from '../api/generated';
import { routeHash } from '../app/routes';
import type { WebSocketLike } from '../events/socket';

const TOKEN = 'wp45-ui-fake-token';
const PATH = 'plugins/example.yml';
const REVISION = `sha256:${'a'.repeat(64)}`;
const LIVE_REVISION = `sha256:${'b'.repeat(64)}`;
const REQUEST_ID = 'req_snapshot_ui01';
const ALL_PERMISSIONS = [
  'server.read',
  'files.read',
  'files.write',
  'snapshots.read',
  'snapshots.restore',
];

class FakeSocket implements WebSocketLike {
  readyState = 0;
  onopen: (() => void) | null = null;
  onmessage: ((event: { data: string }) => void) | null = null;
  onerror: (() => void) | null = null;
  onclose: ((event: { code: number; reason: string; wasClean: boolean }) => void) | null = null;

  constructor(readonly url: string) {}

  close(code = 1000, reason = 'client-disconnect'): void {
    this.readyState = 3;
    this.onclose?.({ code, reason, wasClean: code === 1000 });
  }

  send(data: string): void {
    void data;
  }
}

interface RecordedCall {
  readonly url: string;
  readonly init: RequestInit | undefined;
}

function snapshotId(seed: string): SnapshotId {
  return `snap_${seed
    .replace(/[^0-9a-z]/g, 'a')
    .padEnd(26, 'a')
    .slice(0, 26)}`;
}

const NEW_ID = snapshotId('newest');
const OLD_ID = snapshotId('oldest');

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json', 'X-Request-Id': REQUEST_ID },
  });
}

function problem(status: number, code: string): Response {
  return new Response(
    JSON.stringify({
      type: 'urn:deploymc:error:test',
      title: 'Closed problem title',
      status,
      code,
      requestId: 'req_snapshot_err01',
      detail: 'Do not render this server prose',
    }),
    {
      status,
      headers: {
        'Content-Type': 'application/problem+json',
        'X-Request-Id': 'req_snapshot_err01',
      },
    },
  );
}

function identity() {
  return {
    schemaVersion: '1.0',
    identity: { id: 'owner', kind: 'token' },
    roles: ['admin'],
    permissions: ALL_PERMISSIONS,
  };
}

function record(id: SnapshotId, createdAt: string) {
  return {
    id,
    capture: 'capture-1',
    path: PATH,
    kind: 'file',
    hash: REVISION,
    size: 12,
    mode: '0644',
    createdAt,
    actor: 'owner',
    reason: 'edit',
    deploymentId: null,
    parent: null,
    pluginMetadata:
      id === NEW_ID
        ? { name: 'Example', version: '1.0.0', 'descriptor-summary': 'api: 1.20' }
        : null,
  };
}

function contentInfo() {
  return { size: 12, sha256: REVISION };
}

function diffPayload(includeJar: boolean) {
  return {
    a: NEW_ID,
    b: OLD_ID,
    status: 'changed',
    strategy: includeJar ? 'jar-metadata' : 'line',
    before: contentInfo(),
    after: contentInfo(),
    notes: includeJar ? [] : ['diff.line-ending'],
    lineHunks: includeJar
      ? []
      : [
          {
            oldStart: 1,
            oldLines: 2,
            newStart: 1,
            newLines: 2,
            lines: [
              { kind: 'context', oldLine: 1, newLine: 1, text: 'same: value', ending: 'LF' },
              { kind: 'removed', oldLine: 2, newLine: null, text: 'old: value', ending: 'LF' },
              { kind: 'added', oldLine: null, newLine: 2, text: 'new: value', ending: 'LF' },
            ],
          },
        ],
    wordDiffs: [],
    semanticChanges: [],
    jarMetadata: includeJar
      ? {
          hashChanged: true,
          sizeDelta: -4,
          entriesAdded: ['plugin.yml'],
          entriesRemoved: ['old.txt'],
          descriptors: [
            {
              name: 'plugin.yml',
              status: 'changed',
              fieldChanges: [],
              dependencyChanges: [{ name: 'example-lib', kind: 'scope-changed', scope: 'compile' }],
            },
          ],
        }
      : null,
  };
}

function liveFileList(revision: string | null) {
  return {
    path: 'plugins',
    items: [
      {
        path: PATH,
        kind: 'file',
        size: 12,
        revision: revision === null ? null : `"${revision}"`,
        lastModified: '2026-11-28T00:00:00Z',
      },
    ],
    nextCursor: null,
    total: 1,
  };
}

describe('snapshot history UI', () => {
  let calls: RecordedCall[];
  let liveRevision: string | null;
  let includeJar: boolean;
  let diffStatus: number;
  let restoreStatus: number;

  beforeEach(() => {
    window.localStorage.clear();
    queryCache.clear();
    document.documentElement.lang = 'en';
    window.location.hash = routeHash('identity');
    calls = [];
    liveRevision = LIVE_REVISION;
    includeJar = false;
    diffStatus = 200;
    restoreStatus = 200;

    vi.stubGlobal(
      'fetch',
      vi.fn(async (input: RequestInfo | URL, init?: RequestInit): Promise<Response> => {
        const url = String(input);
        const method = init?.method ?? 'GET';
        calls.push({ url, init });

        if (url === '/api/v1/me') {
          return json(identity());
        }
        if (method === 'GET' && url.startsWith('/api/v1/snapshots?')) {
          return json({
            path: PATH,
            items: [record(NEW_ID, '2026-11-28T01:02:03Z'), record(OLD_ID, '2026-11-27T01:02:03Z')],
            nextCursor: null,
            total: 2,
          });
        }
        if (method === 'GET' && url.startsWith('/api/v1/snapshots/diff?')) {
          return diffStatus === 200
            ? json(diffPayload(includeJar))
            : problem(diffStatus, 'snapshots.forbidden');
        }
        if (method === 'GET' && url.startsWith('/api/v1/files?')) {
          return liveRevision === null
            ? problem(404, 'files.not-found')
            : json(liveFileList(liveRevision));
        }
        if (method === 'POST' && url === `/api/v1/snapshots/${OLD_ID}/restore`) {
          return restoreStatus === 200
            ? json({ restoredSnapshotId: OLD_ID, preRestoreSnapshotId: NEW_ID })
            : problem(restoreStatus, 'snapshots.conflict');
        }
        throw new Error(`Unexpected request: ${method} ${url}`);
      }),
    );
  });

  afterEach(() => {
    cleanup();
    queryCache.clear();
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  function socketFactory(): FakeSocket {
    return new FakeSocket('/api/v1/ws');
  }

  async function signInAndOpenHistory(): Promise<void> {
    render(<App socketFactory={socketFactory} />);
    fireEvent.change(screen.getByLabelText('Bearer token'), {
      target: { value: TOKEN },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Use token' }));
    await waitFor(() => expect(screen.getByText('owner')).toBeInTheDocument());
    window.location.hash = routeHash('snapshots');
    await waitFor(() =>
      expect(screen.getByRole('heading', { name: 'Snapshot history' })).toBeInTheDocument(),
    );
  }

  async function loadHistory(path: string = PATH): Promise<void> {
    fireEvent.change(screen.getByRole('textbox', { name: 'Sandbox-relative path' }), {
      target: { value: path },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Load history' }));
    await waitFor(() =>
      expect(
        within(screen.getByRole('list', { name: 'Snapshot timeline' })).getAllByRole('listitem'),
      ).toHaveLength(2),
    );
  }

  async function compare(mode = 'auto'): Promise<void> {
    fireEvent.change(screen.getByRole('combobox', { name: 'Comparison mode' }), {
      target: { value: mode },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Compare' }));
    await waitFor(() =>
      expect(screen.getByRole('heading', { name: 'Comparison result' })).toBeInTheDocument(),
    );
  }

  it('shows the timeline with actor, time, reason, and plugin metadata', async () => {
    await signInAndOpenHistory();
    await loadHistory();

    const timeline = screen.getByRole('list', { name: 'Snapshot timeline' });
    expect(timeline).toHaveTextContent(NEW_ID);
    expect(timeline).toHaveTextContent('Actor: owner');
    expect(timeline).toHaveTextContent(/Captured: .*2026.*/);
    expect(timeline).toHaveTextContent('Reason: Edit');
    expect(timeline).toHaveTextContent('Plugin metadata: Example · 1.0.0 · api: 1.20');
    expect(document.body.textContent).not.toContain(TOKEN);
    const listed = calls.find((call) => call.url.startsWith('/api/v1/snapshots?'));
    expect(listed?.url).toBe(`/api/v1/snapshots?path=${encodeURIComponent(PATH)}&limit=50`);
    expect(new Headers(listed?.init?.headers).get('Authorization')).toBe(`Bearer ${TOKEN}`);
  });

  it('compares any two snapshots in both layouts without exposing the token', async () => {
    await signInAndOpenHistory();
    await loadHistory();
    fireEvent.change(screen.getByRole('combobox', { name: 'Before' }), {
      target: { value: NEW_ID },
    });
    fireEvent.change(screen.getByRole('combobox', { name: 'After' }), {
      target: { value: OLD_ID },
    });
    await compare();

    expect(screen.getByText('Line diff')).toBeInTheDocument();
    expect(screen.getByText('Line endings differ between the two snapshots.')).toBeInTheDocument();
    const removed = document.querySelector('tr[data-kind="removed"]');
    expect(removed).toHaveTextContent('old: value');
    expect(removed).toHaveTextContent('Removed line');
    expect(document.body.textContent).not.toContain(TOKEN);
    const diffCall = calls.find((call) => call.url.startsWith('/api/v1/snapshots/diff?'));
    expect(diffCall?.url).toBe(`/api/v1/snapshots/diff?a=${NEW_ID}&b=${OLD_ID}&mode=auto`);

    fireEvent.change(screen.getByRole('combobox', { name: 'Diff layout' }), {
      target: { value: 'inline' },
    });
    expect(document.querySelectorAll('.snapshot-history__inline-row')).toHaveLength(3);
    expect(screen.getByText('new: value')).toBeInTheDocument();
    expect(
      document.querySelector('.snapshot-history__inline-row[data-kind="context"]'),
    ).toHaveTextContent('Unchanged line');
  });

  it('renders JAR metadata changes through the catalog view', async () => {
    includeJar = true;
    await signInAndOpenHistory();
    await loadHistory();
    await compare('jar');

    expect(screen.getByRole('heading', { name: 'JAR metadata changes' })).toBeInTheDocument();
    expect(screen.getAllByText('plugin.yml').length).toBeGreaterThan(0);
    expect(screen.getByText(/example-lib/)).toBeInTheDocument();
    const diffCall = calls.find((call) => call.url.startsWith('/api/v1/snapshots/diff?'));
    expect(diffCall?.url).toContain('mode=jar');
  });

  it('restores after confirmation with the live revision as If-Match', async () => {
    await signInAndOpenHistory();
    await loadHistory();
    fireEvent.click(screen.getByRole('button', { name: `Restore ${OLD_ID}` }));

    const dialog = screen.getByRole('dialog');
    expect(dialog).toHaveTextContent(`Restore snapshot ${OLD_ID} to ${PATH}?`);
    fireEvent.click(within(dialog).getByRole('button', { name: 'Restore snapshot' }));

    await waitFor(() =>
      expect(
        screen.getByText('Snapshot restored; the previous state was captured.'),
      ).toBeInTheDocument(),
    );
    const restoreCall = calls.find((call) => call.url === `/api/v1/snapshots/${OLD_ID}/restore`);
    expect(restoreCall?.init?.method).toBe('POST');
    expect(new Headers(restoreCall?.init?.headers).get('If-Match')).toBe(LIVE_REVISION);
    expect(document.body.textContent).not.toContain(TOKEN);
  });

  it('omits If-Match when the target is absent and pins absence on the server', async () => {
    liveRevision = null;
    await signInAndOpenHistory();
    await loadHistory();
    fireEvent.click(screen.getByRole('button', { name: `Restore ${OLD_ID}` }));
    fireEvent.click(
      within(screen.getByRole('dialog')).getByRole('button', { name: 'Restore snapshot' }),
    );

    await waitFor(() =>
      expect(calls.some((call) => call.url === `/api/v1/snapshots/${OLD_ID}/restore`)).toBe(true),
    );
    const restoreCall = calls.find((call) => call.url === `/api/v1/snapshots/${OLD_ID}/restore`);
    expect(new Headers(restoreCall?.init?.headers).has('If-Match')).toBe(false);
  });

  it('shows closed conflict and denial messages without server prose', async () => {
    restoreStatus = 409;
    diffStatus = 403;
    await signInAndOpenHistory();
    await loadHistory();
    fireEvent.click(screen.getByRole('button', { name: `Restore ${OLD_ID}` }));
    fireEvent.click(
      within(screen.getByRole('dialog')).getByRole('button', { name: 'Restore snapshot' }),
    );

    await waitFor(() =>
      expect(
        screen.getByText('The target changed before the restore completed.'),
      ).toBeInTheDocument(),
    );
    fireEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Cancel' }));
    fireEvent.click(screen.getByRole('button', { name: 'Compare' }));
    await waitFor(() =>
      expect(screen.getByText('This snapshot operation is not permitted.')).toBeInTheDocument(),
    );
    expect(screen.queryByRole('heading', { name: 'Comparison result' })).not.toBeInTheDocument();
    expect(document.body.textContent).not.toContain('Do not render this server prose');
  });

  it('rejects traversal input before any history request', async () => {
    await signInAndOpenHistory();

    fireEvent.change(screen.getByRole('textbox', { name: 'Sandbox-relative path' }), {
      target: { value: '../secret' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Load history' }));

    expect(
      screen.getByText('Use a sandbox-relative path without traversal or host separators.'),
    ).toBeInTheDocument();
    expect(calls.some((call) => call.url.startsWith('/api/v1/snapshots?'))).toBe(false);
  });
});
