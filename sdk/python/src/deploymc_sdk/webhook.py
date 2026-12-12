"""HMAC-SHA256 verification for DeployMC webhook deliveries.

The canonical scheme lives in ``core`` (``WebhookSignature``): the signed input is the
decimal Unix timestamp, a dot, and the exact request body bytes, and the header is
``X-DeployMC-Signature: t=<unix-seconds>,v1=<lowercase hex>``. Verification uses a
constant-time comparison and rejects timestamps outside a bounded replay window.

This module uses only the Python standard library.
"""

from __future__ import annotations

import hashlib
import hmac
import time

HEADER_NAME = "X-DeployMC-Signature"
MIN_SECRET_BYTES = 32
DEFAULT_TOLERANCE_SECONDS = 300
_MAX_HEADER_LENGTH = 256


def sign_webhook(secret: bytes, timestamp_seconds: int, body: bytes) -> str:
    """Return the signature header for ``body`` at ``timestamp_seconds``."""
    _require_secret(secret)
    digest = hmac.new(secret, _signed_input(timestamp_seconds, body), hashlib.sha256).hexdigest()
    return f"t={timestamp_seconds},v1={digest}"


def verify_webhook_signature(
    secret: bytes,
    header: str | None,
    body: bytes,
    *,
    now_seconds: int | None = None,
    tolerance_seconds: int = DEFAULT_TOLERANCE_SECONDS,
) -> bool:
    """Return ``True`` only when ``header`` authenticates ``body`` for ``secret``.

    Fails closed on a short secret, a malformed or oversized header, a timestamp outside
    the replay window, or a signature mismatch. The comparison is constant time.
    """
    if now_seconds is None:
        now_seconds = int(time.time())
    if (
        not isinstance(secret, bytes)
        or len(secret) < MIN_SECRET_BYTES
        or not isinstance(header, str)
        or len(header) > _MAX_HEADER_LENGTH
        or not isinstance(body, bytes)
        or tolerance_seconds < 0
    ):
        return False

    timestamp: int | None = None
    signature: str | None = None
    for part in header.split(","):
        key, equals, value = part.partition("=")
        if not equals or not key:
            return False
        if key == "t":
            if timestamp is not None:
                return False
            try:
                timestamp = int(value)
            except ValueError:
                return False
        elif key == "v1":
            if signature is not None:
                return False
            signature = value
        else:
            return False

    if timestamp is None or signature is None:
        return False
    if abs(now_seconds - timestamp) > tolerance_seconds:
        return False

    expected = hmac.new(secret, _signed_input(timestamp, body), hashlib.sha256).hexdigest()
    return hmac.compare_digest(expected.encode("ascii"), signature.encode("utf-8"))


def _signed_input(timestamp_seconds: int, body: bytes) -> bytes:
    return str(timestamp_seconds).encode("ascii") + b"." + body


def _require_secret(secret: bytes) -> None:
    if not isinstance(secret, bytes) or len(secret) < MIN_SECRET_BYTES:
        raise ValueError(f"secret must be at least {MIN_SECRET_BYTES} bytes")
