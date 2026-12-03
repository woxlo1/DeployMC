import { cleanup, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { createTranslator } from '../i18n';
import { RestartReconnectPanel } from './RestartReconnectPanel';

const t = createTranslator('en');

describe('RestartReconnectPanel', () => {
  afterEach(() => {
    cleanup();
    vi.unstubAllGlobals();
  });

  it('shows progress and never reports verified from readiness alone', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async () => ({ ok: true }) as Response),
    );
    render(<RestartReconnectPanel t={t} active maxElapsedMs={0} />);

    expect(screen.getByRole('heading', { name: 'Restart reconnection' })).toBeInTheDocument();
    expect(screen.getByRole('status')).toHaveAttribute('data-verified', 'false');
    expect(
      screen.getByText('Not verified yet; waiting for VERIFYING or SUCCEEDED.'),
    ).toBeInTheDocument();
  });

  it('shows verified only with persisted VERIFYING or SUCCEEDED state', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async () => ({ ok: true }) as Response),
    );
    render(<RestartReconnectPanel t={t} active transactionState={async () => 'VERIFYING'} />);

    expect(
      await screen.findByText('Persisted transaction is VERIFYING or SUCCEEDED.'),
    ).toBeInTheDocument();
    expect(screen.getByRole('status')).toHaveAttribute('data-verified', 'true');
    expect(screen.getByText('VERIFYING')).toBeInTheDocument();
    expect(
      screen.queryByText('Not verified yet; waiting for VERIFYING or SUCCEEDED.'),
    ).not.toBeInTheDocument();
  });
});
