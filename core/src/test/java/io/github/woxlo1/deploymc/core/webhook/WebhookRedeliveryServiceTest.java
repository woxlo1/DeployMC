package io.github.woxlo1.deploymc.core.webhook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WebhookRedeliveryServiceTest {

  private static final String WEBHOOK_ID = "wh_0123456789abcdefghijklmnop";
  private static final String EVENT_ID = "evt_0123456789abcdefghijklmnop";
  private static final String ORIGINAL_ID = "dlv_00000000000000000000000001";
  private static final String REDELIVERY_ID = "dlv_00000000000000000000000002";
  private static final String SECOND_REDELIVERY_ID = "dlv_00000000000000000000000003";
  private static final byte[] SECRET =
      "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.US_ASCII);
  private static final Instant START = Instant.parse("2026-12-12T00:00:00Z");
  private static final String PUBLIC_TARGET = "https://93.184.216.34/hook";

  @TempDir Path tempDir;

  @Test
  void redeliversFailedOriginalWithoutResettingIt() throws Exception {
    WebhookDeliveryStore store = store();
    store.write(delivery(ORIGINAL_ID, WebhookDelivery.State.FAILED, 1));
    String before = store.find(ORIGINAL_ID).get().toJson();
    FakeSender sender = new FakeSender();
    WebhookRedeliveryService service = service(sender, store, new RecordingAudit());

    WebhookRedeliveryResult result =
        service.redeliver(ORIGINAL_ID, registration(), event(), REDELIVERY_ID);

    assertEquals(WebhookRedeliveryOutcome.REDELIVERED, result.outcome());
    WebhookDelivery redelivery = result.delivery().get();
    assertEquals(REDELIVERY_ID, redelivery.id());
    assertEquals(ORIGINAL_ID, redelivery.redeliveryOf());
    assertEquals(WebhookDelivery.State.DELIVERED, redelivery.state());
    assertEquals(before, store.find(ORIGINAL_ID).get().toJson());
    assertEquals(1, sender.calls.size());
    assertEquals(REDELIVERY_ID, WebhookPayload.parse(sender.calls.get(0)).deliveryId());
  }

  @Test
  void allowsDeadLetterOriginal() throws Exception {
    WebhookDeliveryStore store = store();
    store.write(delivery(ORIGINAL_ID, WebhookDelivery.State.DEAD_LETTER, 5));
    WebhookRedeliveryService service = service(new FakeSender(), store, new RecordingAudit());

    WebhookRedeliveryResult result =
        service.redeliver(ORIGINAL_ID, registration(), event(), REDELIVERY_ID);

    assertEquals(WebhookRedeliveryOutcome.REDELIVERED, result.outcome());
  }

  @Test
  void refusesDeliveredOriginal() throws Exception {
    WebhookDeliveryStore store = store();
    store.write(delivery(ORIGINAL_ID, WebhookDelivery.State.DELIVERED, 1));
    FakeSender sender = new FakeSender();
    RecordingAudit audit = new RecordingAudit();
    WebhookRedeliveryService service = service(sender, store, audit);

    WebhookRedeliveryResult result =
        service.redeliver(ORIGINAL_ID, registration(), event(), REDELIVERY_ID);

    assertEquals(WebhookRedeliveryOutcome.REFUSED_DELIVERED, result.outcome());
    assertFalse(result.delivery().isPresent());
    assertTrue(sender.calls.isEmpty());
    assertEquals(1, store.list().size());
    assertEquals(
        Arrays.asList("webhooks.deliver|" + WEBHOOK_ID + "|" + ORIGINAL_ID + "|denied"),
        audit.entries);
  }

  @Test
  void refusesASecondRedeliveryOfTheSameOriginal() throws Exception {
    WebhookDeliveryStore store = store();
    store.write(delivery(ORIGINAL_ID, WebhookDelivery.State.FAILED, 1));
    WebhookRedeliveryService service = service(new FakeSender(), store, new RecordingAudit());
    service.redeliver(ORIGINAL_ID, registration(), event(), REDELIVERY_ID);

    WebhookRedeliveryResult second =
        service.redeliver(ORIGINAL_ID, registration(), event(), SECOND_REDELIVERY_ID);

    assertEquals(WebhookRedeliveryOutcome.REFUSED_DUPLICATE, second.outcome());
    assertFalse(second.delivery().isPresent());
    assertEquals(2, store.list().size());
  }

  @Test
  void refusesToChainARedelivery() throws Exception {
    WebhookDeliveryStore store = store();
    store.write(delivery(ORIGINAL_ID, WebhookDelivery.State.FAILED, 1));
    FakeSender sender = new FakeSender();
    sender.results.add(SendResult.rejected(403));
    WebhookRedeliveryService service = service(sender, store, new RecordingAudit());
    WebhookDelivery redelivery =
        service.redeliver(ORIGINAL_ID, registration(), event(), REDELIVERY_ID).delivery().get();
    assertEquals(WebhookDelivery.State.DEAD_LETTER, redelivery.state());

    WebhookRedeliveryResult chained =
        service.redeliver(REDELIVERY_ID, registration(), event(), SECOND_REDELIVERY_ID);

    assertEquals(WebhookRedeliveryOutcome.REFUSED_CHAIN, chained.outcome());
    assertEquals(2, store.list().size());
  }

  @Test
  void reportsNotFoundWithoutAuditing() throws Exception {
    RecordingAudit audit = new RecordingAudit();
    WebhookRedeliveryService service = service(new FakeSender(), store(), audit);

    WebhookRedeliveryResult result =
        service.redeliver(ORIGINAL_ID, registration(), event(), REDELIVERY_ID);

    assertEquals(WebhookRedeliveryOutcome.NOT_FOUND, result.outcome());
    assertFalse(result.delivery().isPresent());
    assertTrue(audit.entries.isEmpty());
  }

  @Test
  void auditsPendingThenSuccessInOrder() throws Exception {
    WebhookDeliveryStore store = store();
    store.write(delivery(ORIGINAL_ID, WebhookDelivery.State.FAILED, 1));
    RecordingAudit audit = new RecordingAudit();
    WebhookRedeliveryService service = service(new FakeSender(), store, audit);

    service.redeliver(ORIGINAL_ID, registration(), event(), REDELIVERY_ID);

    assertEquals(
        Arrays.asList(
            "webhooks.deliver|" + WEBHOOK_ID + "|" + REDELIVERY_ID + "|pending",
            "webhooks.deliver|" + WEBHOOK_ID + "|" + REDELIVERY_ID + "|success"),
        audit.entries);
  }

  @Test
  void auditsPendingThenFailedWhenTheSendFails() throws Exception {
    WebhookDeliveryStore store = store();
    store.write(delivery(ORIGINAL_ID, WebhookDelivery.State.FAILED, 1));
    FakeSender sender = new FakeSender();
    sender.results.add(SendResult.rejected(403));
    RecordingAudit audit = new RecordingAudit();
    WebhookRedeliveryService service = service(sender, store, audit);

    service.redeliver(ORIGINAL_ID, registration(), event(), REDELIVERY_ID);

    assertEquals(
        Arrays.asList(
            "webhooks.deliver|" + WEBHOOK_ID + "|" + REDELIVERY_ID + "|pending",
            "webhooks.deliver|" + WEBHOOK_ID + "|" + REDELIVERY_ID + "|failed"),
        audit.entries);
  }

  @Test
  void auditsFailureWhenDispatchIsRefused() throws Exception {
    WebhookDeliveryStore store = store();
    store.write(delivery(ORIGINAL_ID, WebhookDelivery.State.FAILED, 1));
    RecordingAudit audit = new RecordingAudit();
    WebhookRedeliveryService service = service(new FakeSender(), store, audit);

    assertEquals(
        WebhookDispatchException.Reason.DISABLED,
        assertThrows(
                WebhookDispatchException.class,
                () ->
                    service.redeliver(ORIGINAL_ID, disabledRegistration(), event(), REDELIVERY_ID))
            .reason());
    assertEquals(
        Arrays.asList(
            "webhooks.deliver|" + WEBHOOK_ID + "|" + REDELIVERY_ID + "|pending",
            "webhooks.deliver|" + WEBHOOK_ID + "|" + REDELIVERY_ID + "|failed"),
        audit.entries);
    assertEquals(1, store.list().size());
  }

  @Test
  void rejectsMismatchedIdentityAndUnusableIds() throws Exception {
    WebhookDeliveryStore store = store();
    store.write(delivery(ORIGINAL_ID, WebhookDelivery.State.FAILED, 1));
    WebhookRedeliveryService service = service(new FakeSender(), store, new RecordingAudit());

    assertThrows(
        IllegalArgumentException.class,
        () -> service.redeliver(ORIGINAL_ID, registration(), otherEvent(), REDELIVERY_ID));
    assertThrows(
        IllegalArgumentException.class,
        () -> service.redeliver(ORIGINAL_ID, registration(), event(), ORIGINAL_ID));
    assertThrows(
        IllegalArgumentException.class,
        () -> service.redeliver("dlv_short", registration(), event(), REDELIVERY_ID));
  }

  private WebhookDeliveryStore store() throws Exception {
    return WebhookDeliveryStore.load(tempDir.resolve("deliveries.d"));
  }

  private WebhookRedeliveryService service(
      WebhookSender sender, WebhookDeliveryStore store, WebhookAudit audit) {
    return new WebhookRedeliveryService(sender, store, new MutableClock(START), audit);
  }

  private static WebhookDelivery delivery(String id, WebhookDelivery.State state, int attempts) {
    return WebhookDelivery.create(
        id,
        WEBHOOK_ID,
        EVENT_ID,
        state,
        attempts,
        500,
        state == WebhookDelivery.State.DELIVERED ? "" : "webhooks.failed",
        START,
        START,
        START);
  }

  private static WebhookRegistration registration() {
    return WebhookRegistration.create(
        WEBHOOK_ID,
        PUBLIC_TARGET,
        EnumSet.of(WebhookEventType.DEPLOYMENT_STATE),
        true,
        START,
        START,
        SECRET);
  }

  private static WebhookRegistration disabledRegistration() {
    return WebhookRegistration.create(
        WEBHOOK_ID,
        PUBLIC_TARGET,
        EnumSet.of(WebhookEventType.DEPLOYMENT_STATE),
        false,
        START,
        START,
        SECRET);
  }

  private static WebhookEvent event() {
    Map<String, String> payload = new LinkedHashMap<String, String>();
    payload.put("deploymentId", "dep-0123456789abcdef0123456789abcdef");
    payload.put("state", "SUCCEEDED");
    return WebhookEvent.create(EVENT_ID, WebhookEventType.DEPLOYMENT_STATE, START, payload);
  }

  private static WebhookEvent otherEvent() {
    Map<String, String> payload = new LinkedHashMap<String, String>();
    payload.put("deploymentId", "dep-0123456789abcdef0123456789abcdef");
    payload.put("state", "SUCCEEDED");
    return WebhookEvent.create(
        "evt_abcdefghijklmnopqrstuvwxyz", WebhookEventType.DEPLOYMENT_STATE, START, payload);
  }

  private static final class RecordingAudit implements WebhookAudit {
    private final List<String> entries = new ArrayList<String>();

    @Override
    public void record(Action action, String webhookId, String deliveryId, Outcome outcome) {
      entries.add(action.wire() + "|" + webhookId + "|" + deliveryId + "|" + outcome.wire());
    }
  }

  private static final class MutableClock extends Clock {
    private final Instant instant;

    private MutableClock(Instant instant) {
      this.instant = instant;
    }

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return instant;
    }
  }

  private static final class FakeSender implements WebhookSender {
    private final Deque<SendResult> results = new ArrayDeque<SendResult>();
    private final List<byte[]> calls = new ArrayList<byte[]>();

    @Override
    public SendResult send(WebhookTarget target, byte[] body, int timeoutMillis) {
      return send(target, body, "", timeoutMillis);
    }

    @Override
    public SendResult send(
        WebhookTarget target, byte[] body, String signatureHeader, int timeoutMillis) {
      calls.add(body);
      return results.isEmpty() ? SendResult.delivered(200) : results.removeFirst();
    }
  }
}
