package io.github.woxlo1.deploymc.core.webhook;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Bounded, immutable filters for one webhook delivery log query.
 *
 * <p>The webhook id and state set are optional: a {@code null} webhook id and an empty state set
 * both mean "no filter". The cursor is an opaque value produced by {@link WebhookDeliveryLog} and
 * is only valid for the same limit. Limits default to 50 and are capped at 500.
 */
public final class WebhookDeliveryQuery {

  /** Default page size. */
  public static final int DEFAULT_LIMIT = 50;

  /** Maximum page size. */
  public static final int MAX_LIMIT = 500;

  /** Maximum accepted cursor length. */
  public static final int MAX_CURSOR_LENGTH = 512;

  private final String webhookId;
  private final Set<WebhookDelivery.State> states;
  private final String cursor;
  private final int limit;

  private WebhookDeliveryQuery(
      String webhookId, Set<WebhookDelivery.State> states, String cursor, int limit) {
    this.webhookId = webhookId;
    this.states = states;
    this.cursor = cursor;
    this.limit = limit;
  }

  /** No filters, default limit, first page. */
  public static WebhookDeliveryQuery defaults() {
    return new WebhookDeliveryQuery(
        null, Collections.<WebhookDelivery.State>emptySet(), null, DEFAULT_LIMIT);
  }

  /**
   * Creates a validated query. The state set may be {@code null} or empty for no filter; a supplied
   * set is copied and must not contain {@code null}.
   */
  public static WebhookDeliveryQuery of(
      String webhookId, Set<WebhookDelivery.State> states, String cursor, int limit) {
    if (webhookId != null && !WebhookJson.WEBHOOK_ID.matcher(webhookId).matches()) {
      throw new IllegalArgumentException("invalid webhook id");
    }
    Set<WebhookDelivery.State> copied = Collections.emptySet();
    if (states != null && !states.isEmpty()) {
      EnumSet<WebhookDelivery.State> validated = EnumSet.noneOf(WebhookDelivery.State.class);
      for (WebhookDelivery.State state : states) {
        if (state == null) {
          throw new IllegalArgumentException("state must not be null");
        }
        validated.add(state);
      }
      copied = Collections.unmodifiableSet(validated);
    }
    if (limit < 1 || limit > MAX_LIMIT) {
      throw new IllegalArgumentException("limit must be between 1 and " + MAX_LIMIT);
    }
    if (cursor != null && cursor.length() > MAX_CURSOR_LENGTH) {
      throw new IllegalArgumentException("invalid cursor");
    }
    return new WebhookDeliveryQuery(webhookId, copied, cursor, limit);
  }

  /** Convenience query with only a webhook id filter. */
  public static WebhookDeliveryQuery forWebhook(String webhookId) {
    return of(webhookId, null, null, DEFAULT_LIMIT);
  }

  public String webhookId() {
    return webhookId;
  }

  /** The requested states, or an empty set when every state is included. */
  public Set<WebhookDelivery.State> states() {
    return states;
  }

  public String cursor() {
    return cursor;
  }

  public int limit() {
    return limit;
  }

  /** True when this query's filters accept the record. */
  public boolean matches(WebhookDelivery delivery) {
    if (webhookId != null && !webhookId.equals(delivery.webhookId())) {
      return false;
    }
    return states.isEmpty() || states.contains(delivery.state());
  }
}
