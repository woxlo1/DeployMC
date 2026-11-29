import { describe, expect, it } from 'vitest';

import type { AnalysisBundle } from './bundleAnalysis';
import { normalizeModuleId, reactVendorChunk, summarizeBundle } from './bundleAnalysis';

const CWD = 'C:/repo/web';

function chunk(overrides: Record<string, unknown>) {
  return {
    type: 'chunk',
    fileName: 'assets/index.js',
    code: 'console.log(1);',
    isEntry: false,
    isDynamicEntry: false,
    name: 'index',
    modules: {},
    ...overrides,
  };
}

describe('bundle analysis', () => {
  it('normalizes absolute and virtual module ids without host-specific paths', () => {
    expect(normalizeModuleId('C:/repo/web/src/App.tsx', CWD)).toBe('src/App.tsx');
    expect(normalizeModuleId('\0vite/preload-helper', CWD)).toBe('virtual:vite/preload-helper');
  });

  it('assigns React packages to the vendor chunk only', () => {
    expect(reactVendorChunk('C:\\repo\\web\\node_modules\\react\\index.js')).toBe('react-vendor');
    expect(reactVendorChunk('/repo/web/node_modules/react-dom/client.js')).toBe('react-vendor');
    expect(reactVendorChunk('/repo/web/node_modules/scheduler/index.js')).toBe('react-vendor');
    expect(reactVendorChunk('/repo/web/src/App.tsx')).toBeUndefined();
  });

  it('summarizes chunks and assets deterministically', () => {
    const bundle = {
      'assets/index.js': chunk({
        fileName: 'assets/index.js',
        isEntry: true,
        modules: {
          'C:/repo/web/src/main.tsx': { renderedLength: 12 },
          'C:/repo/web/src/App.tsx': { renderedLength: 30 },
        },
      }),
      'assets/react-vendor-a.js': chunk({
        fileName: 'assets/react-vendor-a.js',
        code: 'vendor',
        modules: { 'C:/repo/web/node_modules/react/index.js': { renderedLength: 20 } },
      }),
      'assets/ja-b.js': chunk({
        fileName: 'assets/ja-b.js',
        code: 'lazy',
        isDynamicEntry: true,
        modules: { 'C:/repo/web/src/locales/ja.json': { renderedLength: 8 } },
      }),
      'assets/editorLint.worker-c.js': chunk({
        fileName: 'assets/editorLint.worker-c.js',
        code: 'worker',
        modules: { 'C:/repo/web/src/editor/worker.ts': { renderedLength: 4 } },
      }),
      'assets/index.css': {
        type: 'asset',
        fileName: 'assets/index.css',
        source: 'body{}',
      },
    } as unknown as AnalysisBundle;

    const report = summarizeBundle(bundle, CWD);

    expect(report.version).toBe(1);
    expect(report.chunks.map((item) => item.fileName)).toEqual([
      'assets/editorLint.worker-c.js',
      'assets/index.js',
      'assets/ja-b.js',
      'assets/react-vendor-a.js',
    ]);
    expect(report.chunks.map((item) => item.kind)).toEqual(['worker', 'entry', 'lazy', 'vendor']);
    expect(report.chunks[1]?.modules).toEqual([
      { id: 'src/App.tsx', bytes: 30 },
      { id: 'src/main.tsx', bytes: 12 },
    ]);
    expect(report.totals).toEqual({ jsBytes: 31, cssBytes: 6, assetBytes: 6 });
    expect(JSON.stringify(report)).toBe(JSON.stringify(summarizeBundle(bundle, CWD)));
  });
});
