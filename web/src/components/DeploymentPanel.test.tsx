import { fireEvent, render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { DeploymentPanel } from './DeploymentPanel';

const t = (key: string) => key;

describe('DeploymentPanel', () => {
  it('shows NOT_IMPLEMENTED and no fake backend success', () => {
    render(<DeploymentPanel t={t} />);
    expect(screen.getByText('deployment.notImplemented')).toBeInTheDocument();
    expect(screen.getByText('deployment.timeline.notImplemented')).toBeInTheDocument();
    expect(screen.getByText('deployment.history.notImplemented')).toBeInTheDocument();
    expect(screen.queryByText('ROLLED_BACK')).not.toBeInTheDocument();
    expect(screen.queryByText('PASSED')).not.toBeInTheDocument();
    expect(screen.queryByText('SUCCEEDED')).not.toBeInTheDocument();
  });

  it('has drag-drop area, restart options, confirmation, history, detail, rollback, cancellation', () => {
    render(<DeploymentPanel t={t} />);
    expect(screen.getAllByLabelText('deployment.drop.label').length).toBeGreaterThan(0);
    expect(screen.getByText('deployment.restart.none')).toBeInTheDocument();
    expect(screen.getByText('deployment.restart.shutdownOnly')).toBeInTheDocument();
    expect(screen.getByText('deployment.restart.spigotRestartScript')).toBeInTheDocument();
    expect(screen.getByText('deployment.history.search')).toBeInTheDocument();
    expect(screen.getByText('deployment.detail.title')).toBeInTheDocument();
    expect(screen.getByText('deployment.rollback')).toBeInTheDocument();
    expect(screen.getByText('deployment.cancellation')).toBeInTheDocument();

    fireEvent.click(screen.getByText('deployment.confirm.open'));
    expect(screen.getByRole('alertdialog')).toBeInTheDocument();
    expect(screen.getByText('deployment.confirm.submit')).toBeDisabled();
    fireEvent.click(screen.getByText('deployment.confirm.cancel'));
    expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();
  });
});
