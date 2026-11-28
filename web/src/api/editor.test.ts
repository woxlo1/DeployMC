import { afterEach, describe, expect, it, vi } from 'vitest';
import { MAX_EDITOR_BYTES, readTextFile, validateContent, writeTextFile } from './editor';

const TOKEN = 'wp44-fake-token-91ac';
const PATH = 'plugins/example.yml';
const REVISION = `sha256:${'a'.repeat(64)}`;
const REQUEST_ID = 'req_editor_test01';

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json', 'X-Request-Id': REQUEST_ID },
  });
}

function validationPayload(overrides: Record<string, unknown> = {}) {
  return {
    path: PATH,
    matched: true,
    format: 'yaml',
    valid: true,
    issues: [],
    ...overrides,
  };
}

function writeResult(revision = REVISION) {
  return {
    entry: {
      path: PATH,
      kind: 'file',
      size: 8,
      revision,
      lastModified: '2026-11-28T00:00:00Z',
    },
    validation: null,
  };
}

afterEach(() => {
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
});

describe('editor content boundary', () => {
  it('reads bounded UTF-8 content with its full-file revision', async () => {
    const fetchImpl = vi.fn().mockResolvedValue(
      new Response('value: 1', {
        status: 200,
        headers: { ETag: `"${REVISION}"`, 'X-Request-Id': REQUEST_ID },
      }),
    );
    vi.stubGlobal('fetch', fetchImpl);

    await expect(readTextFile(TOKEN, PATH)).resolves.toMatchObject({
      path: PATH,
      text: 'value: 1',
      revision: REVISION,
      etag: `"${REVISION}"`,
      size: 8,
    });
    const [url, init] = fetchImpl.mock.calls[0] as [string, RequestInit];
    expect(url).toBe('/api/v1/files/content?path=plugins%2Fexample.yml');
    expect((init.headers as Headers).get('Authorization')).toBe(`Bearer ${TOKEN}`);
  });

  it('rejects invalid UTF-8 and oversized bodies before UI state', async () => {
    vi.stubGlobal(
      'fetch',
      vi
        .fn()
        .mockResolvedValueOnce(
          new Response(new Uint8Array([0xff]), {
            status: 200,
            headers: { ETag: `"${REVISION}"` },
          }),
        )
        .mockResolvedValueOnce(
          new Response(new Uint8Array(MAX_EDITOR_BYTES + 1), {
            status: 200,
            headers: { ETag: `"${REVISION}"` },
          }),
        ),
    );

    await expect(readTextFile(TOKEN, PATH)).rejects.toMatchObject({
      reason: 'invalid-response',
    });
    await expect(readTextFile(TOKEN, PATH)).rejects.toMatchObject({
      reason: 'invalid-response',
    });
  });

  it('never requests content for an unsafe path', async () => {
    const fetchImpl = vi.fn();
    vi.stubGlobal('fetch', fetchImpl);
    await expect(readTextFile(TOKEN, '../secret')).rejects.toMatchObject({
      reason: 'invalid-response',
    });
    expect(fetchImpl).not.toHaveBeenCalled();
  });

  it('parses server validation findings and keeps their positions', async () => {
    const fetchImpl = vi.fn().mockResolvedValue(
      jsonResponse(
        validationPayload({
          valid: false,
          issues: [
            {
              severity: 'ERROR',
              code: 'yaml.syntax',
              pointer: '/value',
              line: 2,
              column: 4,
              offset: 12,
              detail: 'Localized server detail',
              parameters: ['value'],
            },
          ],
        }),
      ),
    );
    vi.stubGlobal('fetch', fetchImpl);

    const report = await validateContent(TOKEN, PATH, 'value: [\n');
    expect(report).toMatchObject({
      path: PATH,
      matched: true,
      format: 'yaml',
      valid: false,
      findings: [{ code: 'yaml.syntax', line: 2, column: 4, offset: 12 }],
    });
    const [, init] = fetchImpl.mock.calls[0] as [string, RequestInit];
    expect(JSON.parse(init.body as string)).toEqual({ path: PATH, content: 'value: [\n' });
  });

  it('rejects malformed validation responses', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(jsonResponse(validationPayload({ issues: [{ code: 'BAD' }] }))),
    );
    await expect(validateContent(TOKEN, PATH, 'value: 1')).rejects.toMatchObject({
      reason: 'invalid-response',
    });
  });

  it('writes UTF-8 bytes with the read revision as If-Match', async () => {
    const fetchImpl = vi.fn().mockResolvedValueOnce(
      new Response(JSON.stringify(writeResult()), {
        status: 200,
        headers: {
          'Content-Type': 'application/json',
          ETag: `"${REVISION}"`,
          'X-Request-Id': REQUEST_ID,
        },
      }),
    );
    vi.stubGlobal('fetch', fetchImpl);

    await expect(writeTextFile(TOKEN, PATH, 'value: 1', REVISION)).resolves.toMatchObject({
      entry: { path: PATH, revision: REVISION },
      validation: null,
    });
    const [url, init] = fetchImpl.mock.calls[0] as [string, RequestInit];
    expect(url).toBe('/api/v1/files/content?path=plugins%2Fexample.yml');
    expect(init.method).toBe('PUT');
    expect((init.headers as Headers).get('If-Match')).toBe(REVISION);
    expect((init.headers as Headers).get('Content-Type')).toBe('application/octet-stream');
    expect(new TextDecoder().decode(init.body as ArrayBuffer)).toBe('value: 1');
  });

  it('rejects writes without a valid revision', async () => {
    const fetchImpl = vi.fn();
    vi.stubGlobal('fetch', fetchImpl);
    await expect(writeTextFile(TOKEN, PATH, 'value: 1', 'stale')).rejects.toMatchObject({
      reason: 'invalid-response',
    });
    expect(fetchImpl).not.toHaveBeenCalled();
  });
});
