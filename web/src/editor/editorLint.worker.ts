/** Same-origin module worker. The host CSP allows `worker-src 'self' blob:` without remote code. */
import { isEditorLanguage, type EditorLanguage } from './language';
import { lintText, type LocalFinding } from './lint';

interface LintRequest {
  readonly id: number;
  readonly text: string;
  readonly language: EditorLanguage;
}

interface LintResponse {
  readonly id: number;
  readonly findings: readonly LocalFinding[];
}

const scope = self as unknown as {
  onmessage: ((event: MessageEvent<LintRequest>) => void) | null;
  postMessage: (message: LintResponse) => void;
};

scope.onmessage = (event: MessageEvent<LintRequest>) => {
  const request = event.data;
  if (
    typeof request.id !== 'number' ||
    !Number.isSafeInteger(request.id) ||
    typeof request.text !== 'string' ||
    !isEditorLanguage(request.language)
  ) {
    return;
  }
  const response: LintResponse = {
    id: request.id,
    findings: lintText(request.text, request.language as EditorLanguage),
  };
  scope.postMessage(response);
};
