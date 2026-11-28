import { act, cleanup, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { WS_ENDPOINT, WS_PROTOCOL_VERSION } from '../api/generated-events';
import type { WebSocketLike } from '../events/socket';
import { createTranslator } from '../i18n';
import { EditorPresence } from './EditorPresence';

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

function envelope(id: string, path: string, state: string) {
  return {
    id,
    type: 'presence.changed',
    sequence: 0,
    protocolVersion: WS_PROTOCOL_VERSION,
    timestamp: '2026-11-28T05:00:00Z',
    payload: { path, state, displayName: 'Do not render me' },
  };
}

describe('editor presence display', () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('subscribes to presence and shows only bounded state counts for the open path', () => {
    const sockets: FakeSocket[] = [];
    const factory = vi.fn((url: string) => {
      const socket = new FakeSocket(url);
      sockets.push(socket);
      return socket;
    });

    render(<EditorPresence path="plugins/example.yml" t={t} socketFactory={factory} />);
    expect(factory).toHaveBeenCalledWith(WS_ENDPOINT);
    act(() => sockets[0]!.open());
    expect(JSON.parse(sockets[0]!.sent[0]!)).toMatchObject({
      type: 'subscribe',
      channels: ['presence'],
    });

    act(() => sockets[0]!.emit(envelope('evt_presence_0001', 'plugins/example.yml', 'editing')));
    act(() => sockets[0]!.emit(envelope('evt_presence_0002', 'plugins/example.yml', 'viewing')));
    act(() => sockets[0]!.emit(envelope('evt_presence_0003', 'other.yml', 'editing')));
    act(() => sockets[0]!.emit(envelope('evt_presence_0004', 'plugins/example.yml', 'bad')));

    expect(screen.getByText('Presence reports: 2')).toBeInTheDocument();
    expect(screen.getByText('Editing: 1')).toBeInTheDocument();
    expect(screen.getByText('Viewing: 1')).toBeInTheDocument();
    expect(document.body.textContent).not.toContain('Do not render me');
    expect(document.body.textContent).not.toContain('other.yml');
  });

  it('does not open a socket in environments without WebSocket support', () => {
    vi.stubGlobal('WebSocket', undefined);
    render(<EditorPresence path="notes.txt" t={t} />);
    expect(screen.getByText('No presence reports')).toBeInTheDocument();
  });
});
