import { describe, expect, it } from 'vitest';
import { isEditorLanguage, languageForPath, resolveLanguage } from './language';

describe('editor language modes', () => {
  it('maps supported names to display-only modes', () => {
    expect(languageForPath('plugins/config.yml')).toBe('yaml');
    expect(languageForPath('plugins/config.YAML')).toBe('yaml');
    expect(languageForPath('plugins/config.json')).toBe('json');
    expect(languageForPath('plugins/config.toml')).toBe('toml');
    expect(languageForPath('plugins/config.properties')).toBe('properties');
    expect(languageForPath('plugins/readme.md')).toBe('text');
    expect(languageForPath('plugins/library.jar')).toBe('text');
  });

  it('accepts only the closed mode registry', () => {
    expect(isEditorLanguage('auto')).toBe(true);
    expect(isEditorLanguage('json')).toBe(true);
    expect(isEditorLanguage('javascript')).toBe(false);
    expect(resolveLanguage('auto', 'a/b.json')).toBe('json');
    expect(resolveLanguage('text', 'a/b.json')).toBe('text');
  });
});
