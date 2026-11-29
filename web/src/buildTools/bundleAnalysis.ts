import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname, relative, resolve, sep } from 'node:path';

import type { Plugin } from 'vite';

export interface AnalysisChunk {
  type: 'chunk';
  fileName: string;
  code: string;
  isEntry: boolean;
  isDynamicEntry: boolean;
  name: string;
  modules: Record<string, { renderedLength?: number }>;
}

export interface AnalysisAsset {
  type: 'asset';
  fileName: string;
  source: string | Uint8Array;
}

export type AnalysisBundle = Record<string, AnalysisChunk | AnalysisAsset>;

export interface BundleModule {
  id: string;
  bytes: number;
}

export interface BundleChunk {
  fileName: string;
  kind: 'entry' | 'lazy' | 'vendor' | 'worker';
  bytes: number;
  modules: BundleModule[];
}

export interface BundleReport {
  version: 1;
  chunks: BundleChunk[];
  assets: Array<{ fileName: string; bytes: number }>;
  totals: { jsBytes: number; cssBytes: number; assetBytes: number };
}

export function normalizeModuleId(id: string, cwd: string): string {
  const virtual = id.startsWith('\0');
  const raw = virtual ? id.slice(1) : id;
  const absolute = raw.startsWith(cwd) ? raw : resolve(cwd, raw);
  const normalized = relative(cwd, absolute).split(sep).join('/');
  return virtual ? `virtual:${normalized}` : normalized;
}

export function reactVendorChunk(id: string): string | undefined {
  const normalized = id.replace(/\\/g, '/');
  if (
    normalized.includes('/node_modules/react/') ||
    normalized.includes('/node_modules/react-dom/') ||
    normalized.includes('/node_modules/scheduler/')
  ) {
    return 'react-vendor';
  }
  return undefined;
}

function chunkKind(chunk: AnalysisChunk): BundleChunk['kind'] {
  if (/(^|\/)editorLint\.worker[^/]*\.js$/.test(chunk.fileName)) return 'worker';
  if (chunk.fileName.startsWith('assets/react-vendor')) return 'vendor';
  if (chunk.isEntry) return 'entry';
  return 'lazy';
}

export function summarizeBundle(bundle: AnalysisBundle, cwd: string): BundleReport {
  const chunks: BundleChunk[] = Object.values(bundle)
    .filter((item): item is AnalysisChunk => item.type === 'chunk')
    .map((chunk) => ({
      fileName: chunk.fileName,
      kind: chunkKind(chunk),
      bytes: Buffer.byteLength(chunk.code, 'utf8'),
      modules: Object.entries(chunk.modules)
        .map(([id, module]) => ({
          id: normalizeModuleId(id, cwd),
          bytes: module.renderedLength ?? 0,
        }))
        .sort((left, right) => right.bytes - left.bytes || left.id.localeCompare(right.id)),
    }))
    .sort((left, right) => left.fileName.localeCompare(right.fileName));

  const assets = Object.values(bundle)
    .filter((item): item is AnalysisAsset => item.type === 'asset')
    .map((item) => ({ fileName: item.fileName, bytes: item.source.length }))
    .sort((left, right) => left.fileName.localeCompare(right.fileName));

  const jsBytes = chunks.reduce((total, chunk) => total + chunk.bytes, 0);
  const cssBytes = assets
    .filter((asset) => asset.fileName.endsWith('.css'))
    .reduce((total, asset) => total + asset.bytes, 0);
  const assetBytes = assets.reduce((total, asset) => total + asset.bytes, 0);

  return { version: 1, chunks, assets, totals: { jsBytes, cssBytes, assetBytes } };
}

export function bundleAnalysisPlugin(reportPath: string): Plugin {
  return {
    name: 'deploymc-bundle-analysis',
    generateBundle(_options, bundle) {
      const report = summarizeBundle(bundle as unknown as AnalysisBundle, process.cwd());
      mkdirSync(dirname(reportPath), { recursive: true });
      writeFileSync(reportPath, `${JSON.stringify(report, null, 2)}\n`, 'utf8');
    },
  };
}
