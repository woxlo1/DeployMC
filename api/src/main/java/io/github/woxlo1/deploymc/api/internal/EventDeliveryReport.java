package io.github.woxlo1.deploymc.api.internal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable result of one {@link EventDeliveryPipeline#publish} call.
 *
 * <p>The report describes the enqueue decision only. Consumer results are asynchronous and are
 * exposed through {@link EventDeliveryPipeline#stats(String)}.
 *
 * <p>This type is an implementation detail and is excluded from the public API surface.
 */
public final class EventDeliveryReport {

  private static final EventDeliveryReport IGNORED =
      new EventDeliveryReport(Collections.<SubscriptionDelivery>emptyList(), true);

  private final List<SubscriptionDelivery> deliveries;
  private final boolean ignored;

  EventDeliveryReport(List<SubscriptionDelivery> deliveries, boolean ignored) {
    this.deliveries = Collections.unmodifiableList(new ArrayList<SubscriptionDelivery>(deliveries));
    this.ignored = ignored;
  }

  static EventDeliveryReport ignoredEvent() {
    return IGNORED;
  }

  /**
   * Returns whether the event was ignored because its type is not in the closed registry.
   *
   * @return {@code true} when no subscription was considered
   */
  public boolean ignored() {
    return ignored;
  }

  /**
   * Returns one record per subscription in registration order.
   *
   * @return an unmodifiable list, never {@code null}
   */
  public List<SubscriptionDelivery> deliveries() {
    return deliveries;
  }

  /**
   * Returns how many subscriptions accepted the event into their queue.
   *
   * @return the queued count
   */
  public int queuedCount() {
    return count(DeliveryOutcome.QUEUED);
  }

  /**
   * Returns how many subscriptions dropped the event because their queue was full.
   *
   * @return the dropped count
   */
  public int droppedCount() {
    return count(DeliveryOutcome.DROPPED_OVERFLOW);
  }

  /**
   * Returns how many subscriptions rejected the event through their filter.
   *
   * @return the filtered count
   */
  public int filteredCount() {
    return count(DeliveryOutcome.FILTERED);
  }

  private int count(DeliveryOutcome expected) {
    int total = 0;
    for (SubscriptionDelivery delivery : deliveries) {
      if (delivery.outcome() == expected) {
        total++;
      }
    }
    return total;
  }

  @Override
  public String toString() {
    return "EventDeliveryReport{ignored=" + ignored + ", deliveries=" + deliveries + '}';
  }
}
