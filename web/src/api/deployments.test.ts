import { afterEach, describe, expect, it, vi } from 'vitest';
import {
  acknowledgeSafeState,
  buildJarManifest,
  canAcknowledgeSafeState,
  canCancel,
  canRollback,
  cancelDeployment,
  createDeployment,
  listDeployments,
  parseArtifactValidation,
  parseDeploymentList,
  parseDeploymentRecord,
  parseDeploymentStateEvent,
  readDeployment,
  rollbackDeployment,
  validateDeploymentArtifact,
  MAX_BUNDLE_BYTES,
} from './deployments';

const TOKEN = 'wp58-fake-token-9f2c';
const SHA = 'a'.repeat(64);
const OTHER_SHA = 'b'.repeat(64);
const DEPLOYMENT_ID = `dep-${'1'.repeat(32)}`;
const PATH = 'plugins/example.jar';
const REQUEST_ID = 'req_deployment_test01';

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json', 'X-Request-Id': REQUEST_ID },
  });
}

function record(overrides: Record<string, unknown> = {}) {
  return {
    schemaVersion: 1,
    id: DEPLOYMENT_ID,
    idempotencyKey: 'ui-create-01',
    idempotencyFingerprint: SHA,
    requester: 'owner',
    source: 'ui',
    state: 'CREATED',
    createdAt: '2026-12-01T00:00:00Z',
    updatedAt: '2026-12-01T00:00:00Z',
    manifest: [
      {
        path: PATH,
        kind: 'jar',
        artifactId: SHA,
        expectedSha256: SHA,
        idempotent: false,
      },
    ],
    validationReportRef: null,
    snapshots: {},
    approval: null,
    restart: null,
    history: [
      {
        state: 'CREATED',
        at: '2026-12-01T00:00:00Z',
        actor: 'owner',
        reasonCode: 'deploy.created',
        attempts: 0,
      },
    ],
    verification: null,
    rollback: null,
    targetWritesOccurred: false,
    recovery: null,
    ...overrides,
  };
}

function artifactValidation(overrides: Record<string, unknown> = {}) {
  return {
    kind: 'jar',
    filename: 'example.jar',
    sha256: SHA,
    size: 2048,
    verdict: 'ALLOW',
    staticOnly: true,
    jar: {
      checks: {
        zip: true,
        descriptor: true,
        platform: true,
        apiVersion: true,
        version: true,
        dependencies: true,
        hash: true,
        signature: false,
      },
      descriptor: {
        family: 'PAPER',
        entryName: 'paper-plugin.yml',
        name: 'Example',
        version: '1.0.0',
        main: 'com.example.Plugin',
        apiVersion: '1.21',
        load: 'POSTWORLD',
        dependencies: ['other'],
        softDependencies: [],
        loadBefore: [],
      },
      findings: [
        {
          severity: 'WARNING',
          code: 'jar.signature.missing',
          pointer: '/',
          parameters: [],
        },
      ],
    },
    bundle: null,
    ...overrides,
  };
}

afterEach(() => {
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
});

