# DeployMC Python SDK contract

Status: normative contract for WP-7.5 (2026-12-25). The package is typed, dependency-free at
runtime, supports Python 3.10+, and exposes synchronous and asyncio clients. Credentials are held
in memory and never included in URLs or error messages.

The client enforces HTTPS for non-loopback origins, bounded request timeouts, redacted typed
errors, cursor pagination with repeated-cursor termination, and context-manager lifecycle helpers.
PyPI publication and live-instance compatibility remain NOT RUN pending the distribution decision.
