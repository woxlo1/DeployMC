import { useEffect, type KeyboardEvent as ReactKeyboardEvent, type RefObject } from 'react';

const FOCUSABLES = [
  'button:not([disabled])',
  '[href]',
  'input:not([disabled])',
  'select:not([disabled])',
  'textarea:not([disabled])',
  '[tabindex]:not([tabindex="-1"]):not([disabled])',
].join(', ');

interface UseModalFocusOptions {
  readonly active: boolean;
  readonly onClose: () => void;
  readonly initialFocusRef?: RefObject<HTMLElement | null>;
}

function focusableElements(container: HTMLElement): HTMLElement[] {
  return Array.from(container.querySelectorAll<HTMLElement>(FOCUSABLES));
}

/**
 * Applies modal focus behavior: remembers the opener, moves focus inside the
 * dialog, traps Tab/Shift+Tab, closes on Escape, and restores focus on exit.
 */
export function useModalFocus(
  containerRef: RefObject<HTMLElement | null>,
  options: UseModalFocusOptions,
): (event: ReactKeyboardEvent<HTMLElement>) => void {
  const { active, onClose, initialFocusRef } = options;

  useEffect(() => {
    if (!active) {
      return;
    }
    const previous = document.activeElement as HTMLElement | null;
    const container = containerRef.current;
    const target =
      initialFocusRef?.current ?? focusableElements(container ?? document.body)[0] ?? container;
    target?.focus();
    return () => previous?.focus();
  }, [active, containerRef, initialFocusRef]);

  return (event: ReactKeyboardEvent<HTMLElement>): void => {
    if (event.key === 'Escape') {
      event.preventDefault();
      onClose();
      return;
    }
    if (event.key !== 'Tab' || containerRef.current === null) {
      return;
    }
    const focusables = focusableElements(containerRef.current);
    const first = focusables[0];
    const last = focusables[focusables.length - 1];
    if (first === undefined || last === undefined) {
      event.preventDefault();
      containerRef.current.focus();
      return;
    }
    if (event.shiftKey && document.activeElement === first) {
      event.preventDefault();
      last.focus();
    } else if (!event.shiftKey && document.activeElement === last) {
      event.preventDefault();
      first.focus();
    }
  };
}
