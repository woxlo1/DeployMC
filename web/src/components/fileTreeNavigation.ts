import type { TreeRow } from './fileTree';

export type TreeKeyAction =
  | { readonly kind: 'focus'; readonly path: string }
  | { readonly kind: 'toggle'; readonly path: string }
  | { readonly kind: 'none' };

/**
 * Maps a tree-navigation key to a bounded action over the already validated,
 * ordered row list. It never wraps, expands unchecked paths, or mutates state.
 */
export function treeKeyAction(
  rows: readonly TreeRow[],
  path: string,
  key: string,
  expanded: ReadonlySet<string>,
): TreeKeyAction {
  const index = rows.findIndex((row) => row.entry.path === path);
  if (index < 0) {
    return { kind: 'none' };
  }
  const row = rows[index];
  if (row === undefined) {
    return { kind: 'none' };
  }

  switch (key) {
    case 'ArrowDown': {
      const next = rows[index + 1];
      return next === undefined ? { kind: 'none' } : { kind: 'focus', path: next.entry.path };
    }
    case 'ArrowUp': {
      const previous = rows[index - 1];
      return previous === undefined
        ? { kind: 'none' }
        : { kind: 'focus', path: previous.entry.path };
    }
    case 'Home': {
      const first = rows[0];
      return first === undefined ? { kind: 'none' } : { kind: 'focus', path: first.entry.path };
    }
    case 'End': {
      const last = rows[rows.length - 1];
      return last === undefined ? { kind: 'none' } : { kind: 'focus', path: last.entry.path };
    }
    case 'ArrowRight': {
      if (row.entry.kind !== 'directory') {
        return { kind: 'none' };
      }
      if (!expanded.has(path)) {
        return { kind: 'toggle', path };
      }
      for (let next = index + 1; next < rows.length; next += 1) {
        const candidate = rows[next];
        if (candidate === undefined || candidate.depth <= row.depth) {
          break;
        }
        if (candidate.depth === row.depth + 1) {
          return { kind: 'focus', path: candidate.entry.path };
        }
      }
      return { kind: 'none' };
    }
    case 'ArrowLeft': {
      if (row.entry.kind === 'directory' && expanded.has(path)) {
        return { kind: 'toggle', path };
      }
      for (let previous = index - 1; previous >= 0; previous -= 1) {
        const candidate = rows[previous];
        if (candidate !== undefined && candidate.depth < row.depth) {
          return { kind: 'focus', path: candidate.entry.path };
        }
      }
      return { kind: 'none' };
    }
    default:
      return { kind: 'none' };
  }
}
