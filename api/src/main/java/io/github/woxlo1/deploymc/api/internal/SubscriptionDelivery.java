package io.github.woxlo1.deploymc.api.internal;

import java.util.Objects;

/**
 * Immutable record of what happened to one published event for one subscription.
 *
 * <p>This type is an implementation detail and is excluded from the public API surface.
 */
public final class SubscriptionDelivery {

  private final String subscriptionId;
  private final long sequence;
  private final DeliveryOutcome outcome;

  SubscriptionDelivery(String subscriptionId, long sequence, DeliveryOutcome outcome) {
    this.subscriptionId = Objects.requireNonNull(subscriptionId, "subscriptionId");
    if (sequence < 0L) {
      throw new IllegalArgumentException("sequence must not be negative");
    }
    this.sequence = sequence;
    this.outcome = Objects.requireNonNull(outcome, "outcome");
  }

  /**
   * Returns the subscription id.
   *
   * @return the id, never {@code null}
   */
  public String subscriptionId() {
    return subscriptionId;
  }

  /**
   * Returns the per-subscription sequence assigned to the event.
   *
   * @return a positive sequence when the filter accepted the event, otherwise {@code 0}
   */
  public long sequence() {
    return sequence;
  }

  /**
   * Returns the closed outcome observed at publish time.
   *
   * @return the outcome, never {@code null}
   */
  public DeliveryOutcome outcome() {
    return outcome;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof SubscriptionDelivery)) {
      return false;
    }
    SubscriptionDelivery that = (SubscriptionDelivery) other;
    return sequence == that.sequence
        && subscriptionId.equals(that.subscriptionId)
        && outcome == that.outcome;
  }

  @Override
  public int hashCode() {
    return Objects.hash(subscriptionId, Long.valueOf(sequence), outcome);
  }

  @Override
  public String toString() {
    return "SubscriptionDelivery{subscriptionId='"
        + subscriptionId
        + "', sequence="
        + sequence
        + ", outcome="
        + outcome
        + '}';
  }
}
