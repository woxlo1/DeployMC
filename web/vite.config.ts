import { resolve } from 'node:path';

import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

import { bundleAnalysisPlugin, reactVendorChunk } from './src/buildTools/bundleAnalysis';

const sourceMaps = process.env.DEPLOYMC_SOURCEMAPS === '1';

export default defineConfig({
  plugins: [react(), bundleAnalysisPlugin(resolve(process.cwd(), 'reports/bundle-analysis.json'))],
  build: {
    target: 'es2022',
    sourcemap: sourceMaps,
    rollupOptions: {
      output: {
        manualChunks: reactVendorChunk,
      },
    },
  },
});
