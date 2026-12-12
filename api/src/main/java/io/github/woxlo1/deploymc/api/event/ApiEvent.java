package io.github.woxlo1.deploymc.api.event;

/**
 * Immutable base of every event delivered to a Java API subscription.
 *
 * <p>Payload interfaces extend this type and add immutable accessors. Payloads never contain file
 * contents, token values, token digests, absolute paths, or secrets. Event objects are immutable
 * and safe to share between threads.
 *
 * @since 1.0.0
 */
public interface ApiEvent {

  /**
   * Returns the stable dotted event type, for example {@code "deployment.completed"}.
   *
   * @return the closed registry code, never {@code null}
   * @since 1.0.0
   */
  String type();

  /**
   * Returns when the event occurred as UTC epoch milliseconds.
   *
   * @return a non-negative epoch millisecond value
   * @since 1.0.0
   */
  long occurredAtEpochMillis();
}