describe('deployment REST boundary', () => {
  it('lists bounded records and rejects one malformed record', async () => {
    const fetchImpl = vi.fn().mockResolvedValue(jsonResponse({ items: [record()] }));
    vi.stubGlobal('fetch', fetchImpl);

    const list = await listDeployments(TOKEN);

    expect(list.items).toHaveLength(1);
    expect(list.items[0]).toMatchObject({ id: DEPLOYMENT_ID, state: 'CREATED' });
    const [url, init] = fetchImpl.mock.calls[0] as [string, RequestInit];
    expect(url).toBe('/api/v1/deployments?limit=500');
    expect((init.headers as Headers).get('Authorization')).toBe(`Bearer ${TOKEN}`);

    fetchImpl.mockResolvedValueOnce(
      jsonResponse({ items: [record({ id: 'dep-bad', state: 'NOT_A_STATE' })] }),
    );
    await expect(listDeployments(TOKEN)).rejects.toMatchObject({
      reason: 'invalid-response',
    });
  });

  it('follows nextCursor until the last page', async () => {
    const fetchImpl = vi
      .fn()
      .mockResolvedValueOnce(jsonResponse({ items: [record()], nextCursor: 'cursor-1' }))
      .mockResolvedValueOnce(
        jsonResponse({ items: [record({ id: `dep-${'2'.repeat(32)}` })], nextCursor: null }),
      );
    vi.stubGlobal('fetch', fetchImpl);

    const list = await listDeployments(TOKEN);

    expect(list.items).toHaveLength(2);
    const [firstUrl] = fetchImpl.mock.calls[0] as [string, RequestInit];
    const [secondUrl] = fetchImpl.mock.calls[1] as [string, RequestInit];
    expect(firstUrl).toBe('/api/v1/deployments?limit=500');
    expect(secondUrl).toBe('/api/v1/deployments?cursor=cursor-1&limit=500');
  });

  it('reads only the requested deployment id', async () => {
    const fetchImpl = vi.fn().mockResolvedValue(jsonResponse(record()));
    vi.stubGlobal('fetch', fetchImpl);

    await expect(readDeployment(TOKEN, DEPLOYMENT_ID)).resolves.toMatchObject({
      id: DEPLOYMENT_ID,
    });
    const [url] = fetchImpl.mock.calls[0] as [string, RequestInit];
    expect(url).toBe(`/api/v1/deployments/${DEPLOYMENT_ID}`);

    fetchImpl.mockResolvedValueOnce(jsonResponse(record({ id: `dep-${'2'.repeat(32)}` })));
    await expect(readDeployment(TOKEN, DEPLOYMENT_ID)).rejects.toMatchObject({
      reason: 'invalid-response',
    });
  });

  it('creates with only manifest, source, and idempotency fields', async () => {
    const fetchImpl = vi.fn().mockResolvedValue(jsonResponse(record(), 201));
    vi.stubGlobal('fetch', fetchImpl);

    const created = await createDeployment(TOKEN, {
      idempotencyKey: 'req_ui-create-01',
      idempotencyFingerprint: SHA,
      source: 'ui',
      manifest: buildJarManifest('example.jar', SHA),
    });

    expect(created.id).toBe(DEPLOYMENT_ID);
    const [url, init] = fetchImpl.mock.calls[0] as [string, RequestInit];
    expect(url).toBe('/api/v1/deployments');
    expect(init.method).toBe('POST');
    expect(JSON.parse(init.body as string)).toEqual({
      idempotencyKey: 'req_ui-create-01',
      idempotencyFingerprint: SHA,
      source: 'ui',
      manifest: [
        {
          path: PATH,
          kind: 'jar',
          artifactId: SHA,
          expectedSha256: SHA,
          idempotent: false,
        },
      ],
    });

    await expect(
      createDeployment(TOKEN, {
        idempotencyKey: 'req_bad',
        idempotencyFingerprint: 'not-hex',
        source: 'ui',
        manifest: buildJarManifest('example.jar', SHA),
      }),
    ).rejects.toMatchObject({ reason: 'invalid-response' });
    expect(fetchImpl).toHaveBeenCalledTimes(1);
  });

  it('cancels and returns the server record without inventing a state', async () => {
    const fetchImpl = vi.fn().mockResolvedValue(jsonResponse(record({ state: 'CANCELLED' })));
    vi.stubGlobal('fetch', fetchImpl);

    const cancelled = await cancelDeployment(TOKEN, DEPLOYMENT_ID);
    expect(cancelled.state).toBe('CANCELLED');
    const [url] = fetchImpl.mock.calls[0] as [string, RequestInit];
    expect(url).toBe(`/api/v1/deployments/${DEPLOYMENT_ID}/cancel`);
  });

  it('reports rollback UNKNOWN verbatim and rejects unknown statuses', async () => {
    const fetchImpl = vi.fn().mockResolvedValue(jsonResponse({ status: 'UNKNOWN' }));
    vi.stubGlobal('fetch', fetchImpl);

    await expect(rollbackDeployment(TOKEN, DEPLOYMENT_ID)).resolves.toEqual({
      status: 'UNKNOWN',
    });

    fetchImpl.mockResolvedValueOnce(jsonResponse({ status: 'SUCCEEDED_MAYBE' }));
    await expect(rollbackDeployment(TOKEN, DEPLOYMENT_ID)).rejects.toMatchObject({
      reason: 'invalid-response',
    });
  });

  it('acknowledges safe state only with a persisted non-UNKNOWN digest', async () => {
    const fetchImpl = vi
      .fn()
      .mockResolvedValue(jsonResponse({ acknowledged: true, acknowledgmentId: 'ack-01' }));
    vi.stubGlobal('fetch', fetchImpl);

    const ack = await acknowledgeSafeState(TOKEN, DEPLOYMENT_ID, SHA);
    expect(ack).toEqual({ acknowledged: true, acknowledgmentId: 'ack-01' });
    const [url, init] = fetchImpl.mock.calls[0] as [string, RequestInit];
    expect(url).toBe(`/api/v1/deployments/${DEPLOYMENT_ID}/safe-state/acknowledge`);
    expect(JSON.parse(init.body as string)).toEqual({
      reason: 'safe-state-acknowledged',
      scope: 'deployment',
      evidenceDigest: SHA,
    });

    await expect(acknowledgeSafeState(TOKEN, DEPLOYMENT_ID, 'UNKNOWN')).rejects.toMatchObject({
      reason: 'invalid-response',
    });
    expect(fetchImpl).toHaveBeenCalledTimes(1);
  });

  it('validates a JAR through the octet-stream route with the filename query', async () => {
    const fetchImpl = vi.fn().mockResolvedValue(jsonResponse(artifactValidation()));
    vi.stubGlobal('fetch', fetchImpl);

    const bytes = new Uint8Array([0x50, 0x4b, 0x03, 0x04]).buffer;
    const report = await validateDeploymentArtifact(TOKEN, 'example.jar', bytes);
    expect(report.kind).toBe('jar');
    expect(report.verdict).toBe('ALLOW');
    const [url, init] = fetchImpl.mock.calls[0] as [string, RequestInit];
    expect(url).toBe('/api/v1/deployments/validate?filename=example.jar');
    expect((init.headers as Headers).get('Content-Type')).toBe('application/octet-stream');
    expect(init.body).toBe(bytes);

    const unsupported = new Uint8Array([0x00]).buffer;
    await expect(
      validateDeploymentArtifact(TOKEN, 'example.zip', unsupported),
    ).rejects.toMatchObject({ reason: 'invalid-response' });

    const oversized = new Uint8Array(MAX_BUNDLE_BYTES + 1);
    await expect(
      validateDeploymentArtifact(TOKEN, 'bundle.json', oversized.buffer),
    ).rejects.toMatchObject({ reason: 'invalid-response' });
    expect(fetchImpl).toHaveBeenCalledTimes(1);
  });

  it('parses a bundle report and rejects mismatched kind evidence', () => {
    const bundle = {
      kind: 'bundle',
      filename: 'bundle.json',
      sha256: OTHER_SHA,
      size: 512,
      verdict: 'ALLOW',
      staticOnly: true,
      jar: null,
      bundle: {
        version: 1,
        deploymentId: DEPLOYMENT_ID,
        operationCount: 1,
        operationKinds: ['REPLACE_FILE'],
        healthCheckCount: 0,
      },
    };
    expect(parseArtifactValidation(bundle)).toMatchObject({
      kind: 'bundle',
      bundle: { operationKinds: ['REPLACE_FILE'] },
    });
    expect(
      parseArtifactValidation({ ...bundle, kind: 'jar', jar: artifactValidation().jar }),
    ).toBeNull();
    expect(parseArtifactValidation({ ...artifactValidation(), bundle: bundle.bundle })).toBeNull();
  });
});

