import { afterEach, describe, expect, it, vi } from 'vitest';
import type { SnapshotId } from './generated';
import {
  MAX_DIFF_TEXT_BYTES,
  diffSnapshotIds,
  listSnapshotsPage,
  readLiveRevision,
  restoreSnapshotId,
} from './history';

const TOKEN = 'wp45-fake-token-27bc';
const PATH = 'plugins/example.yml';
const REVISION = `sha256:${'a'.repeat(64)}`;
const PARENT_REVISION = `sha256:${'b'.repeat(64)}`;
const REQUEST_ID = 'req_history_test01';

function snapshotId(seed: string): SnapshotId {
  return `snap_${seed
    .replace(/[^0-9a-z]/g, 'a')
    .padEnd(26, 'a')
    .slice(0, 26)}`;
}

const NEW_ID = snapshotId('newest');
const OLD_ID = snapshotId('oldest');

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json', 'X-Request-Id': REQUEST_ID },
  });
}

function record(id: SnapshotId, overrides: Record<string, unknown> = {}) {
  return {
    id,
    capture: 'capture-1',
    path: PATH,
    kind: 'file',
    hash: REVISION,
    size: 12,
    mode: '0644',
    createdAt: '2026-11-28T01:02:03Z',
    actor: 'owner',
    reason: 'edit',
    deploymentId: null,
    parent: null,
    pluginMetadata: null,
    ...overrides,
  };
}

function contentInfo() {
  return { size: 12, sha256: REVISION };
}

