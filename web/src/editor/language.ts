/** Display-only language modes. Server validation always decides the authoritative file format. */
export const EDITOR_LANGUAGES = ['auto', 'yaml', 'json', 'toml', 'properties', 'text'] as const;

export type EditorLanguage = (typeof EDITOR_LANGUAGES)[number];

export function isEditorLanguage(value: string): value is EditorLanguage {
  return (EDITOR_LANGUAGES as readonly string[]).includes(value);
}

/** Maps a sandbox-relative file name to a display mode without interpreting its contents. */
export function languageForPath(path: string): EditorLanguage {
  const name = path.slice(path.lastIndexOf('/') + 1).toLowerCase();
  if (name.endsWith('.yml') || name.endsWith('.yaml')) {
    return 'yaml';
  }
  if (name.endsWith('.json')) {
    return 'json';
  }
  if (name.endsWith('.toml')) {
    return 'toml';
  }
  if (name.endsWith('.properties')) {
    return 'properties';
  }
  if (name.endsWith('.md') || name.endsWith('.txt') || name.endsWith('.log')) {
    return 'text';
  }
  return 'text';
}

/** Resolves an explicit or automatic display mode. */
export function resolveLanguage(mode: EditorLanguage, path: string): EditorLanguage {
  return mode === 'auto' ? languageForPath(path) : mode;
}