describe('deployment guards and event payload', () => {
  it('parses a closed state event payload with the envelope timestamp', () => {
    expect(
      parseDeploymentStateEvent(
        {
          deploymentId: DEPLOYMENT_ID,
          from: 'APPLYING',
          to: 'VERIFYING',
          reasonCode: 'deploy.target-applied',
        },
        '2026-12-01T00:00:05Z',
      ),
    ).toEqual({
      deploymentId: DEPLOYMENT_ID,
      from: 'APPLYING',
      to: 'VERIFYING',
      reasonCode: 'deploy.target-applied',
      at: '2026-12-01T00:00:05Z',
    });
    expect(
      parseDeploymentStateEvent(
        {
          deploymentId: DEPLOYMENT_ID,
          from: 'APPLYING',
          to: 'NOT_A_STATE',
          reasonCode: 'deploy.target-applied',
        },
        '2026-12-01T00:00:05Z',
      ),
    ).toBeNull();
    expect(
      parseDeploymentStateEvent(
        {
          deploymentId: DEPLOYMENT_ID,
          from: 'APPLYING',
          to: 'VERIFYING',
          reasonCode: 'deploy.target-applied',
        },
        'not-a-timestamp',
      ),
    ).toBeNull();
  });

  it('allows cancel only in legal states without target writes', () => {
    const parsed = parseDeploymentRecord(record());
    expect(parsed).not.toBeNull();
    if (parsed === null) return;
    expect(canCancel(parsed)).toBe(true);
    expect(canCancel({ ...parsed, targetWritesOccurred: true })).toBe(false);
    expect(canCancel({ ...parsed, state: 'SUCCEEDED' })).toBe(false);
  });

  it('allows rollback only after failed target writes and ack only with evidence', () => {
    const parsed = parseDeploymentRecord(
      record({
        state: 'FAILED',
        targetWritesOccurred: true,
        validationReportRef: SHA,
        history: [
          {
            state: 'CREATED',
            at: '2026-12-01T00:00:00Z',
            actor: 'owner',
            reasonCode: 'deploy.created',
            attempts: 0,
          },
          {
            state: 'FAILED',
            at: '2026-12-01T00:01:00Z',
            actor: 'system',
            reasonCode: 'deploy.verify-failed',
            attempts: 1,
          },
        ],
      }),
    );
    expect(parsed).not.toBeNull();
    if (parsed === null) return;
    expect(canRollback(parsed)).toBe(true);
    expect(canRollback({ ...parsed, targetWritesOccurred: false })).toBe(false);
    expect(canAcknowledgeSafeState({ ...parsed, state: 'SAFE_STATE' })).toBe(true);
    expect(
      canAcknowledgeSafeState({ ...parsed, state: 'SAFE_STATE', validationReportRef: 'UNKNOWN' }),
    ).toBe(false);
    expect(
      canAcknowledgeSafeState({ ...parsed, state: 'SAFE_STATE', validationReportRef: null }),
    ).toBe(false);
  });

  it('rejects a list with extra or missing record fields', () => {
    expect(parseDeploymentList({ items: [] })).toEqual({ items: [] });
    expect(parseDeploymentList({ items: [], nextCursor: null })).toEqual({
      items: [],
      nextCursor: null,
    });
    expect(parseDeploymentList({ items: [], nextCursor: 'cursor-1' })).toEqual({
      items: [],
      nextCursor: 'cursor-1',
    });
    expect(parseDeploymentList({ items: [], nextCursor: 42 })).toBeNull();
    expect(parseDeploymentList({ items: [], nextCursor: '' })).toBeNull();
    expect(parseDeploymentList({ items: [], extra: true })).toBeNull();
    expect(parseDeploymentList({ items: [{ ...record(), extra: true }] })).toBeNull();
  });
});
