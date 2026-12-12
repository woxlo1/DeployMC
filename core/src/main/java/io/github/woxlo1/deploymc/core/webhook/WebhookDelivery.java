package io.github.woxlo1.deploymc.core.webhook;

import io.github.woxlo1.deploymc.core.audit.AuditJson;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Immutable webhook delivery record with bounded retry state.
 *
 * <p>The record is a closed canonical JSON object. {@link #parse(byte[])} validates every field,
 * the key set, the byte limit, and re-canonicalizes the input so a tampered or non-canonical record
 * is rejected instead of normalized.
 */
public final class WebhookDelivery {

  /** Maximum serialized delivery record size. */
  public static final int MAX_SERIALIZED_BYTES = 16 * 1024;

  /** Maximum delivery attempts, matching the retry policy. */
  public static final int MAX_ATTEMPTS = 5;

  /** Delivery lifecycle states. */
  public enum State {
    PENDING,
    DELIVERED,
    FAILED,
    DEAD_LETTER
  }

  private static final Set<String> KEYS =
      Collections.unmodifiableSet(
          new HashSet<String>(
              Arrays.asList(
                  "id",
                  "webhookId",
                  "eventId",
                  "state",
                  "attempts",
                  "lastStatusCode",
                  "failureCode",
                  "createdAt",
                  "updatedAt",
                  "nextAttemptAt")));
  private static final Set<String> KEYS_WITH_REDELIVERY;

  static {
    Set<String> keys = new HashSet<String>(KEYS);
    keys.add("redeliveryOf");
    KEYS_WITH_REDELIVERY = Collections.unmodifiableSet(keys);
  }

  private static final Pattern FAILURE_CODE = Pattern.compile("[a-z][a-z0-9._-]{0,63}");

  private final String id;
  private final String webhookId;
  private final String eventId;
  private final State state;
  private final int attempts;
  private final int lastStatusCode;
  private final String failureCode;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Instant nextAttemptAt;
  private final String redeliveryOf;

  private WebhookDelivery(
      String id,
      String webhookId,
      String eventId,
      State state,
      int attempts,
      int lastStatusCode,
      String failureCode,
      Instant createdAt,
      Instant updatedAt,
      Instant nextAttemptAt,
      String redeliveryOf) {
    this.id = id;
    this.webhookId = webhookId;
    this.eventId = eventId;
    this.state = state;
    this.attempts = attempts;
    this.lastStatusCode = lastStatusCode;
    this.failureCode = failureCode;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.nextAttemptAt = nextAttemptAt;
    this.redeliveryOf = redeliveryOf;
  }

  /** Creates a validated delivery record. */
  public static WebhookDelivery create(
      String id,
      String webhookId,
      String eventId,
      State state,
      int attempts,
      int lastStatusCode,
      String failureCode,
      Instant createdAt,
      Instant updatedAt,
      Instant nextAttemptAt) {
    return create(
        id,
        webhookId,
        eventId,
        state,
        attempts,
        lastStatusCode,
        failureCode,
        createdAt,
        updatedAt,
        nextAttemptAt,
        null);
  }

  /**
   * Creates a validated delivery record, optionally linked to the delivery it re-sends.
   *
   * <p>{@code redeliveryOf} is either {@code null} or the bounded id of another delivery. A record
   * never references itself, and a redelivery keeps the same link for its whole retry lifetime.
   */
  public static WebhookDelivery create(
      String id,
      String webhookId,
      String eventId,
      State state,
      int attempts,
      int lastStatusCode,
      String failureCode,
      Instant createdAt,
      Instant updatedAt,
      Instant nextAttemptAt,
      String redeliveryOf) {
    if (id == null || !WebhookJson.DELIVERY_ID.matcher(id).matches()) {
      throw WebhookJson.invalid("id");
    }
    if (webhookId == null || !WebhookJson.WEBHOOK_ID.matcher(webhookId).matches()) {
      throw WebhookJson.invalid("webhookId");
    }
    if (eventId == null || !WebhookJson.EVENT_ID.matcher(eventId).matches()) {
      throw WebhookJson.invalid("eventId");
    }
    if (state == null) {
      throw WebhookJson.invalid("state");
    }
    requireAttempts(attempts);
    requireStatusCode(lastStatusCode);
    requireFailureCode(failureCode);
    if (createdAt == null || updatedAt == null || nextAttemptAt == null) {
      throw WebhookJson.invalid("timestamp");
    }
    requireRedeliveryOf(id, redeliveryOf);
    return new WebhookDelivery(
        id,
        webhookId,
        eventId,
        state,
        attempts,
        lastStatusCode,
        failureCode,
        createdAt,
        updatedAt,
        nextAttemptAt,
        redeliveryOf);
  }

  /**
   * Parses canonical JSON, rejecting unknown keys, out-of-bounds values, and non-canonical input.
   */
  public static WebhookDelivery parse(byte[] json) {
    String source = WebhookJson.decode(json, MAX_SERIALIZED_BYTES);
    Map<String, Object> values = AuditJson.parseObject(source);
    Set<String> keys = values.keySet();
    if (!KEYS.equals(keys) && !KEYS_WITH_REDELIVERY.equals(keys)) {
      throw WebhookJson.invalid("keys");
    }
    String id = WebhookJson.requireId(values.get("id"), WebhookJson.DELIVERY_ID, "id");
    String webhookId =
        WebhookJson.requireId(values.get("webhookId"), WebhookJson.WEBHOOK_ID, "webhookId");
    String eventId = WebhookJson.requireId(values.get("eventId"), WebhookJson.EVENT_ID, "eventId");
    String stateCode = WebhookJson.requireString(values.get("state"), "state", 1, 16);
    State state;
    try {
      state = State.valueOf(stateCode);
    } catch (IllegalArgumentException unknown) {
      throw WebhookJson.invalid("state");
    }
    int attempts = WebhookJson.requireInt(values.get("attempts"), "attempts", 0, MAX_ATTEMPTS);
    int lastStatusCode =
        WebhookJson.requireInt(values.get("lastStatusCode"), "lastStatusCode", 0, 599);
    String failureCode = WebhookJson.requireString(values.get("failureCode"), "failureCode", 0, 64);
    Instant createdAt = WebhookJson.requireTimestamp(values.get("createdAt"), "createdAt");
    Instant updatedAt = WebhookJson.requireTimestamp(values.get("updatedAt"), "updatedAt");
    Instant nextAttemptAt =
        WebhookJson.requireTimestamp(values.get("nextAttemptAt"), "nextAttemptAt");
    String redeliveryOf =
        keys.contains("redeliveryOf")
            ? WebhookJson.requireId(
                values.get("redeliveryOf"), WebhookJson.DELIVERY_ID, "redeliveryOf")
            : null;
    requireStatusCode(lastStatusCode);
    requireFailureCode(failureCode);
    requireRedeliveryOf(id, redeliveryOf);
    WebhookJson.requireCanonical(source, values);
    return new WebhookDelivery(
        id,
        webhookId,
        eventId,
        state,
        attempts,
        lastStatusCode,
        failureCode,
        createdAt,
        updatedAt,
        nextAttemptAt,
        redeliveryOf);
  }

  public String id() {
    return id;
  }

  public String webhookId() {
    return webhookId;
  }

  public String eventId() {
    return eventId;
  }

  public State state() {
    return state;
  }

  public int attempts() {
    return attempts;
  }

  public int lastStatusCode() {
    return lastStatusCode;
  }

  public String failureCode() {
    return failureCode;
  }

  public Instant createdAt() {
    return createdAt;
  }

  public Instant updatedAt() {
    return updatedAt;
  }

  public Instant nextAttemptAt() {
    return nextAttemptAt;
  }

  /**
   * The delivery this record re-sends, or {@code null} for an original delivery.
   *
   * <p>Only one record may reference a given original, so following this link from an original
   * reaches at most one redelivery.
   */
  public String redeliveryOf() {
    return redeliveryOf;
  }

  /** Serializes this record to canonical JSON. */
  public String toJson() {
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    values.put("id", id);
    values.put("webhookId", webhookId);
    values.put("eventId", eventId);
    values.put("state", state.name());
    values.put("attempts", Integer.valueOf(attempts));
    values.put("lastStatusCode", Integer.valueOf(lastStatusCode));
    values.put("failureCode", failureCode);
    values.put("createdAt", createdAt.toString());
    values.put("updatedAt", updatedAt.toString());
    values.put("nextAttemptAt", nextAttemptAt.toString());
    if (redeliveryOf != null) {
      values.put("redeliveryOf", redeliveryOf);
    }
    String json = AuditJson.canonical(values);
    WebhookJson.requireSize(json, MAX_SERIALIZED_BYTES);
    return json;
  }

  public byte[] toJsonBytes() {
    return toJson().getBytes(StandardCharsets.UTF_8);
  }

  private static void requireAttempts(int attempts) {
    if (attempts < 0 || attempts > MAX_ATTEMPTS) {
      throw WebhookJson.invalid("attempts");
    }
  }

  private static void requireStatusCode(int statusCode) {
    if (statusCode != 0 && (statusCode < 100 || statusCode > 599)) {
      throw WebhookJson.invalid("lastStatusCode");
    }
  }

  private static void requireFailureCode(String failureCode) {
    if (failureCode == null
        || (!failureCode.isEmpty() && !FAILURE_CODE.matcher(failureCode).matches())) {
      throw WebhookJson.invalid("failureCode");
    }
  }

  private static void requireRedeliveryOf(String id, String redeliveryOf) {
    if (redeliveryOf == null) {
      return;
    }
    if (!WebhookJson.DELIVERY_ID.matcher(redeliveryOf).matches() || redeliveryOf.equals(id)) {
      throw WebhookJson.invalid("redeliveryOf");
    }
  }
}
