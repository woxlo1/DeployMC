import { ApiClient, ApiRequestError, type ApiClientOptions, type ApiOperationId, type ApiRequestOptions } from './client.js';

export * from './client.js';
export * from './generated.js';
export * from './generated-events.js';
export * from './webhookSignature.js';
export * from './websocket.js';

export function createIdempotencyKey(): string {
  const bytes = new Uint8Array(16);
  globalThis.crypto?.getRandomValues?.(bytes);
  return Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('');
}

export interface AuthProvider {
  readonly headers: () => Readonly<Record<string, string>>;
}

export function createApiTokenAuth(token: string): AuthProvider {
  if (token.length === 0 || token.length > 4096 || /[\r\n]/.test(token)) {
    throw new TypeError('token is invalid');
  }
  return { headers: () => ({ Authorization: `Bearer ${token}` }) };
}

export function createCloudflareServiceToken(clientId: string, clientSecret: string): AuthProvider {
  if (!clientId || !clientSecret || /[\r\n]/.test(clientId + clientSecret)) {
    throw new TypeError('Cloudflare service token is invalid');
  }
  return {
    headers: () => ({ 'CF-Access-Client-Id': clientId, 'CF-Access-Client-Secret': clientSecret }),
  };
}

export interface RetryPolicy {
  readonly maxRetries?: number;
  readonly delaysMs?: readonly number[];
}

export interface SdkClientOptions extends ApiClientOptions {
  readonly auth?: AuthProvider;
  readonly retry?: RetryPolicy;
}

export class DeployMCClient {
  readonly raw: ApiClient;
  private readonly auth?: AuthProvider;
  private readonly retry: Required<RetryPolicy>;

  constructor(options: SdkClientOptions = {}) {
    this.auth = options.auth;
    this.raw = new ApiClient({ ...options, headers: options.auth?.headers() });
    this.retry = {
      maxRetries: Math.min(Math.max(options.retry?.maxRetries ?? 3, 0), 3),
      delaysMs: options.retry?.delaysMs ?? [250, 500, 1000],
    };
  }

  async request<O extends ApiOperationId, T = unknown>(
    operation: O,
    options: Omit<ApiRequestOptions<T>, 'token'> = {},
  ) {
    let attempt = 0;
    for (;;) {
      try {
        const token = this.auth?.headers().Authorization?.replace(/^Bearer /, '');
        return await this.raw.request<T>(operation, { ...options, token });
      } catch (error) {
        if (!(error instanceof ApiRequestError) || !retryable(error) || attempt >= this.retry.maxRetries) {
          throw error;
        }
        const delay = this.retry.delaysMs[Math.min(attempt, this.retry.delaysMs.length - 1)] ?? 1000;
        await new Promise((resolve) => setTimeout(resolve, Math.min(delay, 10000)));
        attempt += 1;
      }
    }
  }

  async *paginate<T>(
    operation: ApiOperationId,
    options: Omit<ApiRequestOptions<T>, 'token'> & { readonly cursorParam?: string } = {},
  ): AsyncGenerator<T, void, void> {
    const cursorParam = options.cursorParam ?? 'cursor';
    let cursor: string | undefined;
    const seen = new Set<string>();
    for (;;) {
      const params = { ...(options.params ?? {}), ...(cursor === undefined ? {} : { [cursorParam]: cursor }) };
      const response = await this.request(operation, { ...options, params });
      const data = response.data as unknown as T & { nextCursor?: unknown };
      yield data as T;
      const next = typeof data?.nextCursor === 'string' && data.nextCursor.length > 0 ? data.nextCursor : undefined;
      if (next === undefined || seen.has(next)) return;
      seen.add(next);
      cursor = next;
    }
  }
}

function retryable(error: ApiRequestError): boolean {
  return error.reason === 'rate-limited' || error.reason === 'server-error' || error.reason === 'network-error';
}

