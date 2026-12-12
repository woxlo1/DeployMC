package io.github.woxlo1.deploymc.api.internal;

/**
 * Closed outcome of delivering one event to one subscription.
 *
 * <p>There is no {@code UNKNOWN} value, and a timeout is never a success. {@link #isSuccess()}
 * returns {@code true} only for {@link #DELIVERED}; {@link #QUEUED} is accepted but pending.
 *
 * <p>This type is an implementation detail and is excluded from the public API surface.
 */
public enum DeliveryOutcome {
  /** The event was accepted into the subscription queue; delivery is pending. */
  QUEUED,

  /** The consumer returned within the delivery timeout. */
  DELIVERED,

  /** The subscription filter rejected the event. */
  FILTERED,

  /** The subscription filter threw an exception. */
  FILTER_FAILED,

  /** The event was dropped because the queue count or byte bound was reached. */
  DROPPED_OVERFLOW,

  /** The subscription was already closed. */
  INACTIVE,

  /** The consumer threw an exception. */
  FAILED,

  /** The consumer returned after the delivery timeout. */
  TIMED_OUT;

  /**
   * Returns whether delivery completed successfully.
   *
   * @return {@code true} only for {@link #DELIVERED}
   */
  public boolean isSuccess() {
    return this == DELIVERED;
  }

  /**
   * Returns whether the event was accepted for delivery, now or later.
   *
   * @return {@code true} for {@link #QUEUED} and {@link #DELIVERED}
   */
  public boolean isAccepted() {
    return this == QUEUED || this == DELIVERED;
  }
}
