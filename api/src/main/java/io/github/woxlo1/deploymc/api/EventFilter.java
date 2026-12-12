package io.github.woxlo1.deploymc.api;

import io.github.woxlo1.deploymc.api.event.ApiEvent;
import io.github.woxlo1.deploymc.api.event.ApiEventType;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Decides which events one subscription receives.
 *
 * <p>Filters are immutable when created through the factory methods. An unknown event type is never
 * delivered as a guessed payload. Implementations may be called concurrently from the delivery
 * worker of their own subscription.
 *
 * @since 1.0.0
 */
public interface EventFilter {

  /** Maximum number of type codes accepted by {@link #ofTypes(String...)}. */
  int MAX_TYPES = 64;

  /**
   * Returns whether the event should be delivered to this subscription.
   *
   * @param event the candidate event, never {@code null} in normal delivery
   * @return {@code true} to deliver the event
   * @since 1.0.0
   */
  boolean accepts(ApiEvent event);

  /**
   * Creates a filter that accepts only the given closed event type codes.
   *
   * @param types one or more codes from {@link ApiEventType}, for example {@code
   *     "deployment.completed"}
   * @return an immutable filter, never {@code null}
   * @throws NullPointerException if {@code types} or one of its elements is {@code null}
   * @throws IllegalArgumentException if no type is given, more than {@link #MAX_TYPES} are given,
   *     or a code is not in the closed registry
   * @since 1.0.0
   */
  static EventFilter ofTypes(String... types) {
    Objects.requireNonNull(types, "types");
    if (types.length == 0) {
      throw new IllegalArgumentException("at least one event type is required");
    }
    if (types.length > MAX_TYPES) {
      throw new IllegalArgumentException("at most " + MAX_TYPES + " event types are allowed");
    }
    final Set<String> accepted = new LinkedHashSet<String>();
    for (String type : types) {
      Objects.requireNonNull(type, "event type");
      if (!ApiEventType.fromCode(type).isPresent()) {
        throw new IllegalArgumentException("unknown event type: " + type);
      }
      accepted.add(type);
    }
    final Set<String> codes = Collections.unmodifiableSet(accepted);
    return new EventFilter() {
      @Override
      public boolean accepts(ApiEvent event) {
        return event != null && codes.contains(event.type());
      }
    };
  }

  /**
   * Creates a filter that accepts every non-null event.
   *
   * @return an immutable filter, never {@code null}
   * @since 1.0.0
   */
  static EventFilter all() {
    return new EventFilter() {
      @Override
      public boolean accepts(ApiEvent event) {
        return event != null;
      }
    };
  }
}
