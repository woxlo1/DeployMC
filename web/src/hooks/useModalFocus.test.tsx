import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { useRef, useState } from 'react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { useModalFocus } from './useModalFocus';

function Harness({ onClose }: { readonly onClose: () => void }) {
  const [open, setOpen] = useState(false);
  const dialogRef = useRef<HTMLDivElement>(null);
  const firstRef = useRef<HTMLInputElement>(null);
  const close = () => {
    setOpen(false);
    onClose();
  };
  const handleKeyDown = useModalFocus(dialogRef, {
    active: open,
    onClose: close,
    initialFocusRef: firstRef,
  });

  return (
    <>
      <button type="button" onClick={() => setOpen(true)}>
        Open
      </button>
      {open ? (
        <div ref={dialogRef} role="dialog" tabIndex={-1} onKeyDown={handleKeyDown}>
          <input ref={firstRef} aria-label="First" />
          <button type="button">Middle</button>
          <button type="button">Last</button>
        </div>
      ) : null}
    </>
  );
}

describe('useModalFocus', () => {
  afterEach(() => cleanup());

  it('moves focus inside the dialog and restores it after Escape', () => {
    const onClose = vi.fn();
    render(<Harness onClose={onClose} />);
    const opener = screen.getByRole('button', { name: 'Open' });
    opener.focus();

    fireEvent.click(opener);

    const dialog = screen.getByRole('dialog');
    expect(document.activeElement).toBe(screen.getByRole('textbox', { name: 'First' }));

    fireEvent.keyDown(dialog, { key: 'Escape' });
    expect(onClose).toHaveBeenCalledTimes(1);
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(document.activeElement).toBe(opener);
  });

  it('wraps Tab and Shift+Tab inside the dialog', () => {
    render(<Harness onClose={() => undefined} />);
    const opener = screen.getByRole('button', { name: 'Open' });
    fireEvent.click(opener);
    const dialog = screen.getByRole('dialog');
    const first = screen.getByRole('textbox', { name: 'First' });
    const last = screen.getByRole('button', { name: 'Last' });

    last.focus();
    fireEvent.keyDown(dialog, { key: 'Tab' });
    expect(document.activeElement).toBe(first);

    fireEvent.keyDown(dialog, { key: 'Tab', shiftKey: true });
    expect(document.activeElement).toBe(last);
  });
});
