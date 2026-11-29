import { useRef } from 'react';
import type { ShortcutDefinition } from '../app/shortcuts';
import type { Translator } from '../i18n';
import { useModalFocus } from '../hooks/useModalFocus';
import { SHELL_KEYS } from '../i18n/keys';

interface ShortcutHelpDialogProps {
  readonly t: Translator;
  readonly definitions: readonly ShortcutDefinition[];
  readonly onClose: () => void;
}

/** Modal shortcut reference with focus restoration and a simple focus trap. */
export function ShortcutHelpDialog({ t, definitions, onClose }: ShortcutHelpDialogProps) {
  const dialogRef = useRef<HTMLDivElement>(null);
  const closeRef = useRef<HTMLButtonElement>(null);
  const handleKeyDown = useModalFocus(dialogRef, {
    active: true,
    onClose,
    initialFocusRef: closeRef,
  });

  return (
    <div
      className="dialog-backdrop"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) {
          onClose();
        }
      }}
    >
      <div
        ref={dialogRef}
        className="dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="shortcut-help-title"
        tabIndex={-1}
        onKeyDown={handleKeyDown}
      >
        <h2 id="shortcut-help-title">{t(SHELL_KEYS.shortcutsTitle)}</h2>
        <p>{t(SHELL_KEYS.shortcutsDescription)}</p>
        <table className="shortcut-table">
          <thead>
            <tr>
              <th scope="col">{t(SHELL_KEYS.shortcutsAction)}</th>
              <th scope="col">{t(SHELL_KEYS.shortcutsKeys)}</th>
            </tr>
          </thead>
          <tbody>
            {definitions.map((definition) => (
              <tr key={definition.id}>
                <td>{t(definition.labelKey)}</td>
                <td>
                  <kbd>{definition.combo}</kbd>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
        <button ref={closeRef} type="button" onClick={onClose}>
          {t(SHELL_KEYS.shortcutsClose)}
        </button>
      </div>
    </div>
  );
}
