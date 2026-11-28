/**
 * CSP-compatible worker wrapper.
 *
 * The worker is a same-origin module emitted by Vite; no remote script, inline code, or token is
 * involved. Environments without `Worker` use the same deterministic local lint synchronously.
 */
import { isEditorLanguage, type EditorLanguage } from './language';
import { lintText, MAX_LOCAL_FINDINGS, type LocalFinding } from './lint';

interface LintRequest {
  readonly id: number;
  readonly text: string;
  readonly language: EditorLanguage;
}

interface LintResponse {
  readonly id: number;
  readonly findings: readonly LocalFinding[];
}

interface PendingRequest {
  readonly resolve: (findings: readonly LocalFinding[]) => void;
  readonly text: string;
  readonly language: EditorLanguage;
}

export interface LintClient {
  readonly usesWorker: boolean;
  lint(text: string, language: EditorLanguage): Promise<readonly LocalFinding[]>;
  dispose(): void;
}

function isFinding(value: unknown): value is LocalFinding {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const finding = value as Record<string, unknown>;
  return (
    typeof finding.code === 'string' &&
    finding.code.length <= 128 &&
    typeof finding.line === 'number' &&
    Number.isSafeInteger(finding.line) &&
    finding.line >= 1 &&
    finding.line <= 50000 &&
    typeof finding.column === 'number' &&
    Number.isSafeInteger(finding.column) &&
    finding.column >= 1 &&
    finding.column <= 1000000 &&
    typeof finding.offset === 'number' &&
    Number.isSafeInteger(finding.offset) &&
    finding.offset >= 0 &&
    finding.offset <= 2000000
  );
}

function localClient(): LintClient {
  return {
    usesWorker: false,
    lint: (text, language) => Promise.resolve(lintText(text, language)),
    dispose: () => undefined,
  };
}

/** Creates a worker client, falling back to the shared local lint when workers are unavailable. */
export function createLintWorker(): LintClient {
  if (typeof Worker === 'undefined') {
    return localClient();
  }
  let worker: Worker;
  try {
    worker = new Worker(new URL('./editorLint.worker.ts', import.meta.url), { type: 'module' });
  } catch {
    return localClient();
  }

  let nextId = 0;
  let failed = false;
  const pending = new Map<number, PendingRequest>();

  const settle = (id: number, findings: readonly LocalFinding[] | null): void => {
    const request = pending.get(id);
    if (request === undefined) {
      return;
    }
    pending.delete(id);
    request.resolve(findings ?? lintText(request.text, request.language));
  };

  worker.onmessage = (event: MessageEvent<LintResponse>) => {
    const response = event.data;
    if (typeof response?.id !== 'number' || !Number.isSafeInteger(response.id)) {
      return;
    }
    if (
      !Array.isArray(response.findings) ||
      response.findings.length > MAX_LOCAL_FINDINGS ||
      !response.findings.every(isFinding)
    ) {
      settle(response.id, null);
      return;
    }
    settle(response.id, response.findings);
  };

  worker.onerror = () => {
    failed = true;
    for (const id of [...pending.keys()]) {
      settle(id, null);
    }
  };

  return {
    usesWorker: true,
    lint: (text, language) => {
      if (failed || !isEditorLanguage(language)) {
        return Promise.resolve(lintText(text, language));
      }
      const id = nextId + 1;
      nextId = id;
      return new Promise((resolve) => {
        pending.set(id, { resolve, text, language });
        const request: LintRequest = { id, text, language };
        try {
          worker.postMessage(request);
        } catch {
          settle(id, null);
        }
      });
    },
    dispose: () => {
      worker.terminate();
      pending.clear();
    },
  };
}
