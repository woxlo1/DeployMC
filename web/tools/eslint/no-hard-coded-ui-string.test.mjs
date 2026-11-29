import { describe, expect, it } from 'vitest';
import { noHardCodedUiString } from './no-hard-coded-ui-string.mjs';

function collect() {
  const reports = [];
  const listeners = noHardCodedUiString.create({
    report: (descriptor) => reports.push(descriptor),
  });
  return { listeners, reports };
}

describe('no-hard-coded-ui-string', () => {
  it('reports sentence-like JSX text', () => {
    const { listeners, reports } = collect();

    listeners.JSXText({ type: 'JSXText', value: 'Secure deployment for servers' });

    expect(reports).toHaveLength(1);
    expect(reports[0].messageId).toBe('hardCoded');
  });

  it('allows whitespace, catalog keys, and short labels', () => {
    const { listeners, reports } = collect();

    listeners.JSXText({ type: 'JSXText', value: '\n      ' });
    listeners.JSXExpressionContainer({
      type: 'JSXExpressionContainer',
      expression: { type: 'Literal', value: 'shell.nav.files' },
    });
    listeners.JSXText({ type: 'JSXText', value: 'Dashboard' });

    expect(reports).toHaveLength(0);
  });

  it('reports user-facing attribute strings but ignores non-prose attributes', () => {
    const { listeners, reports } = collect();

    listeners.JSXAttribute({
      type: 'JSXAttribute',
      name: { name: 'aria-label' },
      value: { type: 'Literal', value: 'Open keyboard shortcuts' },
    });
    listeners.JSXAttribute({
      type: 'JSXAttribute',
      name: { name: 'id' },
      value: { type: 'Literal', value: 'doctor-token' },
    });

    expect(reports).toHaveLength(1);
  });
});
