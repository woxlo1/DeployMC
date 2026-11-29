import js from '@eslint/js';
import globals from 'globals';
import reactHooks from 'eslint-plugin-react-hooks';
import reactRefresh from 'eslint-plugin-react-refresh';
import deployMCI18n from './tools/eslint/no-hard-coded-ui-string.mjs';
import tseslint from 'typescript-eslint';

export default tseslint.config(
  { ignores: ['dist', 'coverage'] },
  {
    files: ['**/*.{ts,tsx}'],
    extends: [js.configs.recommended, ...tseslint.configs.recommended],
    languageOptions: {
      ecmaVersion: 2022,
      globals: globals.browser,
    },
    plugins: {
      'react-hooks': reactHooks,
      'react-refresh': reactRefresh,
    },
    rules: {
      ...reactHooks.configs.recommended.rules,
      'react-refresh/only-export-components': ['warn', { allowConstantExport: true }],
    },
  },
  {
    files: ['src/**/*.tsx'],
    plugins: {
      'deploymc-i18n': deployMCI18n,
    },
    rules: {
      'deploymc-i18n/no-hard-coded-ui-string': 'error',
    },
  },
  {
    files: ['src/**/*.test.tsx'],
    rules: {
      'deploymc-i18n/no-hard-coded-ui-string': 'off',
    },
  },
);
