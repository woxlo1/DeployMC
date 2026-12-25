# DeployMC TypeScript SDK

This workspace package contains the WP-7.4 TypeScript SDK implementation. It is not published yet;
distribution coordinates remain pending D-003.

```ts
import { DeployMCClient, createApiTokenAuth } from '@deploymc/sdk-typescript';

const client = new DeployMCClient({
  baseUrl: 'https://example.invalid/',
  auth: createApiTokenAuth('placeholder-token'),
});

const server = await client.request('getServer');
console.log(server.data);
```

The client keeps credentials in memory, never puts them in URLs or WebSocket subprotocols, and
exposes bounded retry and cursor helpers. Live-server compatibility is not claimed by the local
tests; the CI contract job remains pending until an authenticated test environment is approved.
