package io.github.woxlo1.deploymc.core.webhook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.woxlo1.deploymc.core.audit.AuditJson;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WebhookDeliveryTest {

  private static final String DELIVERY_ID = "dlv_0123456789abcdefghijklmnop";
  private static final String ORIGINAL_ID = "dlv_abcdefghijklmnopqrstuvwxyz";
  private static final String WEBHOOK_ID = "wh_0123456789abcdefghijklmnop";
  private static final String EVENT_ID = "evt_0123456789abcdefghijklmnop";
  private static final String TIMESTAMP = "2026-12-12T00:00:00Z";
  private static final Instant INSTANT = Instant.parse(TIMESTAMP);

  @Test
  void roundTripsEveryStateAndBoundary() {
    for (WebhookDelivery.State state : WebhookDelivery.State.values()) {
      WebhookDelivery delivery =
          WebhookDelivery.create(
              DELIVERY_ID, WEBHOOK_ID, EVENT_ID, state, 0, 0, "", INSTANT, INSTANT, INSTANT);
      assertEquals(delivery.toJson(), WebhookDelivery.parse(delivery.toJsonBytes()).toJson());
    }
    WebhookDelivery maximum =
        WebhookDelivery.create(
            DELIVERY_ID,
            WEBHOOK_ID,
            EVENT_ID,
            WebhookDelivery.State.DEAD_LETTER,
            WebhookDelivery.MAX_ATTEMPTS,
            599,
            "webhooks.timeout",
            INSTANT,
            INSTANT,
            INSTANT);
    assertEquals(maximum.toJson(), WebhookDelivery.parse(maximum.toJsonBytes()).toJson());
    WebhookDelivery firstStatus =
        WebhookDelivery.create(
            DELIVERY_ID,
            WEBHOOK_ID,
            EVENT_ID,
            WebhookDelivery.State.FAILED,
            1,
            100,
            "webhooks.rejected",
            INSTANT,
            INSTANT,
            INSTANT);
    assertEquals(firstStatus.toJson(), WebhookDelivery.parse(firstStatus.toJsonBytes()).toJson());
  }

  @Test
  void roundTripsTheOptionalRedeliveryLink() {
    WebhookDelivery original =
        WebhookDelivery.create(
            ORIGINAL_ID,
            WEBHOOK_ID,
            EVENT_ID,
            WebhookDelivery.State.FAILED,
            1,
            500,
            "webhooks.failed",
            INSTANT,
            INSTANT,
            INSTANT);
    WebhookDelivery redelivery =
        WebhookDelivery.create(
            DELIVERY_ID,
            WEBHOOK_ID,
            EVENT_ID,
            WebhookDelivery.State.FAILED,
            0,
            0,
            "",
            INSTANT,
            INSTANT,
            INSTANT,
            ORIGINAL_ID);
    assertNull(original.redeliveryOf());
    assertEquals(ORIGINAL_ID, redelivery.redeliveryOf());
    assertEquals(original.toJson(), WebhookDelivery.parse(original.toJsonBytes()).toJson());
    assertEquals(redelivery.toJson(), WebhookDelivery.parse(redelivery.toJsonBytes()).toJson());
  }

  @Test
  void createRejectsInvalidRedeliveryLinks() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            WebhookDelivery.create(
                DELIVERY_ID,
                WEBHOOK_ID,
                EVENT_ID,
                WebhookDelivery.State.FAILED,
                0,
                0,
                "",
                INSTANT,
                INSTANT,
                INSTANT,
                DELIVERY_ID));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            WebhookDelivery.create(
                DELIVERY_ID,
                WEBHOOK_ID,
                EVENT_ID,
                WebhookDelivery.State.FAILED,
                0,
                0,
                "",
                INSTANT,
                INSTANT,
                INSTANT,
                "dlv_short"));
  }

  @Test
  void createRejectsOutOfBoundsFields() {
    assertThrows(
        IllegalArgumentException.class,
        () -> create("dlv_short", WEBHOOK_ID, EVENT_ID, WebhookDelivery.State.PENDING, 0, 0, ""));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            create(
                DELIVERY_ID,
                "evt_0123456789abcdefghijklmnop",
                EVENT_ID,
                WebhookDelivery.State.PENDING,
                0,
                0,
                ""));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            create(
                DELIVERY_ID,
                WEBHOOK_ID,
                "whk_0123456789abcdefghijklmnop",
                WebhookDelivery.State.PENDING,
                0,
                0,
                ""));
    assertThrows(
        IllegalArgumentException.class,
        () -> create(DELIVERY_ID, WEBHOOK_ID, EVENT_ID, null, 0, 0, ""));
    assertThrows(
        IllegalArgumentException.class,
        () -> create(DELIVERY_ID, WEBHOOK_ID, EVENT_ID, WebhookDelivery.State.PENDING, -1, 0, ""));
    assertThrows(
        IllegalArgumentException.class,
        () -> create(DELIVERY_ID, WEBHOOK_ID, EVENT_ID, WebhookDelivery.State.PENDING, 6, 0, ""));
    assertThrows(
        IllegalArgumentException.class,
        () -> create(DELIVERY_ID, WEBHOOK_ID, EVENT_ID, WebhookDelivery.State.PENDING, 0, 99, ""));
    assertThrows(
        IllegalArgumentException.class,
        () -> create(DELIVERY_ID, WEBHOOK_ID, EVENT_ID, WebhookDelivery.State.PENDING, 0, 600, ""));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            create(
                DELIVERY_ID,
                WEBHOOK_ID,
                EVENT_ID,
                WebhookDelivery.State.PENDING,
                0,
                0,
                "Bad Code"));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            create(
                DELIVERY_ID, WEBHOOK_ID, EVENT_ID, WebhookDelivery.State.PENDING, 0, 0, "UPPER"));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            create(
                DELIVERY_ID,
                WEBHOOK_ID,
                EVENT_ID,
                WebhookDelivery.State.PENDING,
                0,
                0,
                repeat('a', 65)));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            WebhookDelivery.create(
                DELIVERY_ID,
                WEBHOOK_ID,
                EVENT_ID,
                WebhookDelivery.State.PENDING,
                0,
                0,
                "",
                null,
                INSTANT,
                INSTANT));
  }

  @Test
  void parseRejectsInvalidFields() {
    Map<String, Object> values = values();
    values.put("id", "evt_0123456789abcdefghijklmnop");
    assertRejected(values);

    values = values();
    values.put("webhookId", "dlv_0123456789abcdefghijklmnop");
    assertRejected(values);

    values = values();
    values.put("eventId", "whk_0123456789abcdefghijklmnop");
    assertRejected(values);

    values = values();
    values.put("state", "UNKNOWN");
    assertRejected(values);

    values = values();
    values.put("state", Long.valueOf(1L));
    assertRejected(values);

    values = values();
    values.put("attempts", Long.valueOf(6L));
    assertRejected(values);

    values = values();
    values.put("attempts", "-1");
    assertRejected(values);

    values = values();
    values.put("lastStatusCode", Long.valueOf(99L));
    assertRejected(values);

    values = values();
    values.put("lastStatusCode", Long.valueOf(600L));
    assertRejected(values);

    values = values();
    values.put("failureCode", "Bad Code");
    assertRejected(values);

    values = values();
    values.put("createdAt", "2026-12-12T00:00:00+00:00");
    assertRejected(values);

    values = values();
    values.put("updatedAt", "2026-12-12T00:00:00.000Z");
    assertRejected(values);

    values = values();
    values.put("nextAttemptAt", Long.valueOf(0L));
    assertRejected(values);

    values = values();
    values.put("redeliveryOf", "dlv_short");
    assertRejected(values);

    values = values();
    values.put("redeliveryOf", DELIVERY_ID);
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
            .replaceFirst("\\{", "{\"id\":\"" + DELIVERY_ID + "\",")
            .getBytes(StandardCharsets.UTF_8));
    assertRejected((canonical + "x").getBytes(StandardCharsets.UTF_8));
    assertRejected(new byte[] {(byte) 0xc3, (byte) 0x28});
    byte[] oversized = new byte[WebhookDelivery.MAX_SERIALIZED_BYTES + 1];
    Arrays.fill(oversized, (byte) ' ');
    assertRejected(oversized);
  }

  private static WebhookDelivery create(
      String id,
      String webhookId,
      String eventId,
      WebhookDelivery.State state,
      int attempts,
      int lastStatusCode,
      String failureCode) {
    return WebhookDelivery.create(
        id,
        webhookId,
        eventId,
        state,
        attempts,
        lastStatusCode,
        failureCode,
        INSTANT,
        INSTANT,
        INSTANT);
  }

  private static Map<String, Object> values() {
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    values.put("id", DELIVERY_ID);
    values.put("webhookId", WEBHOOK_ID);
    values.put("eventId", EVENT_ID);
    values.put("state", "PENDING");
    values.put("attempts", Long.valueOf(0L));
    values.put("lastStatusCode", Long.valueOf(0L));
    values.put("failureCode", "");
    values.put("createdAt", TIMESTAMP);
    values.put("updatedAt", TIMESTAMP);
    values.put("nextAttemptAt", TIMESTAMP);
    return values;
  }

  private static void assertRejected(Map<String, Object> values) {
    assertRejected(AuditJson.canonical(values).getBytes(StandardCharsets.UTF_8));
  }

  private static void assertRejected(byte[] json) {
    assertThrows(IllegalArgumentException.class, () -> WebhookDelivery.parse(json));
  }

  private static String repeat(char value, int count) {
    StringBuilder result = new StringBuilder(count);
    for (int index = 0; index < count; index++) {
      result.append(value);
    }
    return result.toString();
  }
}
