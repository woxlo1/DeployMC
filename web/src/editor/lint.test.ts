import { describe, expect, it } from 'vitest';
import { lintText } from './lint';

describe('local editor lint', () => {
  it('reports unbalanced delimiters with stable positions', () => {
    expect(lintText('value: [1, 2\n', 'yaml')).toEqual([
      { code: 'editor.lint.bracket', line: 1, column: 8, offset: 7 },
    ]);
  });

  it('reports unmatched closers and unterminated strings', () => {
    expect(lintText('{"a": 1]', 'json')).toEqual([
      { code: 'editor.lint.bracket', line: 1, column: 8, offset: 7 },
      { code: 'editor.lint.bracket', line: 1, column: 1, offset: 0 },
    ]);
    expect(lintText('{"a": "x}', 'json')).toEqual([
      { code: 'editor.lint.unterminatedString', line: 1, column: 10, offset: 9 },
      { code: 'editor.lint.bracket', line: 1, column: 1, offset: 0 },
    ]);
  });

  it('ignores delimiters inside strings and does not lint prose formats', () => {
    expect(lintText('{"a": "[not closed"}', 'json')).toEqual([]);
    expect(lintText('value: [1, 2', 'text')).toEqual([]);
    expect(lintText('value=[\n', 'properties')).toEqual([]);
  });
});
