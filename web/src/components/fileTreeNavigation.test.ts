import { describe, expect, it } from 'vitest';
import type { FileEntry } from '../api/files';
import { buildTreeRows, type TreeRow } from './fileTree';
import { treeKeyAction } from './fileTreeNavigation';

function entry(path: string, kind: FileEntry['kind'] = 'file'): FileEntry {
  return {
    path,
    kind,
    size: 0,
    revision: '"sha256:abc"',
    lastModified: '2026-11-28T00:00:00Z',
  };
}

const rows: readonly TreeRow[] = buildTreeRows(
  {
    '.': [entry('alpha', 'directory'), entry('z.txt')],
    alpha: [entry('alpha/beta', 'directory'), entry('alpha/note.txt')],
    'alpha/beta': [entry('alpha/beta/deep.txt')],
  },
  new Set(['alpha', 'alpha/beta']),
);

describe('tree keyboard navigation', () => {
  it('moves linearly with ArrowUp, ArrowDown, Home, and End without wrapping', () => {
    expect(treeKeyAction(rows, 'alpha', 'ArrowDown', new Set())).toEqual({
      kind: 'focus',
      path: 'alpha/beta',
    });
    expect(treeKeyAction(rows, 'alpha/beta', 'ArrowUp', new Set())).toEqual({
      kind: 'focus',
      path: 'alpha',
    });
    expect(treeKeyAction(rows, 'z.txt', 'Home', new Set())).toEqual({
      kind: 'focus',
      path: 'alpha',
    });
    expect(treeKeyAction(rows, 'alpha', 'End', new Set())).toEqual({
      kind: 'focus',
      path: 'z.txt',
    });
    expect(treeKeyAction(rows, 'z.txt', 'ArrowDown', new Set())).toEqual({ kind: 'none' });
    expect(treeKeyAction(rows, 'alpha', 'ArrowUp', new Set())).toEqual({ kind: 'none' });
  });

  it('expands and collapses directories with horizontal arrows', () => {
    expect(treeKeyAction(rows, 'alpha', 'ArrowRight', new Set())).toEqual({
      kind: 'toggle',
      path: 'alpha',
    });
    expect(treeKeyAction(rows, 'alpha', 'ArrowRight', new Set(['alpha']))).toEqual({
      kind: 'focus',
      path: 'alpha/beta',
    });
    expect(
      treeKeyAction(rows, 'alpha/beta', 'ArrowLeft', new Set(['alpha', 'alpha/beta'])),
    ).toEqual({ kind: 'toggle', path: 'alpha/beta' });
    expect(treeKeyAction(rows, 'alpha/note.txt', 'ArrowRight', new Set(['alpha']))).toEqual({
      kind: 'none',
    });
  });

  it('moves to the parent when a directory is already collapsed', () => {
    expect(treeKeyAction(rows, 'alpha/beta/deep.txt', 'ArrowLeft', new Set(['alpha']))).toEqual({
      kind: 'focus',
      path: 'alpha/beta',
    });
  });

  it('ignores unknown paths and keys', () => {
    expect(treeKeyAction(rows, 'missing', 'ArrowDown', new Set())).toEqual({ kind: 'none' });
    expect(treeKeyAction(rows, 'alpha', 'Tab', new Set())).toEqual({ kind: 'none' });
  });
});
