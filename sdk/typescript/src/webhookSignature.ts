/**
 * HMAC-SHA256 verification for DeployMC webhook deliveries.
 *
 * The canonical scheme lives in `core` (`WebhookSignature`): the signed input is the
 * decimal Unix timestamp, a dot, and the exact request body bytes, and the header is
 * `X-DeployMC-Signature: t=<unix-seconds>,v1=<lowercase hex>`. Verification uses a
 * constant-time comparison and rejects timestamps outside a bounded replay window.
 *
 * This module uses only the Node.js standard library.
 */
import { createHmac, timingSafeEqual } from 'node:crypto';

export const HEADER_NAME = 'X-DeployMC-Signature';
export const MIN_SECRET_BYTES = 32;
export const DEFAULT_TOLERANCE_SECONDS = 300;
const MAX_HEADER_LENGTH = 256;

/** Return the signature header for `body` at `timestampSeconds`. */
export function signWebhook(
  secret: Uint8Array,
  timestampSeconds: number,
  body: Uint8Array,
): string {
  requireSecret(secret);
  if (!Number.isSafeInteger(timestampSeconds)) {
    throw new RangeError('timestampSeconds must be a safe integer');
  }
  const digest = createHmac('sha256', secret).update(signedInput(timestampSeconds, body)).digest('hex');
  return `t=${timestampSeconds},v1=${digest}`;
}

export interface VerifyWebhookOptions {
  secret: Uint8Array;
  header: string | null | undefined;
  body: Uint8Array;
  nowSeconds: number;
  toleranceSeconds?: number;
}

/**
 * Return `true` only when `header` authenticates `body` for `secret`.
 *
 * Fails closed on a short secret, a malformed or oversized header, a timestamp outside
 * the replay window, or a signature mismatch. The comparison is constant time.
 */
export function verifyWebhookSignature({
  secret,
  header,
  body,
  nowSeconds,
  toleranceSeconds = DEFAULT_TOLERANCE_SECONDS,
}: VerifyWebhookOptions): boolean {
  if (!(secret instanceof Uint8Array) || secret.length < MIN_SECRET_BYTES) {
    return false;
  }
  if (typeof header !== 'string' || header.length > MAX_HEADER_LENGTH) {
    return false;
  }
  if (!(body instanceof Uint8Array)) {
    return false;
  }
  if (
    !Number.isSafeInteger(nowSeconds) ||
    !Number.isSafeInteger(toleranceSeconds) ||
    toleranceSeconds < 0
  ) {
    return false;
  }

  let timestamp: number | undefined;
  let signature: string | undefined;
  for (const part of header.split(',')) {
    const equals = part.indexOf('=');
    if (equals <= 0) {
      return false;
    }
    const key = part.slice(0, equals);
    const value = part.slice(equals + 1);
    if (key === 't') {
      if (timestamp !== undefined || !/^-?\d+$/.test(value)) {
        return false;
      }
      timestamp = Number(value);
      if (!Number.isSafeInteger(timestamp)) {
        return false;
      }
    } else if (key === 'v1') {
      if (signature !== undefined) {
        return false;
      }
      signature = value;
    } else {
      return false;
    }
  }

  if (timestamp === undefined || signature === undefined) {
    return false;
  }
  if (Math.abs(nowSeconds - timestamp) > toleranceSeconds) {
    return false;
  }

  const expected = createHmac('sha256', secret).update(signedInput(timestamp, body)).digest('hex');
  const expectedBytes = Buffer.from(expected, 'ascii');
  const providedBytes = Buffer.from(signature, 'utf8');
  if (expectedBytes.length !== providedBytes.length) {
    return false;
  }
  return timingSafeEqual(expectedBytes, providedBytes);
}

function signedInput(timestampSeconds: number, body: Uint8Array): Buffer {
  return Buffer.concat([Buffer.from(`${timestampSeconds}.`, 'ascii'), Buffer.from(body)]);
}

function requireSecret(secret: Uint8Array): void {
  if (!(secret instanceof Uint8Array) || secret.length < MIN_SECRET_BYTES) {
    throw new RangeError(`secret must be at least ${MIN_SECRET_BYTES} bytes`);
  }
}
