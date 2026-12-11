import { act, cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { WS_PROTOCOL_VERSION } from '../api/generated-events';
import type { AuthApi } from '../auth/store';
import { AuthContext } from '../auth/store';
import { createTranslator } from '../i18n';
import type { WebSocketLike } from '../events/socket';
import { DeploymentPanel } from './DeploymentPanel';

const t = createTranslator('en');
const TOKEN = 'wp58-fake-token-9f2c';
const SHA = 'a'.repeat(64);
const DEPLOYMENT_ID = `dep-${'1'.repeat(32)}`;
const CREATED_ID = `dep-${'2'.repeat(32)}`;
const PATH = 'plugins/example.jar';
const REQUEST_ID = 'req_deployment_panel01';

const auth: AuthApi = {
  status: 'authenticated',
  token: TOKEN,
  identity: null,
  hasToken: true,
  scope: 'test',
  authorize: async () => true,
  clear: () => undefined,
  reportUnauthorized: () => undefined,
};

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json', 'X-Request-Id': REQUEST_ID },
  });
}

function problemResponse(status: number, code: string): Response {
  return new Response(JSON.stringify({ type: 'about:blank', title: 'problem', code }), {
    status,
    headers: { 'Content-Type': 'application/problem+json', 'X-Request-Id': REQUEST_ID },
  });
}

function record(overrides: Record<string, unknown> = {}) {
  const state = typeof overrides.state === 'string' ? overrides.state : 'CREATED';
  return {
    schemaVersion: 1,
    id: DEPLOYMENT_ID,
    idempotencyKey: 'ui-create-01',
    idempotencyFingerprint: SHA,
    requester: 'owner',
    source: 'ui',
    state,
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

function artifactValidation(verdict: 'ALLOW' | 'REJECT' = 'ALLOW') {
  return {
    kind: 'jar',
    filename: 'example.jar',
    sha256: SHA,
    size: 2048,
    verdict,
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
        dependencies: [],
        softDependencies: [],
        loadBefore: [],
      },
      findings: [],
    },
    bundle: null,
  };
}

interface StubRoute {
  readonly method: string;
  readonly match: (url: string) => boolean;
  readonly respond: () => Response;
}

function stubRoutes(routes: readonly StubRoute[]) {
  const fetchImpl = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
    const url = String(input);
    const method = (init?.method ?? 'GET').toUpperCase();
    const route = routes.find((entry) => entry.method === method && entry.match(url));
    if (route === undefined) {
      throw new Error(`unexpected request: ${method} ${url}`);
    }
    return route.respond();
  });
  vi.stubGlobal('fetch', fetchImpl);
  return fetchImpl;
}

function listRoute(items: readonly unknown[]): StubRoute {
  return {
    method: 'GET',
    match: (url) => url === '/api/v1/deployments' || url.startsWith('/api/v1/deployments?'),
    respond: () => jsonResponse({ items }),
  };
}

function detailRoute(deployment: unknown): StubRoute {
  return {
    method: 'GET',
    match: (url) => url === `/api/v1/deployments/${DEPLOYMENT_ID}`,
    respond: () => jsonResponse(deployment),
  };
}

function renderPanel() {
  return render(
    <AuthContext.Provider value={auth}>
      <DeploymentPanel t={t} />
    </AuthContext.Provider>,
  );
}

function renderPanelWithSocket(factory: () => FakeSocket) {
  return render(
    <AuthContext.Provider value={auth}>
      <DeploymentPanel t={t} socketFactory={factory} />
    </AuthContext.Provider>,
  );
}

class FakeSocket implements WebSocketLike {
  readyState = 0;
  onopen: (() => void) | null = null;
  onmessage: ((event: { data: string }) => void) | null = null;
  onerror: (() => void) | null = null;
  onclose: ((event: { code: number; reason: string; wasClean: boolean }) => void) | null = null;
  readonly sent: string[] = [];

  constructor(readonly url: string) {}

  open(): void {
    this.readyState = 1;
    this.onopen?.();
  }

  emit(value: unknown): void {
    this.onmessage?.({ data: typeof value === 'string' ? value : JSON.stringify(value) });
  }

  close(code = 1000, reason = 'client-disconnect'): void {
    this.readyState = 3;
    this.onclose?.({ code, reason, wasClean: code === 1000 });
  }

  send(data: string): void {
    this.sent.push(data);
  }
}

function deploymentStateEnvelope(sequence: number, payload: Record<string, unknown>) {
  return {
    id: `evt_ui_dep_${sequence}_${String(payload.deploymentId).slice(-4)}`,
    type: 'deployment.state',
    sequence,
    protocolVersion: WS_PROTOCOL_VERSION,
    timestamp: '2026-12-07T10:00:00Z',
    payload,
  };
}

