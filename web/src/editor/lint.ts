/**
 * Small, deterministic convenience lint used only for immediate editor feedback.
 *
 * It is not a parser and never decides whether a file may be saved. The server validation endpoint
 * is authoritative; these findings have stable catalog keys and no localized prose.
 */
import type { EditorLanguage } from './language';

export const MAX_LOCAL_FINDINGS = 32;

export interface LocalFinding {
  readonly code: string;
  readonly line: number;
  readonly column: number;
  readonly offset: number;
}

interface OpenBracket {
  readonly character: string;
  readonly offset: number;
}

const BRACKET_CODES = {
  bracket: 'editor.lint.bracket',
  unterminatedString: 'editor.lint.unterminatedString',
} as const;

function positionAt(text: string, offset: number): { line: number; column: number } {
  let line = 1;
  let lineStart = 0;
  for (let index = 0; index < offset && index < text.length; index += 1) {
    if (text.charCodeAt(index) === 0x0a) {
      line += 1;
      lineStart = index + 1;
    }
  }
  return { line, column: offset - lineStart + 1 };
}

function finding(text: string, offset: number, code: string): LocalFinding {
  return { code, offset, ...positionAt(text, offset) };
}

function isBracketLanguage(language: EditorLanguage): boolean {
  return language === 'yaml' || language === 'json' || language === 'toml';
}

/** Reports only balanced delimiter and unterminated string hints in bounded output order. */
export function lintText(text: string, language: EditorLanguage): readonly LocalFinding[] {
  if (!isBracketLanguage(language)) {
    return [];
  }
  const findings: LocalFinding[] = [];
  const stack: OpenBracket[] = [];
  let quote: string | null = null;
  let escaped = false;

  for (let offset = 0; offset < text.length; offset += 1) {
    const character = text[offset] as string;
    if (quote !== null) {
      if (escaped) {
        escaped = false;
      } else if (character === '\\') {
        escaped = true;
      } else if (character === quote) {
        quote = null;
      }
      continue;
    }
    if (character === '"' || character === "'") {
      quote = character;
      continue;
    }
    if (character === '{' || character === '[') {
      stack.push({ character, offset });
      continue;
    }
    if (character === '}' || character === ']') {
      const expected = character === '}' ? '{' : '[';
      const open = stack.pop();
      if (open === undefined || open.character !== expected) {
        findings.push(finding(text, offset, BRACKET_CODES.bracket));
        if (open !== undefined) {
          stack.push(open);
        }
        if (findings.length >= MAX_LOCAL_FINDINGS) {
          return findings;
        }
      }
    }
  }

  if (quote !== null) {
    findings.push(finding(text, text.length, BRACKET_CODES.unterminatedString));
  }
  for (let index = stack.length - 1; index >= 0; index -= 1) {
    if (findings.length >= MAX_LOCAL_FINDINGS) {
      break;
    }
    const open = stack[index] as OpenBracket;
    findings.push(finding(text, open.offset, BRACKET_CODES.bracket));
  }
  return findings;
}
