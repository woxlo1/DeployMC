package io.github.woxlo1.deploymc.core.webhook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.woxlo1.deploymc.core.audit.AuditJson;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WebhookPayloadTest {

  private static final String EVENT_ID = "evt_0123456789abcdefghijklmnop";
  private static final String DELIVERY_ID = "dlv_0123456789abcdefghijklmnop";
  private static final String DEPLOYMENT_ID = "dep-0123456789abcdef0123456789abcdef";
  private static final String TIMESTAMP = "2026-12-12T00:00:00Z";
  private static final Instant INSTANT = Instant.parse(TIMESTAMP);

  @Test
  void roundTrips() {
    WebhookPayload payload = WebhookPayload.create(event(), DELIVERY_ID, INSTANT);
    WebhookPayload parsed = WebhookPayload.parse(payload.toJsonBytes());
    assertEquals(DELIVERY_ID, parsed.deliveryId());
    assertEquals(INSTANT, parsed.sentAt());
    assertEquals(EVENT_ID, parsed.event().id());
    assertEquals(payload.toJson(), parsed.toJson());
  }

  @Test
  void createRejectsInvalidFields() {
    assertThrows(
        IllegalArgumentException.class, () -> WebhookPayload.create(null, DELIVERY_ID, INSTANT));
    assertThrows(
        IllegalArgumentException.class,
        () -> WebhookPayload.create(event(), "whk_0123456789abcdefghijklmnop", INSTANT));
    assertThrows(
        IllegalArgumentException.class, () -> WebhookPayload.create(event(), DELIVERY_ID, null));
  }

  @Test
  void parseRejectsInvalidFields() {
    Map<String, Object> values = values();
    values.put("deliveryId", "evt_0123456789abcdefghijklmnop");
    assertRejected(values);

    values = values();
    values.put("sentAt", "2026-12-12T00:00:00+00:00");
    assertRejected(values);

    values = values();
    values.put("sentAt", Long.valueOf(0L));
    assertRejected(values);

    values = values();
    values.put("event", "deployment.state");
    assertRejected(values);

    Map<String, Object> inner = innerEvent();
    inner.put("extra", "value");
    values = values();
    values.put("event", inner);
    assertRejected(values);

    Map<String, Object> payload = new LinkedHashMap<String, Object>();
    payload.put("deploymentId", DEPLOYMENT_ID);
    inner = innerEvent();
    inner.put("payload", payload);
    values = values();
    values.put("event", inner);
    assertRejected(values);

    values = values();
    values.put("extra", "value");
    assertRejected(values);
  }

  @Test
  void parseRejectsNonCanonicalAndOversizedInput() {
    String canonical = AuditJson.canonical(values());
    assertRejected(canonical.replace(",", ", ").getBytes(StandardCharsets.UTF_8));
    assertRejected(
        canonical
            .replaceFirst("\\{", "{\"deliveryId\":\"" + DELIVERY_ID + "\",")
            .getBytes(StandardCharsets.UTF_8));
    assertRejected((canonical + "x").getBytes(StandardCharsets.UTF_8));
    assertRejected(new byte[] {(byte) 0xc3, (byte) 0x28});

    Map<String, Object> inner = innerEvent();
    String canonicalEvent = AuditJson.canonical(inner);
    String reorderedEvent =
        "{\"type\":\"deployment.state\",\"payload\":"
            + AuditJson.canonical(inner.get("payload"))
            + ",\"occurredAt\":\""
            + TIMESTAMP
            + "\",\"id\":\""
            + EVENT_ID
            + "\"}";
    assertRejected(
        canonical.replace(canonicalEvent, reorderedEvent).getBytes(StandardCharsets.UTF_8));

    byte[] oversized = new byte[WebhookPayload.MAX_SERIALIZED_BYTES + 1];
    Arrays.fill(oversized, (byte) ' ');
    assertRejected(oversized);
  }

  private static WebhookEvent event() {
    Map<String, String> payload = new LinkedHashMap<String, String>();
    payload.put("deploymentId", DEPLOYMENT_ID);
    payload.put("state", "SUCCEEDED");
    return WebhookEvent.create(EVENT_ID, WebhookEventType.DEPLOYMENT_STATE, INSTANT, payload);
  }

  private static Map<String, Object> values() {
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    values.put("event", innerEvent());
    values.put("deliveryId", DELIVERY_ID);
    values.put("sentAt", TIMESTAMP);
    return values;
  }

  private static Map<String, Object> innerEvent() {
    Map<String, Object> payload = new LinkedHashMap<String, Object>();
    payload.put("deploymentId", DEPLOYMENT_ID);
    payload.put("state", "SUCCEEDED");
    Map<String, Object> inner = new LinkedHashMap<String, Object>();
    inner.put("id", EVENT_ID);
    inner.put("type", "deployment.state");
    inner.put("occurredAt", TIMESTAMP);
    inner.put("payload", payload);
    return inner;
  }

  private static void assertRejected(Map<String, Object> values) {
    assertRejected(AuditJson.canonical(values).getBytes(StandardCharsets.UTF_8));
  }

  private static void assertRejected(byte[] json) {
    assertThrows(IllegalArgumentException.class, () -> WebhookPayload.parse(json));
  }
}