function deploymentStatePayload(
  deploymentId: string,
  from: string,
  to: string,
  reasonCode: string,
) {
  return {
    deploymentId,
    from,
    to,
    reasonCode,
  };
}

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
  vi.clearAllTimers();
  vi.useRealTimers();
});

describe('DeploymentPanel', () => {
  it('asks for sign-in instead of pretending a backend is connected', () => {
    render(<DeploymentPanel t={t} />);
    expect(
      screen.getByText('Sign in to load deployments and validate artifacts.'),
    ).toBeInTheDocument();
    expect(screen.queryByText('SUCCEEDED')).not.toBeInTheDocument();
  });

  it('shows a server 501 as NOT_IMPLEMENTED without a fake success', async () => {
    stubRoutes([
      {
        method: 'GET',
        match: (url) => url === '/api/v1/deployments' || url.startsWith('/api/v1/deployments?'),
        respond: () => problemResponse(501, 'NOT_IMPLEMENTED'),
      },
    ]);
    renderPanel();

    expect(
      await screen.findByText(
        'NOT_IMPLEMENTED: the server reported that deployment support is not wired.',
      ),
    ).toBeInTheDocument();
    expect(screen.queryByText('SUCCEEDED')).not.toBeInTheDocument();
    expect(screen.queryByText('ROLLED_BACK')).not.toBeInTheDocument();
  });

  it('lists, filters, and reads one deployment record', async () => {
    const failed = record({
      id: CREATED_ID,
      state: 'FAILED',
      targetWritesOccurred: true,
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
          reasonCode: 'deploy.apply-failed',
          attempts: 1,
        },
      ],
    });
    stubRoutes([listRoute([record(), failed]), detailRoute(record())]);
    renderPanel();

    const created = await screen.findByRole('button', {
      name: new RegExp(DEPLOYMENT_ID),
    });
    fireEvent.click(created);

    expect(await screen.findByText('Deployment detail')).toBeInTheDocument();
    await waitFor(() => {
      expect(screen.getAllByText('CREATED').length).toBeGreaterThan(0);
    });

    const search = screen.getByLabelText('Filter by id, state, requester, or reason');
    fireEvent.change(search, { target: { value: 'failed' } });
    expect(screen.getByRole('button', { name: new RegExp(CREATED_ID) })).toBeInTheDocument();
    expect(
      screen.queryByRole('button', { name: new RegExp(DEPLOYMENT_ID) }),
    ).not.toBeInTheDocument();
  });

  it('rejects an unsupported artifact before calling the server', async () => {
    const fetchImpl = stubRoutes([listRoute([])]);
    renderPanel();
    await screen.findByText('No deployments are recorded yet.');

    const input = screen.getByLabelText('Drop a JAR or bundle JSON, or choose a file', {
      selector: 'input',
    });
    const file = new File([new Uint8Array([1, 2, 3])], 'example.zip');
    fireEvent.change(input, { target: { files: [file] } });

    expect(
      await screen.findByText('Only .jar and bundle .json files can be validated.'),
    ).toBeInTheDocument();
    expect(fetchImpl.mock.calls.some(([url]) => String(url).includes('/validate'))).toBe(false);
  });

  it('validates an ALLOW JAR and creates a deployment from its digest', async () => {
    const created = record({
      id: CREATED_ID,
      idempotencyKey: 'req_ui-create-01',
    });
    const fetchImpl = stubRoutes([
      listRoute([]),
      {
        method: 'POST',
        match: (url) => url.startsWith('/api/v1/deployments/validate'),
        respond: () => jsonResponse(artifactValidation('ALLOW')),
      },
      {
        method: 'POST',
        match: (url) => url === '/api/v1/deployments',
        respond: () => jsonResponse(created, 201),
      },
      {
        method: 'GET',
        match: (url) => url === `/api/v1/deployments/${CREATED_ID}`,
        respond: () => jsonResponse(created),
      },
    ]);
    renderPanel();
    await screen.findByText('No deployments are recorded yet.');

    const input = screen.getByLabelText('Drop a JAR or bundle JSON, or choose a file', {
      selector: 'input',
    });
    const file = new File([new Uint8Array([0x50, 0x4b, 0x03, 0x04])], 'example.jar');
    fireEvent.change(input, { target: { files: [file] } });

    expect(await screen.findByText('ALLOW')).toBeInTheDocument();
    expect(screen.getByText(`SHA-256: ${SHA}`)).toBeInTheDocument();
    expect(screen.getByText('Target path: plugins/example.jar')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Review and create' }));
    const dialog = screen.getByRole('alertdialog');
    expect(within(dialog).getByText(/Create a deployment record/)).toBeInTheDocument();
    fireEvent.click(within(dialog).getByRole('button', { name: 'Create deployment' }));

    await waitFor(() => {
      expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();
    });
    await waitFor(() => {
      expect(screen.getAllByText(new RegExp(CREATED_ID)).length).toBeGreaterThan(0);
    });

    const createCall = fetchImpl.mock.calls.find(
      ([url, init]) =>
        String(url) === '/api/v1/deployments' &&
        (init as RequestInit | undefined)?.method === 'POST',
    );
    expect(createCall).toBeDefined();
    const body = JSON.parse((createCall?.[1] as RequestInit).body as string) as {
      idempotencyKey: string;
      idempotencyFingerprint: string;
      source: string;
      manifest: readonly Record<string, unknown>[];
    };
    expect(body.idempotencyKey.startsWith('req_')).toBe(true);
    expect(body.idempotencyFingerprint).toBe(SHA);
    expect(body.source).toBe('ui');
    expect(body.manifest).toEqual([
      {
        path: PATH,
        kind: 'jar',
        artifactId: SHA,
        expectedSha256: SHA,
        idempotent: false,
      },
    ]);
  });

  it('does not offer creation when validation rejects the artifact', async () => {
    stubRoutes([
      listRoute([]),
      {
        method: 'POST',
        match: (url) => url.startsWith('/api/v1/deployments/validate'),
        respond: () => jsonResponse(artifactValidation('REJECT')),
      },
    ]);
    renderPanel();
    await screen.findByText('No deployments are recorded yet.');

    const input = screen.getByLabelText('Drop a JAR or bundle JSON, or choose a file', {
      selector: 'input',
    });
    const file = new File([new Uint8Array([0x00])], 'example.jar');
    fireEvent.change(input, { target: { files: [file] } });

    expect(await screen.findByText('REJECT')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Review and create' })).toBeDisabled();
  });

  it('cancels through the legal transition and shows the server result', async () => {
    const cancelled = record({ state: 'CANCELLED' });
    const fetchImpl = stubRoutes([
      listRoute([record()]),
      detailRoute(record()),
      {
        method: 'POST',
        match: (url) => url === `/api/v1/deployments/${DEPLOYMENT_ID}/cancel`,
        respond: () => jsonResponse(cancelled),
      },
    ]);
    renderPanel();

    fireEvent.click(await screen.findByRole('button', { name: new RegExp(DEPLOYMENT_ID) }));
    fireEvent.click(await screen.findByRole('button', { name: 'Cancel deployment' }));
    const dialog = screen.getByRole('alertdialog');
    fireEvent.click(within(dialog).getByRole('button', { name: 'Cancel deployment' }));

    await waitFor(() => {
      expect(screen.getAllByText('CANCELLED').length).toBeGreaterThan(0);
    });
    const cancelCall = fetchImpl.mock.calls.find(
      ([url, init]) =>
        String(url).endsWith('/cancel') && (init as RequestInit | undefined)?.method === 'POST',
    );
    expect(cancelCall).toBeDefined();
  });

  it('reports an UNKNOWN rollback status as not success', async () => {
    const failed = record({
      state: 'FAILED',
      targetWritesOccurred: true,
    });
    stubRoutes([
      listRoute([failed]),
      detailRoute(failed),
      {
        method: 'POST',
        match: (url) => url === `/api/v1/deployments/${DEPLOYMENT_ID}/rollback`,
        respond: () => jsonResponse({ status: 'UNKNOWN' }),
      },
    ]);
    renderPanel();

    fireEvent.click(await screen.findByRole('button', { name: new RegExp(DEPLOYMENT_ID) }));
    fireEvent.click(await screen.findByRole('button', { name: 'Rollback' }));
    const dialog = screen.getByRole('alertdialog');
    fireEvent.click(within(dialog).getByRole('button', { name: 'Roll back' }));

    expect(
      await screen.findByText(
        'The server did not return a mapped rollback status. This is not success.',
      ),
    ).toBeInTheDocument();
  });

  it('disables safe-state acknowledgment without persisted evidence', async () => {
    const safe = record({ state: 'SAFE_STATE' });
    stubRoutes([listRoute([safe]), detailRoute(safe)]);
    renderPanel();

    fireEvent.click(await screen.findByRole('button', { name: new RegExp(DEPLOYMENT_ID) }));

    expect(
      await screen.findByText(
        'No persisted evidence digest is available; acknowledgment is disabled.',
      ),
    ).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Acknowledge safe state' })).toBeDisabled();
  });

  it('acknowledges safe state with the persisted digest', async () => {
    const safe = record({ state: 'SAFE_STATE', validationReportRef: SHA });
    const fetchImpl = stubRoutes([
      listRoute([safe]),
      detailRoute(safe),
      {
        method: 'POST',
        match: (url) => url === `/api/v1/deployments/${DEPLOYMENT_ID}/safe-state/acknowledge`,
        respond: () => jsonResponse({ acknowledged: true, acknowledgmentId: 'ack-01' }),
      },
    ]);
    renderPanel();

    fireEvent.click(await screen.findByRole('button', { name: new RegExp(DEPLOYMENT_ID) }));
    fireEvent.click(await screen.findByRole('button', { name: 'Acknowledge safe state' }));

    expect(await screen.findByText(/Safe state acknowledged: ack-01/)).toBeInTheDocument();
    const ackCall = fetchImpl.mock.calls.find(([url]) =>
      String(url).endsWith('/safe-state/acknowledge'),
    );
    expect(ackCall).toBeDefined();
    expect(JSON.parse((ackCall?.[1] as RequestInit).body as string)).toMatchObject({
      evidenceDigest: SHA,
    });
  });

  it('connects to the deployments channel and renders live deployment state events', async () => {
    stubRoutes([listRoute([record()]), detailRoute(record())]);
    const sockets: FakeSocket[] = [];
    const factory = vi.fn(() => {
      const socket = new FakeSocket('/api/v1/ws');
      sockets.push(socket);
      return socket;
    });
    renderPanelWithSocket(factory);

    fireEvent.click(await screen.findByRole('button', { name: new RegExp(DEPLOYMENT_ID) }));
    await waitFor(() => {
      expect(screen.getByText('Deployment detail')).toBeInTheDocument();
    });

    act(() => sockets[0]!.open());
    expect(screen.getByText('Live deployment events connected.')).toBeInTheDocument();
    expect(JSON.parse(sockets[0]!.sent[0]!)).toMatchObject({
      type: 'subscribe',
      channels: ['deployments'],
    });

    act(() => {
      sockets[0]!.emit(
        deploymentStateEnvelope(
          0,
          deploymentStatePayload(DEPLOYMENT_ID, 'CREATED', 'UPLOADING', 'deploy.start-upload'),
        ),
      );
    });
    expect(await screen.findByText(/UPLOADING/)).toBeInTheDocument();
  });

  it('shows backoff and reconnects the deployment event stream', async () => {
    vi.useFakeTimers();
    const sockets: FakeSocket[] = [];
    const factory = vi.fn(() => {
      const socket = new FakeSocket('/api/v1/ws');
      sockets.push(socket);
      return socket;
    });
    renderPanelWithSocket(factory);

    act(() => sockets[0]!.open());
    expect(screen.getByText('Live deployment events connected.')).toBeInTheDocument();

    act(() => sockets[0]!.close(1006, 'network'));
    expect(screen.getByText(/Reconnecting deployment events/)).toBeInTheDocument();

    act(() => {
      vi.advanceTimersByTime(500);
    });
    expect(factory).toHaveBeenCalledTimes(2);
    act(() => sockets[1]!.open());
    expect(screen.getByText('Live deployment events connected.')).toBeInTheDocument();
    expect(JSON.parse(sockets[1]!.sent[0]!)).toMatchObject({
      type: 'subscribe',
      channels: ['deployments'],
    });
    vi.useRealTimers();
    vi.clearAllTimers();
  });

  it('reports invalid deployment events and gap notices', async () => {
    stubRoutes([listRoute([record()]), detailRoute(record())]);
    const sockets: FakeSocket[] = [];
    const factory = vi.fn(() => {
      const socket = new FakeSocket('/api/v1/ws');
      sockets.push(socket);
      return socket;
    });
    renderPanelWithSocket(factory);

    fireEvent.click(await screen.findByRole('button', { name: new RegExp(DEPLOYMENT_ID) }));
    await waitFor(() => {
      expect(screen.getByText('Deployment detail')).toBeInTheDocument();
    });

    act(() => sockets[0]!.open());
    act(() => sockets[0]!.emit('not json'));
    expect(await screen.findByText(/invalid deployment event/i)).toBeInTheDocument();

    act(() => {
      sockets[0]!.emit(
        deploymentStateEnvelope(
          0,
          deploymentStatePayload(DEPLOYMENT_ID, 'CREATED', 'UPLOADING', 'deploy.start-upload'),
        ),
      );
    });
    act(() => {
      sockets[0]!.emit(
        deploymentStateEnvelope(
          2,
          deploymentStatePayload(
            DEPLOYMENT_ID,
            'UPLOADING',
            'VALIDATING',
            'deploy.artifacts-committed',
          ),
        ),
      );
    });
    expect(await screen.findByText(/event gap was detected/i)).toBeInTheDocument();
  });
});
