import { act, cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { App } from '../App';
import { queryCache } from '../api/queryCache';
import { WS_PROTOCOL_VERSION } from '../api/generated-events';
import { routeHash } from '../app/routes';
import type { WebSocketLike } from '../events/socket';
import type { FileEntry } from '../api/files';

const TOKEN = 'wp44-ui-fake-token';
const PATH = 'notes.txt';
const REVISION = `sha256:${'a'.repeat(64)}`;
const OTHER_REVISION = `sha256:${'b'.repeat(64)}`;
const REQUEST_ID = 'req_editor_ui01';
const ALL_PERMISSIONS = ['files.read', 'files.write', 'files.delete', 'files.upload'];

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

interface RecordedCall {
  readonly url: string;
  readonly init: RequestInit | undefined;
}

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json', 'X-Request-Id': REQUEST_ID },
  });
}

function problem(status: number, code: string, etag: string): Response {
  return new Response(
    JSON.stringify({
      type: 'urn:deploymc:error:test',
      title: 'Closed problem title',
      status,
      code,
      requestId: 'req_conflict_ui01',
      detail: 'Do not render this server prose',
    }),
    {
      status,
      headers: {
        'Content-Type': 'application/problem+json',
        ETag: `"${etag}"`,
        'X-Request-Id': 'req_conflict_ui01',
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

function explanation(decision: 'allow' | 'deny', reason: string | null) {
  return {
    schemaVersion: '1.0',
    identity: { id: 'owner', kind: 'token' },
    roles: ['admin'],
    permissions: ALL_PERMISSIONS,
    explain: {
      permission: 'files.write',
      decision,
      reason,
      path: { requested: true, resolved: true, withinScope: decision === 'allow' },
      token: { present: true, containsPermission: true },
      roles: { assigned: 1, granting: 1, denyRuleMatches: 0, allowRuleMatches: 1 },
    },
  };
}

function entry(path: string): FileEntry {
  return {
    path,
    kind: 'file',
    size: 12,
    revision: `"${REVISION}"`,
    lastModified: '2026-11-28T00:00:00Z',
  };
}

function validation(valid: boolean, withFinding = false) {
  return {
    path: PATH,
    matched: true,
    format: 'yaml',
    valid,
    issues: withFinding
      ? [
          {
            severity: 'ERROR',
            code: 'yaml.syntax',
            pointer: '/value',
            line: 2,
            column: 4,
            offset: 12,
            detail: 'Do not render this validator detail',
            parameters: ['value'],
          },
        ]
      : [],
  };
}

function writeResult(revision: string) {
  return {
    entry: {
      path: PATH,
      kind: 'file',
      size: 14,
      revision,
      lastModified: '2026-11-29T00:00:00Z',
    },
    validation: null,
  };
}

describe('file editor UI', () => {
  let calls: RecordedCall[];
  let content: string;
  let revision: string;
  let validationValid: boolean;
  let withFinding: boolean;
  let writeStatus: number;
  let writeCount: number;
  let explainDecision: 'allow' | 'deny';

  beforeEach(() => {
    window.localStorage.clear();
    queryCache.clear();
    document.documentElement.lang = 'en';
    calls = [];
    content = 'value: 1';
    revision = REVISION;
    validationValid = true;
    withFinding = false;
    writeStatus = 200;
    writeCount = 0;
    explainDecision = 'allow';
    window.location.hash = routeHash('identity');

    vi.stubGlobal(
      'fetch',
      vi.fn(async (input: RequestInfo | URL, init?: RequestInit): Promise<Response> => {
        const url = String(input);
        const method = init?.method ?? 'GET';
        calls.push({ url, init });

        if (url === '/api/v1/me') {
          return json(identity());
        }
        if (url.startsWith('/api/v1/me?explain=')) {
          const allow = explainDecision === 'allow';
          return json(explanation(explainDecision, allow ? null : 'PATH_SCOPE'));
        }
        if (method === 'GET' && url.startsWith('/api/v1/files?')) {
          return json({ path: '.', items: [entry(PATH)], nextCursor: null, total: 1 });
        }
        if (method === 'GET' && url.startsWith('/api/v1/files/content?')) {
          return new Response(content, {
            status: 200,
            headers: { ETag: `"${revision}"`, 'X-Request-Id': REQUEST_ID },
          });
        }
        if (method === 'POST' && url === '/api/v1/files/validate') {
          return json(validation(validationValid, withFinding));
        }
        if (method === 'PUT' && url.startsWith('/api/v1/files/content?')) {
          writeCount += 1;
          if (writeCount === 1 && writeStatus === 409) {
            content = 'value: 2';
            revision = OTHER_REVISION;
            return problem(409, 'files.conflict', OTHER_REVISION);
          }
          const saved = `sha256:${'c'.repeat(64)}`;
          return new Response(JSON.stringify(writeResult(saved)), {
            status: 200,
            headers: {
              'Content-Type': 'application/json',
              ETag: `"${saved}"`,
              'X-Request-Id': REQUEST_ID,
            },
          });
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
    const socket = new FakeSocket('/api/v1/ws');
    return socket;
  }

  async function signIn(openEditor: boolean): Promise<void> {
    render(<App socketFactory={socketFactory} />);
    fireEvent.change(screen.getByLabelText('Bearer token'), { target: { value: TOKEN } });
    fireEvent.click(screen.getByRole('button', { name: 'Use token' }));
    await waitFor(() => expect(screen.getByText('owner')).toBeInTheDocument());
    window.location.hash = routeHash('files');
    await waitFor(() => expect(screen.getByText('Sandbox files')).toBeInTheDocument());
    await waitFor(() => expect(screen.getAllByRole('treeitem')).toHaveLength(1));

    if (openEditor) {
      fireEvent.contextMenu(screen.getByLabelText(/notes\.txt/), { clientX: 8, clientY: 8 });
      fireEvent.click(screen.getByRole('menuitem', { name: 'Edit' }));
      await waitFor(() =>
        expect(screen.getByRole('heading', { name: 'Text editor' })).toBeInTheDocument(),
      );
    }
  }

  it('loads content lazily and never renders the bearer token', async () => {
    await signIn(true);

    const textbox = screen.getByRole('textbox', { name: 'Text editor' });
    await waitFor(() => expect(textbox).toHaveValue('value: 1'));
    expect(screen.getByText(`File: ${PATH}`)).toBeInTheDocument();
    expect(screen.getByText('Size: 8 bytes')).toBeInTheDocument();
    expect(screen.getByText('No unsaved changes')).toBeInTheDocument();
    expect(document.body.textContent).not.toContain(TOKEN);
    expect(document.body.textContent).not.toContain(REVISION);
  });

  it('validates on save and sends the read revision as If-Match', async () => {
    await signIn(true);
    const textbox = screen.getByRole('textbox', { name: 'Text editor' });
    await waitFor(() => expect(textbox).toHaveValue('value: 1'));
    fireEvent.change(textbox, { target: { value: 'value: 9' } });

    expect(screen.getByText('Unsaved changes')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Save' }));

    await waitFor(() => expect(screen.getByText('File saved')).toBeInTheDocument());
    expect(screen.getByText('No unsaved changes')).toBeInTheDocument();
    expect(
      calls.some((call) => call.url === '/api/v1/files/validate' && call.init?.method === 'POST'),
    ).toBe(true);
    const write = calls.find(
      (call) => call.url.startsWith('/api/v1/files/content?') && call.init?.method === 'PUT',
    );
    expect(write).toBeDefined();
    expect(new Headers(write?.init?.headers).get('If-Match')).toBe(REVISION);
    expect(new TextDecoder().decode(write?.init?.body as ArrayBuffer)).toBe('value: 9');
  });

  it('blocks saving when the server reports validation errors', async () => {
    validationValid = false;
    withFinding = true;
    await signIn(true);
    const textbox = screen.getByRole('textbox', { name: 'Text editor' });
    await waitFor(() => expect(textbox).toHaveValue('value: 1'));
    fireEvent.change(textbox, { target: { value: 'value: [' } });
    fireEvent.click(screen.getByRole('button', { name: 'Save' }));

    await waitFor(() =>
      expect(
        screen.getAllByText('Server validation found errors. Fix them before saving.').length,
      ).toBeGreaterThan(0),
    );
    expect(screen.getByText(/yaml\.syntax at line 2, column 4/)).toBeInTheDocument();
    expect(document.body.textContent).not.toContain('Do not render this validator detail');
    expect(
      calls.some(
        (call) => call.url.startsWith('/api/v1/files/content?') && call.init?.method === 'PUT',
      ),
    ).toBe(false);

    fireEvent.change(textbox, { target: { value: 'value: fixed' } });
    expect(screen.getByRole('button', { name: 'Save' })).not.toBeDisabled();
  });

  it('shows a manual conflict view and saves the merged text with the current revision', async () => {
    writeStatus = 409;
    await signIn(true);
    const textbox = screen.getByRole('textbox', { name: 'Text editor' });
    await waitFor(() => expect(textbox).toHaveValue('value: 1'));
    fireEvent.change(textbox, { target: { value: 'value: mine' } });
    fireEvent.click(screen.getByRole('button', { name: 'Save' }));

    await waitFor(() =>
      expect(
        screen.getByRole('heading', { name: 'Resolve a revision conflict' }),
      ).toBeInTheDocument(),
    );
    expect(document.body.textContent).not.toContain('Do not render this server prose');
    const dialog = screen.getByRole('alert');
    const areas = within(dialog).getAllByRole('textbox');
    expect(areas).toHaveLength(3);
    expect(areas[0]).toHaveValue('value: mine');
    await waitFor(() => expect(areas[1]).toHaveValue('value: 2'));

    fireEvent.click(within(dialog).getByRole('button', { name: 'Use theirs' }));
    fireEvent.click(within(dialog).getByRole('button', { name: 'Save merged text' }));

    await waitFor(() =>
      expect(
        calls.filter(
          (call) => call.url.startsWith('/api/v1/files/content?') && call.init?.method === 'PUT',
        ),
      ).toHaveLength(2),
    );
    const writes = calls.filter(
      (call) => call.url.startsWith('/api/v1/files/content?') && call.init?.method === 'PUT',
    );
    expect(new Headers(writes[1]?.init?.headers).get('If-Match')).toBe(OTHER_REVISION);
    expect(new TextDecoder().decode(writes[1]?.init?.body as ArrayBuffer)).toBe('value: 2');
  });

  it('opens protected files read-only from the server explain decision', async () => {
    explainDecision = 'deny';
    await signIn(true);

    const textbox = screen.getByRole('textbox', { name: 'Text editor' });
    await waitFor(() => expect(textbox).toHaveValue('value: 1'));
    expect(textbox).toHaveAttribute('readonly');
    expect(screen.getByRole('button', { name: 'Save' })).toBeDisabled();
    expect(screen.getAllByText('Read-only').length).toBeGreaterThan(0);
  });

  it('guards unsaved changes when leaving the files screen', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(false);
    await signIn(true);
    const textbox = screen.getByRole('textbox', { name: 'Text editor' });
    await waitFor(() => expect(textbox).toHaveValue('value: 1'));
    fireEvent.change(textbox, { target: { value: 'value: changed' } });

    fireEvent.click(screen.getByRole('link', { name: 'Dashboard' }));
    expect(confirm).toHaveBeenCalledWith('Discard unsaved changes?');
    await waitFor(() => expect(window.location.hash).toBe(routeHash('files')));
    expect(screen.getByRole('heading', { name: 'Text editor' })).toBeInTheDocument();

    confirm.mockReturnValue(true);
    fireEvent.click(screen.getByRole('link', { name: 'Dashboard' }));
    await waitFor(() => expect(window.location.hash).toBe(routeHash('dashboard')));
    await waitFor(() =>
      expect(screen.queryByRole('heading', { name: 'Text editor' })).not.toBeInTheDocument(),
    );

    confirm.mockClear();
    fireEvent.click(screen.getByRole('link', { name: 'Identity' }));
    await waitFor(() => expect(window.location.hash).toBe(routeHash('identity')));
    expect(confirm).not.toHaveBeenCalled();
  });

  it('shows only presence counts from a fake socket', async () => {
    const socket = socketFactory();
    render(<App socketFactory={() => socket} />);
    fireEvent.change(screen.getByLabelText('Bearer token'), { target: { value: TOKEN } });
    fireEvent.click(screen.getByRole('button', { name: 'Use token' }));
    await waitFor(() => expect(screen.getByText('owner')).toBeInTheDocument());
    window.location.hash = routeHash('files');
    await waitFor(() => expect(screen.getAllByRole('treeitem')).toHaveLength(1));
    fireEvent.contextMenu(screen.getByLabelText(/notes\.txt/), { clientX: 8, clientY: 8 });
    fireEvent.click(screen.getByRole('menuitem', { name: 'Edit' }));
    await waitFor(() =>
      expect(screen.getByRole('heading', { name: 'Text editor' })).toBeInTheDocument(),
    );

    act(() => socket.open());
    act(() =>
      socket.emit({
        id: 'evt_presence_ui_0001',
        type: 'presence.changed',
        sequence: 0,
        protocolVersion: WS_PROTOCOL_VERSION,
        timestamp: '2026-11-29T00:00:00Z',
        payload: { path: PATH, state: 'editing', displayName: 'Hidden reporter' },
      }),
    );

    expect(screen.getByText('Presence reports: 1')).toBeInTheDocument();
    expect(screen.getByText('Editing: 1')).toBeInTheDocument();
    expect(document.body.textContent).not.toContain('Hidden reporter');
  });
});