function diff(a: SnapshotId, b: SnapshotId, overrides: Record<string, unknown> = {}) {
  return {
    a,
    b,
    status: 'changed',
    strategy: 'line',
    before: contentInfo(),
    after: contentInfo(),
    notes: ['diff.line-ending'],
    lineHunks: [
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
    jarMetadata: null,
    ...overrides,
  };
}

function fileEntry(revision: string | null = `"${PARENT_REVISION}"`) {
  return { path: PATH, kind: 'file', size: 12, revision, lastModified: '2026-11-28T00:00:00Z' };
}

afterEach(() => {
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
});

describe('snapshot history boundary', () => {
  it('lists bounded snapshot metadata and keeps the opaque cursor', async () => {
    const fetchImpl = vi.fn().mockResolvedValue(
      jsonResponse({
        path: PATH,
        items: [record(NEW_ID)],
        nextCursor: 'cursor-1',
        total: 2,
      }),
    );
    vi.stubGlobal('fetch', fetchImpl);

    const page = await listSnapshotsPage(TOKEN, PATH, { limit: 25 });

    expect(page).toMatchObject({
      path: PATH,
      nextCursor: 'cursor-1',
      total: 2,
      items: [{ id: NEW_ID, actor: 'owner', reason: 'edit', kind: 'file' }],
    });
    const [url, init] = fetchImpl.mock.calls[0] as [string, RequestInit];
    expect(url).toBe('/api/v1/snapshots?path=plugins%2Fexample.yml&limit=25');
    expect((init.headers as Headers).get('Authorization')).toBe(`Bearer ${TOKEN}`);
  });

  it('rejects unsafe paths and malformed records before using a response', async () => {
    const fetchImpl = vi.fn();
    vi.stubGlobal('fetch', fetchImpl);

    await expect(listSnapshotsPage(TOKEN, '../secret')).rejects.toMatchObject({
      reason: 'invalid-response',
    });
    expect(fetchImpl).not.toHaveBeenCalled();

    fetchImpl.mockResolvedValueOnce(
      jsonResponse({
        path: PATH,
        items: [record('snap_bad')],
        nextCursor: null,
      }),
    );
    await expect(listSnapshotsPage(TOKEN, PATH)).rejects.toMatchObject({
      reason: 'invalid-response',
    });
  });

  it('parses line, semantic, and JAR diff data through the 2 MiB text budget', async () => {
    const fetchImpl = vi.fn().mockResolvedValue(
      jsonResponse(
        diff(NEW_ID, OLD_ID, {
          strategy: 'jar-metadata',
          wordDiffs: [
            {
              oldLine: 1,
              newLine: 1,
              oldSegments: [{ kind: 'removed', text: 'old' }],
              newSegments: [{ kind: 'added', text: 'new' }],
            },
          ],
          semanticChanges: [
            {
              kind: 'changed',
              path: '/entry',
              before: '1',
              beforeType: 'integer',
              after: '2',
              afterType: 'integer',
              from: null,
              to: null,
              value: null,
              valueType: null,
              beforeOrder: null,
              afterOrder: null,
            },
          ],
          jarMetadata: {
            hashChanged: true,
            sizeDelta: -4,
            entriesAdded: ['plugin.yml'],
            entriesRemoved: ['old.txt'],
            descriptors: [
              {
                name: 'plugin.yml',
                status: 'changed',
                fieldChanges: [],
                dependencyChanges: [
                  { name: 'example-lib', kind: 'scope-changed', scope: 'compile' },
                ],
              },
            ],
          },
        }),
      ),
    );
    vi.stubGlobal('fetch', fetchImpl);

    const result = await diffSnapshotIds(TOKEN, NEW_ID, OLD_ID, { mode: 'jar' });

    expect(result.status).toBe('changed');
    expect(result.lineHunks[0]?.lines).toHaveLength(3);
    expect(result.wordDiffs[0]?.newSegments[0]?.text).toBe('new');
    expect(result.semanticChanges[0]?.path).toBe('/entry');
    expect(result.jarMetadata?.descriptors[0]?.dependencyChanges[0]?.name).toBe('example-lib');
    const [url] = fetchImpl.mock.calls[0] as [string, RequestInit];
    expect(url).toBe(`/api/v1/snapshots/diff?a=${NEW_ID}&b=${OLD_ID}&mode=jar`);
  });

  it('rejects a diff whose bounded text exceeds the browser limit', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        jsonResponse(
          diff(NEW_ID, OLD_ID, {
            lineHunks: [
              {
                oldStart: 1,
                oldLines: 1,
                newStart: 1,
                newLines: 1,
                lines: [
                  {
                    kind: 'context',
                    oldLine: 1,
                    newLine: 1,
                    text: 'x'.repeat(MAX_DIFF_TEXT_BYTES + 1),
                    ending: 'LF',
                  },
                ],
              },
            ],
          }),
        ),
      ),
    );

    await expect(diffSnapshotIds(TOKEN, NEW_ID, OLD_ID)).rejects.toMatchObject({
      reason: 'invalid-response',
    });
  });

  it('restores an id with the live file revision as If-Match', async () => {
    const fetchImpl = vi
      .fn()
      .mockResolvedValueOnce(
        jsonResponse({
          path: 'plugins',
          items: [fileEntry()],
          nextCursor: null,
          total: 1,
        }),
      )
      .mockResolvedValueOnce(
        jsonResponse({ restoredSnapshotId: OLD_ID, preRestoreSnapshotId: NEW_ID }),
      );
    vi.stubGlobal('fetch', fetchImpl);

    const revision = await readLiveRevision(TOKEN, PATH);
    expect(revision).toBe(PARENT_REVISION);
    await expect(
      restoreSnapshotId(TOKEN, OLD_ID, { ifMatch: revision ?? undefined }),
    ).resolves.toEqual({
      restoredSnapshotId: OLD_ID,
      preRestoreSnapshotId: NEW_ID,
    });
    const restoreCall = fetchImpl.mock.calls[1] as [string, RequestInit];
    expect(restoreCall[0]).toBe(`/api/v1/snapshots/${OLD_ID}/restore`);
    expect(new Headers(restoreCall[1].headers).get('If-Match')).toBe(PARENT_REVISION);
  });

  it('omits If-Match for an absent target and fails closed on an unreadable parent', async () => {
    const fetchImpl = vi
      .fn()
      .mockResolvedValueOnce(
        new Response(JSON.stringify({ code: 'files.not-found' }), {
          status: 404,
          headers: { 'Content-Type': 'application/problem+json' },
        }),
      )
      .mockResolvedValueOnce(
        jsonResponse({ restoredSnapshotId: OLD_ID, preRestoreSnapshotId: NEW_ID }),
      )
      .mockResolvedValueOnce(
        new Response(JSON.stringify({ code: 'files.forbidden' }), {
          status: 403,
          headers: { 'Content-Type': 'application/problem+json' },
        }),
      );
    vi.stubGlobal('fetch', fetchImpl);

    await expect(readLiveRevision(TOKEN, PATH)).resolves.toBeNull();
    await restoreSnapshotId(TOKEN, OLD_ID);
    const restoreCall = fetchImpl.mock.calls[1] as [string, RequestInit];
    expect(new Headers(restoreCall[1].headers).has('If-Match')).toBe(false);
    await expect(readLiveRevision(TOKEN, PATH)).rejects.toMatchObject({ reason: 'forbidden' });
  });
});
