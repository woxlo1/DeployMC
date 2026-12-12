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

/**
 * Bounded webhook wire body: the event, the delivery id, and the send timestamp.
 *
 * <p>Keeping the delivery envelope separate from {@link WebhookEvent} keeps the event model
 * independent of queue state, so the same event can be redelivered under a new delivery id. The
 * canonical JSON form is produced by {@link AuditJson} and {@link #parse(byte[])} rejects
 * non-canonical, unknown, or oversized input.
 */
public final class WebhookPayload {

  /** Maximum serialized payload size, matching the 256 KiB webhook payload cap. */
  public static final int MAX_SERIALIZED_BYTES = WebhookEvent.MAX_SERIALIZED_BYTES;

  private static final Set<String> KEYS =
      Collections.unmodifiableSet(
          new HashSet<String>(Arrays.asList("event", "deliveryId", "sentAt")));

  private final WebhookEvent event;
  private final String deliveryId;
  private final Instant sentAt;

  private WebhookPayload(WebhookEvent event, String deliveryId, Instant sentAt) {
    this.event = event;
    this.deliveryId = deliveryId;
    this.sentAt = sentAt;
  }

  /** Creates a validated wire body. */
  public static WebhookPayload create(WebhookEvent event, String deliveryId, Instant sentAt) {
    if (event == null) {
      throw WebhookJson.invalid("event");
    }
    if (deliveryId == null || !WebhookJson.DELIVERY_ID.matcher(deliveryId).matches()) {
      throw WebhookJson.invalid("deliveryId");
    }
    if (sentAt == null) {
      throw WebhookJson.invalid("sentAt");
    }
    return new WebhookPayload(event, deliveryId, sentAt);
  }

  /**
   * Parses canonical JSON, rejecting unknown keys, out-of-bounds values, and non-canonical input.
   */
  public static WebhookPayload parse(byte[] json) {
    String source = WebhookJson.decode(json, MAX_SERIALIZED_BYTES);
    Map<String, Object> values = AuditJson.parseObject(source);
    if (!KEYS.equals(values.keySet())) {
      throw WebhookJson.invalid("keys");
    }
    Object rawEvent = values.get("event");
    if (!(rawEvent instanceof Map)) {
      throw WebhookJson.invalid("event");
    }
    WebhookEvent event =
        WebhookEvent.parse(AuditJson.canonical(rawEvent).getBytes(StandardCharsets.UTF_8));
    String deliveryId =
        WebhookJson.requireId(values.get("deliveryId"), WebhookJson.DELIVERY_ID, "deliveryId");
    Instant sentAt = WebhookJson.requireTimestamp(values.get("sentAt"), "sentAt");
    WebhookJson.requireCanonical(source, values);
    return new WebhookPayload(event, deliveryId, sentAt);
  }

  public WebhookEvent event() {
    return event;
  }

  public String deliveryId() {
    return deliveryId;
  }

  public Instant sentAt() {
    return sentAt;
  }

  /** Serializes this wire body to canonical JSON. */
  public String toJson() {
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    values.put("event", event.toJsonMap());
    values.put("deliveryId", deliveryId);
    values.put("sentAt", sentAt.toString());
    String json = AuditJson.canonical(values);
    WebhookJson.requireSize(json, MAX_SERIALIZED_BYTES);
    return json;
  }

  public byte[] toJsonBytes() {
    return toJson().getBytes(StandardCharsets.UTF_8);
  }
}
