from __future__ import annotations

import pytest

from deploymc_sdk.webhook import (
    DEFAULT_TOLERANCE_SECONDS,
    sign_webhook,
    verify_webhook_signature,
)

# Shared fixed vector used by every language sample in this repository.
SECRET = b"0123456789abcdef0123456789abcdef"
TIMESTAMP = 1_800_000_000
BODY = b'{"event":"deployment.state"}'
EXPECTED_HEX = "1e838eb79ec22fe86136dadacc6ae8bc6e3d1b82118933dd8460ce71684939f3"
EXPECTED_HEADER = f"t={TIMESTAMP},v1={EXPECTED_HEX}"


def test_signs_the_shared_vector() -> None:
    assert sign_webhook(SECRET, TIMESTAMP, BODY) == EXPECTED_HEADER


def test_verifies_the_shared_vector() -> None:
    assert verify_webhook_signature(SECRET, EXPECTED_HEADER, BODY, now_seconds=TIMESTAMP)


def test_accepts_the_replay_window_boundary() -> None:
    for now in (TIMESTAMP - DEFAULT_TOLERANCE_SECONDS, TIMESTAMP + DEFAULT_TOLERANCE_SECONDS):
        assert verify_webhook_signature(SECRET, EXPECTED_HEADER, BODY, now_seconds=now)


def test_rejects_a_tampered_body() -> None:
    tampered = BODY.replace(b"state", b"other")
    assert not verify_webhook_signature(SECRET, EXPECTED_HEADER, tampered, now_seconds=TIMESTAMP)


def test_rejects_a_wrong_secret() -> None:
    other = b"fedcba9876543210fedcba9876543210"
    assert not verify_webhook_signature(other, EXPECTED_HEADER, BODY, now_seconds=TIMESTAMP)


def test_rejects_a_short_secret() -> None:
    assert not verify_webhook_signature(b"too-short", EXPECTED_HEADER, BODY, now_seconds=TIMESTAMP)


def test_rejects_a_timestamp_outside_the_window() -> None:
    for now in (
        TIMESTAMP - DEFAULT_TOLERANCE_SECONDS - 1,
        TIMESTAMP + DEFAULT_TOLERANCE_SECONDS + 1,
    ):
        assert not verify_webhook_signature(SECRET, EXPECTED_HEADER, BODY, now_seconds=now)


@pytest.mark.parametrize(
    "header",
    [
        None,
        "",
        EXPECTED_HEX,
        f"v1={EXPECTED_HEX}",
        f"t={TIMESTAMP}",
        f"t={TIMESTAMP},v1={EXPECTED_HEX},v1={EXPECTED_HEX}",
        f"t={TIMESTAMP},t={TIMESTAMP},v1={EXPECTED_HEX}",
        f"t={TIMESTAMP},v1={EXPECTED_HEX},v0=deadbeef",
        f"t=not-a-number,v1={EXPECTED_HEX}",
        f"t={TIMESTAMP};v1={EXPECTED_HEX}",
        f"t={TIMESTAMP},v1={EXPECTED_HEX.upper()}",
        "t=" + "1" * 300 + ",v1=" + EXPECTED_HEX,
    ],
)
def test_rejects_a_malformed_header(header: str | None) -> None:
    assert not verify_webhook_signature(SECRET, header, BODY, now_seconds=TIMESTAMP)


def test_rejects_a_negative_tolerance() -> None:
    assert not verify_webhook_signature(
        SECRET, EXPECTED_HEADER, BODY, now_seconds=TIMESTAMP, tolerance_seconds=-1
    )


def test_sign_rejects_a_short_secret() -> None:
    with pytest.raises(ValueError):
        sign_webhook(b"too-short", TIMESTAMP, BODY)
