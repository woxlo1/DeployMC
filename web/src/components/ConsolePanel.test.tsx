import { act, cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { WS_ENDPOINT, WS_PROTOCOL_VERSION } from '../api/generated-events';
import type { WebSocketLike } from '../events/socket';
import { createTranslator } from '../i18n';
import { ConsolePanel } from './ConsolePanel';

const t = createTranslator('en');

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

function envelope(overrides: Record<string, unknown> = {}): Record<string, unknown> {
  return {
    id: 'evt_ui_0123456789',
    type: 'console.line',
    sequence: 0,
    protocolVersion: WS_PROTOCOL_VERSION,
    timestamp: '2026-12-09T00:00:00Z',
    payload: {
      level: 'INFO',
      message: 'server started',
      loggerName: 'Server',
      threadName: 'Server thread',
    },
    ...overrides,
  };
}

function lineEvent(id: string, sequence: number, level: string, message: string) {
  return envelope({
    id,
    sequence,
    payload: { level, message, loggerName: 'Server', threadName: 'Server thread' },
  });
}

describe('console panel', () => {
  beforeEach(() => {
    window.localStorage.clear();
  });

  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  function renderPanel() {
    const sockets: FakeSocket[] = [];
    const factory = (url: string) => {
      const socket = new FakeSocket(url);
      sockets.push(socket);
      return socket;
    };
    render(<ConsolePanel t={t} socketFactory={factory} />);
    const socket = sockets[0];
    if (socket === undefined) {
      throw new Error('socket was not created');
    }
    act(() => socket.open());
    return socket;
  }

  it('subscribes to the console channel and renders live lines', () => {
    const socket = renderPanel();

    expect(socket.url).toBe(WS_ENDPOINT);
    expect(socket.sent.some((frame) => frame.includes('"channels":["console"]'))).toBe(true);

    act(() => socket.emit(envelope()));
    expect(screen.getByText(/server started/)).toBeInTheDocument();
  });

  it('filters by level and text', () => {
    const socket = renderPanel();
    act(() => {
      socket.emit(lineEvent('evt_ui_00000001', 0, 'INFO', 'info line'));
      socket.emit(lineEvent('evt_ui_00000002', 1, 'ERROR', 'error line'));
    });

    fireEvent.click(screen.getByLabelText('ERROR'));
    expect(screen.queryByText(/info line/)).not.toBeInTheDocument();
    expect(screen.getByText(/error line/)).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText('Text'), { target: { value: 'missing' } });
    expect(screen.queryByText(/error line/)).not.toBeInTheDocument();
  });

  it('shows dropped-message gaps and toggles pause', () => {
    const socket = renderPanel();
    act(() =>
      socket.emit(
        envelope({
          id: 'evt_ui_00000003',
          type: 'console.gap',
          sequence: 2,
          payload: { dropped: 3 },
        }),
      ),
    );
    expect(screen.getByText(/3 log messages were dropped/)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Pause' }));
    expect(screen.getByRole('button', { name: 'Resume' })).toBeInTheDocument();
  });

  it('sends commands and renders their closed result', () => {
    const socket = renderPanel();
    fireEvent.change(screen.getByLabelText('Command'), { target: { value: 'say hi' } });
    fireEvent.click(screen.getByRole('button', { name: 'Send' }));

    const frame = socket.sent.find((value) => value.includes('"type":"console.command"'));
    expect(frame).toBeDefined();
    expect(frame).toContain('"command":"say hi"');

    act(() =>
      socket.emit(
        envelope({
          id: 'evt_ui_00000004',
          type: 'console.command.result',
          sequence: 3,
          payload: { requestId: 'cmd-00000001', status: 'EXECUTED', detail: 'executed' },
        }),
      ),
    );
    expect(screen.getByText(/Result: EXECUTED/)).toBeInTheDocument();
  });

  it('round-trips a confirmation token', () => {
    const socket = renderPanel();
    fireEvent.change(screen.getByLabelText('Command'), {
      target: { value: 'whitelist add Steve' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Send' }));
    const token = 'a'.repeat(64);

    act(() =>
      socket.emit(
        envelope({
          id: 'evt_ui_00000005',
          type: 'console.command.result',
          sequence: 4,
          payload: {
            requestId: 'cmd-00000002',
            status: 'CONFIRMATION_REQUIRED',
            confirmationToken: token,
          },
        }),
      ),
    );
    expect(screen.getByText('This command needs confirmation.')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Confirm and run' }));

    const frames = socket.sent.filter((value) => value.includes('whitelist add Steve'));
    expect(frames[frames.length - 1]).toContain(`"confirmation":"${token}"`);
  });

  it('shows an unavailable state after a fatal close', () => {
    const socket = renderPanel();
    act(() => socket.close(4403, 'rbac.permission-revoked'));
    expect(screen.getByRole('alert')).toHaveTextContent(
      'The console is unavailable for this session.',
    );
  });

  it('renders ANSI text without escape sequences and folds stack traces', () => {
    const socket = renderPanel();
    act(() =>
      socket.emit(
        lineEvent(
          'evt_ui_00000006',
          5,
          'ERROR',
          '\u001b[31mboom\u001b[0m failed\njava.lang.IllegalStateException: bad\n\tat Example.run(Example.java:1)',
        ),
      ),
    );

    const row = screen.getByTestId('console-row');
    expect(row.textContent).toContain('boom failed');
    expect(row.textContent).not.toContain('\u001b');

    fireEvent.click(screen.getByRole('button', { name: 'Expand stack trace' }));
    expect(screen.getByText(/java\.lang\.IllegalStateException: bad/)).toBeInTheDocument();
  });
});
