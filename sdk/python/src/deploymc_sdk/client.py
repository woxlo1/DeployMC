"""Small dependency-free synchronous and asynchronous DeployMC clients."""

from __future__ import annotations

import asyncio
import json
from collections.abc import AsyncIterator, Iterator
from dataclasses import dataclass
from typing import Any
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

from deploymc_sdk.config import ClientConfig


class DeployMCError(RuntimeError):
    """Typed, redacted API failure."""

    def __init__(self, status: int | None, code: str, request_id: str | None = None) -> None:
        super().__init__(code)
        self.status, self.code, self.request_id = status, code, request_id


@dataclass(frozen=True, slots=True)
class ApiResponse:
    status: int
    data: Any
    request_id: str | None = None


class DeployMCClient:
    def __init__(self, config: ClientConfig) -> None:
        self.config = config

    def request(self, method: str, path: str, *, body: Any = None) -> ApiResponse:
        if not path.startswith("/") or ".." in path.split("/"):
            raise ValueError("path must be sandbox-relative")
        payload = None if body is None else json.dumps(body, separators=(",", ":")).encode()
        headers = {"Accept": "application/json"}
        if self.config.token:
            headers["Authorization"] = f"Bearer {self.config.token}"
        if payload is not None:
            headers["Content-Type"] = "application/json"
        request = Request(
            self.config.base_url.rstrip("/") + path, data=payload, headers=headers, method=method
        )
        try:
            with urlopen(request, timeout=self.config.timeout_seconds) as response:
                raw = response.read()
                data = None if not raw else json.loads(raw)
                return ApiResponse(response.status, data, response.headers.get("X-Request-Id"))
        except HTTPError as exc:
            raise DeployMCError(
                exc.code, "request.failed", exc.headers.get("X-Request-Id")
            ) from None
        except URLError as exc:
            raise DeployMCError(None, "network.error") from exc

    def paginate(self, method: str, path: str, *, limit: int = 100) -> Iterator[Any]:
        if limit < 1 or limit > 1000:
            raise ValueError("limit must be between 1 and 1000")
        cursor: str | None = None
        seen: set[str] = set()
        while True:
            suffix = f"?limit={limit}" + (f"&cursor={cursor}" if cursor else "")
            page = self.request(method, path + suffix).data
            yield page
            next_cursor = page.get("nextCursor") if isinstance(page, dict) else None
            if not isinstance(next_cursor, str) or not next_cursor or next_cursor in seen:
                return
            seen.add(next_cursor)
            cursor = next_cursor

    def __enter__(self) -> DeployMCClient:
        return self

    def __exit__(self, *_: object) -> None:
        return None


class AsyncDeployMCClient:
    def __init__(self, config: ClientConfig) -> None:
        self._sync = DeployMCClient(config)

    async def request(self, method: str, path: str, *, body: Any = None) -> ApiResponse:
        return await asyncio.to_thread(self._sync.request, method, path, body=body)

    async def paginate(self, method: str, path: str, *, limit: int = 100) -> AsyncIterator[Any]:
        for page in await asyncio.to_thread(
            lambda: list(self._sync.paginate(method, path, limit=limit))
        ):
            yield page

    async def __aenter__(self) -> AsyncDeployMCClient:
        return self

    async def __aexit__(self, *_: object) -> None:
        return None
