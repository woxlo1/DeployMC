/** Strict reader for the non-secret harness context and the process-local token. */
import fs from 'node:fs';
import { CONTEXT_SCHEMA, LOCALES } from './manifest.mjs';

const LOOPBACK = /^http:\/\/127\.0\.0\.1:([0-9]{2,5})$/;
const TOKEN = /^dmc_[A-Za-z0-9_-]{32,}$/;

function fail(message) {
  throw new Error(`invalid E2E context: ${message}`);
}

export function readContext() {
  const file = process.env.DEPLOYMC_E2E_CONTEXT;
  if (typeof file !== 'string' || file === '') {
    fail('DEPLOYMC_E2E_CONTEXT is required');
  }
  let raw;
  try {
    raw = JSON.parse(fs.readFileSync(file, 'utf8'));
  } catch {
    fail('file is missing or is not valid JSON');
  }
  if (raw === null || typeof raw !== 'object' || Array.isArray(raw)) {
    fail('root value must be an object');
  }
  if (raw.schema !== CONTEXT_SCHEMA) fail('unexpected schema');
  if (Object.prototype.hasOwnProperty.call(raw, 'token')) {
    fail('a token must never be stored in the context file');
  }
  const match = typeof raw.baseURL === 'string' ? LOOPBACK.exec(raw.baseURL) : null;
  if (match === null || Number(match[1]) < 1 || Number(match[1]) > 65535) {
    fail('baseURL must be a loopback HTTP URL');
  }
  const token = process.env.DEPLOYMC_E2E_TOKEN;
  if (typeof token !== 'string' || !TOKEN.test(token)) fail('token shape is invalid');
  if (
    !Array.isArray(raw.locales) ||
    raw.locales.length !== LOCALES.length ||
    raw.locales.some((locale, index) => locale !== LOCALES[index])
  ) {
    fail('locales must be exactly en and ja');
  }
  if (typeof raw.sampleFile !== 'string' || !/^[A-Za-z0-9._-]{1,128}$/.test(raw.sampleFile)) {
    fail('sampleFile is not a safe relative name');
  }
  return Object.freeze({
    baseURL: raw.baseURL,
    token,
    sampleFile: raw.sampleFile,
    locales: Object.freeze([...raw.locales]),
  });
}
