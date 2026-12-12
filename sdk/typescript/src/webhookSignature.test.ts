import assert from 'node:assert/strict';
import { test } from 'node:test';

import {
  DEFAULT_TOLERANCE_SECONDS,
  HEADER_NAME,
  signWebhook,
  verifyWebhookSignature,
} from './webhookSignature.ts';

// Shared fixed vector used by every language sample in this repository.
const SECRET = Buffer.from('0123456789abcdef0123456789abcdef', 'ascii');
const TIMESTAMP = 1_800_000_000;
const BODY = Buffer.from('{"event":"deployment.state"}', 'utf8');
const EXPECTED_HEX = '1e838eb79ec22fe86136dadacc6ae8bc6e3d1b82118933dd8460ce71684939f3';
const EXPECTED_HEADER = `t=${TIMESTAMP},v1=${EXPECTED_HEX}`;

function verify(header: string | null | undefined, body: Uint8Array = BODY, now = TIMESTAMP): boolean {
  return verifyWebhookSignature({ secret: SECRET, header, body, nowSeconds: now });
}

test('exposes the canonical header name', () => {
  assert.equal(HEADER_NAME, 'X-DeployMC-Signature');
});

test('signs the shared vector', () => {
  assert.equal(signWebhook(SECRET, TIMESTAMP, BODY), EXPECTED_HEADER);
});

test('verifies the shared vector', () => {
  assert.equal(verify(EXPECTED_HEADER), true);
});

test('accepts the replay window boundary', () => {
  assert.equal(verify(EXPECTED_HEADER, BODY, TIMESTAMP - DEFAULT_TOLERANCE_SECONDS), true);
  assert.equal(verify(EXPECTED_HEADER, BODY, TIMESTAMP + DEFAULT_TOLERANCE_SECONDS), true);
});

test('rejects a tampered body', () => {
  assert.equal(verify(EXPECTED_HEADER, Buffer.from('{"event":"other.state"}')), false);
});

test('rejects a wrong secret', () => {
  const other = Buffer.from('fedcba9876543210fedcba9876543210', 'ascii');
  assert.equal(
    verifyWebhookSignature({ secret: other, header: EXPECTED_HEADER, body: BODY, nowSeconds: TIMESTAMP }),
    false,
  );
});

test('rejects a short secret', () => {
  const short = Buffer.from('too-short', 'ascii');
  assert.equal(
    verifyWebhookSignature({ secret: short, header: EXPECTED_HEADER, body: BODY, nowSeconds: TIMESTAMP }),
    false,
  );
});

test('rejects a timestamp outside the window', () => {
  assert.equal(verify(EXPECTED_HEADER, BODY, TIMESTAMP - DEFAULT_TOLERANCE_SECONDS - 1), false);
  assert.equal(verify(EXPECTED_HEADER, BODY, TIMESTAMP + DEFAULT_TOLERANCE_SECONDS + 1), false);
});

test('rejects malformed headers', () => {
  const malformed: Array<string | null | undefined> = [
    undefined,
    null,
    '',
    EXPECTED_HEX,
    `v1=${EXPECTED_HEX}`,
    `t=${TIMESTAMP}`,
    `t=${TIMESTAMP},v1=${EXPECTED_HEX},v1=${EXPECTED_HEX}`,
    `t=${TIMESTAMP},t=${TIMESTAMP},v1=${EXPECTED_HEX}`,
    `t=${TIMESTAMP},v1=${EXPECTED_HEX},v0=deadbeef`,
    `t=not-a-number,v1=${EXPECTED_HEX}`,
    `t=${TIMESTAMP};v1=${EXPECTED_HEX}`,
    `t=${TIMESTAMP},v1=${EXPECTED_HEX.toUpperCase()}`,
    `t=${'1'.repeat(300)},v1=${EXPECTED_HEX}`,
  ];
  for (const header of malformed) {
    assert.equal(verify(header), false, `expected rejection for ${String(header)}`);
  }
});

test('rejects a negative tolerance', () => {
  assert.equal(
    verifyWebhookSignature({
      secret: SECRET,
      header: EXPECTED_HEADER,
      body: BODY,
      nowSeconds: TIMESTAMP,
      toleranceSeconds: -1,
    }),
    false,
  );
});

test('sign rejects a short secret', () => {
  assert.throws(() => signWebhook(Buffer.from('too-short'), TIMESTAMP, BODY), RangeError);
});
