/**
 * Public Java API of DeployMC for plugins running in the same server process.
 *
 * <p>This is the v1 surface ({@code @since 1.0.0}). Types are immutable unless documented
 * otherwise. Collections returned by the API are unmodifiable and never {@code null}; optional
 * scalar values are documented individually and may be {@code null}. Implementations must be
 * thread-safe; callbacks may run on bounded worker threads and must return promptly.
 *
 * <p>The API is a convenience for in-process plugins, not a second transport and not a privilege
 * boundary. It never bypasses authentication, authorization, the sandbox resolver, or audit
 * recording.
 */
package io.github.woxlo1.deploymc.api;
