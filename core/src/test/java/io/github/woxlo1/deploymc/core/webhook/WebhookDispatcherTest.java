package io.github.woxlo1.deploymc.core.webhook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WebhookDispatcherTest {

  private static final String REGISTRATION_ID = "wh_0123456789abcdefghijklmnop";
  private static final String EVENT_ID = "evt_0123456789abcdefghijklmnop";
  private static final String DELIVERY_ID = "dlv_0123456789abcdefghijklmnop";
  private static final String OTHER_DELIVERY_ID = "dlv_abcdefghijklmnopqrstuvwxyz";
  private static final byte[] SECRET =
      "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.US_ASCII);
  private static final Instant START = Instant.parse("2026-12-12T00:00:00Z");
  private static final String PUBLIC_TARGET = "https://93.184.216.34/hook";
  private static final String PRIVATE_TARGET = "http://127.0.0.1/hook";

  @TempDir Path tempDir;

  @Test
  void deliversSuccessfullyAndSignsThePayload() throws Exception {
    FakeSender sender = new FakeSender();
    MutableClock clock = new MutableClock(START);
    WebhookDeliveryStore store = store();
    WebhookDispatcher dispatcher = dispatcher(sender, store, clock, false);

    WebhookDelivery delivery =
        dispatcher.dispatch(registration(PUBLIC_TARGET), event(), DELIVERY_ID);

    assertEquals(WebhookDelivery.State.DELIVERED, delivery.state());
    assertEquals(1, delivery.attempts());
    assertEquals(200, delivery.lastStatusCode());
    assertEquals("", delivery.failureCode());
    assertEquals(START, delivery.nextAttemptAt());
    assertEquals(1, sender.calls.size());
    Call call = sender.calls.get(0);
    assertEquals(PUBLIC_TARGET, call.target.uri().toString());
    assertEquals(WebhookDispatcher.TIMEOUT_MILLIS, call.timeoutMillis);
    assertTrue(
        WebhookSignature.verify(
            SECRET, call.signatureHeader, call.body, START.getEpochSecond(), 0L));
    WebhookPayload payload = WebhookPayload.parse(call.body);
    assertEquals(DELIVERY_ID, payload.deliveryId());
    assertEquals(EVENT_ID, payload.event().id());
    assertEquals(START, payload.sentAt());

    WebhookDelivery reloaded = WebhookDeliveryStore.load(store.directory()).find(DELIVERY_ID).get();
    assertEquals(delivery.toJson(), reloaded.toJson());
  }

  @Test
  void retriesAfterTransientFailureThenSucceeds() throws Exception {
    FakeSender sender = new FakeSender();
    sender.results.add(SendResult.failed(503));
    sender.results.add(SendResult.delivered(200));
    MutableClock clock = new MutableClock(START);
    WebhookDispatcher dispatcher = dispatcher(sender, store(), clock, false);

    WebhookDelivery first = dispatcher.dispatch(registration(PUBLIC_TARGET), event(), DELIVERY_ID);
    assertEquals(WebhookDelivery.State.FAILED, first.state());
    assertEquals(1, first.attempts());
    assertEquals(503, first.lastStatusCode());
    assertEquals("webhooks.failed", first.failureCode());
    assertEquals(START.plusSeconds(30), first.nextAttemptAt());

    clock.advance(Duration.ofSeconds(30));
    WebhookDelivery second = dispatcher.dispatch(registration(PUBLIC_TARGET), event(), DELIVERY_ID);
    assertEquals(WebhookDelivery.State.DELIVERED, second.state());
    assertEquals(2, second.attempts());
    assertEquals(2, sender.calls.size());
  }

  @Test
  void preservesTheRedeliveryLinkAcrossRetries() throws Exception {
    FakeSender sender = new FakeSender();
    sender.results.add(SendResult.failed(503));
    sender.results.add(SendResult.delivered(200));
    MutableClock clock = new MutableClock(START);
    WebhookDispatcher dispatcher = dispatcher(sender, store(), clock, false);

    WebhookDelivery first =
        dispatcher.dispatch(registration(PUBLIC_TARGET), event(), DELIVERY_ID, OTHER_DELIVERY_ID);
    assertEquals(OTHER_DELIVERY_ID, first.redeliveryOf());
    assertEquals(WebhookDelivery.State.FAILED, first.state());

    clock.advance(Duration.ofSeconds(30));
    WebhookDelivery second = dispatcher.dispatch(registration(PUBLIC_TARGET), event(), DELIVERY_ID);
    assertEquals(OTHER_DELIVERY_ID, second.redeliveryOf());
    assertEquals(WebhookDelivery.State.DELIVERED, second.state());
  }

  @Test
  void skipsUntilTheNextAttemptTime() throws Exception {
    FakeSender sender = new FakeSender();
    sender.results.add(SendResult.failed(500));
    MutableClock clock = new MutableClock(START);
    WebhookDispatcher dispatcher = dispatcher(sender, store(), clock, false);

    WebhookDelivery first = dispatcher.dispatch(registration(PUBLIC_TARGET), event(), DELIVERY_ID);
    WebhookDelivery skipped =
        dispatcher.dispatch(registration(PUBLIC_TARGET), event(), DELIVERY_ID);

    assertEquals(first.toJson(), skipped.toJson());
    assertEquals(1, sender.calls.size());
  }

  @Test
  void movesToDeadLetterAfterExhaustingAttempts() throws Exception {
    FakeSender sender = new FakeSender();
    for (int index = 0; index < WebhookDelivery.MAX_ATTEMPTS; index++) {
      sender.results.add(SendResult.failed(500));
    }
    MutableClock clock = new MutableClock(START);
    WebhookDispatcher dispatcher = dispatcher(sender, store(), clock, false);
    WebhookRetryPolicy policy = new WebhookRetryPolicy();

    WebhookDelivery delivery = null;
    for (int attempt = 1; attempt <= WebhookDelivery.MAX_ATTEMPTS; attempt++) {
      delivery = dispatcher.dispatch(registration(PUBLIC_TARGET), event(), DELIVERY_ID);
      if (attempt < WebhookDelivery.MAX_ATTEMPTS) {
        assertEquals(WebhookDelivery.State.FAILED, delivery.state());
        clock.advance(Duration.ofMillis(policy.nextDelayMillis(attempt)));
      }
    }

    assertEquals(WebhookDelivery.State.DEAD_LETTER, delivery.state());
    assertEquals(WebhookDelivery.MAX_ATTEMPTS, delivery.attempts());
    assertEquals(WebhookDelivery.MAX_ATTEMPTS, sender.calls.size());
  }

  @Test
  void doesNotRetryRejectedDelivery() throws Exception {
    FakeSender sender = new FakeSender();
    sender.results.add(SendResult.rejected(403));
    MutableClock clock = new MutableClock(START);
    WebhookDispatcher dispatcher = dispatcher(sender, store(), clock, false);

    WebhookDelivery delivery =
        dispatcher.dispatch(registration(PUBLIC_TARGET), event(), DELIVERY_ID);

    assertEquals(WebhookDelivery.State.DEAD_LETTER, delivery.state());
    assertEquals(1, delivery.attempts());
    assertEquals(403, delivery.lastStatusCode());
    assertEquals("webhooks.rejected", delivery.failureCode());
    assertEquals(1, sender.calls.size());
  }

  @Test
  void blocksSsrfTargetWithoutCallingTheSender() throws Exception {
    FakeSender sender = new FakeSender();
    MutableClock clock = new MutableClock(START);
    WebhookDispatcher dispatcher = dispatcher(sender, store(), clock, false);

    WebhookDelivery delivery =
        dispatcher.dispatch(registration(PRIVATE_TARGET), event(), DELIVERY_ID);

    assertEquals(WebhookDelivery.State.DEAD_LETTER, delivery.state());
    assertEquals(1, delivery.attempts());
    assertEquals(0, delivery.lastStatusCode());
    assertEquals("webhooks.ssrf-blocked", delivery.failureCode());
    assertTrue(sender.calls.isEmpty());
  }

  @Test
  void sendsToPrivateTargetsOnlyWhenTheHostAllowsThem() throws Exception {
    FakeSender sender = new FakeSender();
    MutableClock clock = new MutableClock(START);
    WebhookDispatcher dispatcher = dispatcher(sender, store(), clock, true);

    WebhookDelivery delivery =
        dispatcher.dispatch(registration(PRIVATE_TARGET), event(), DELIVERY_ID);

    assertEquals(WebhookDelivery.State.DELIVERED, delivery.state());
    assertEquals(1, sender.calls.size());
  }

  @Test
  void recordsTimeoutAsRetryableFailure() throws Exception {
    FakeSender sender = new FakeSender();
    sender.results.add(SendResult.timeout());
    sender.results.add(SendResult.delivered(200));
    MutableClock clock = new MutableClock(START);
    WebhookDispatcher dispatcher = dispatcher(sender, store(), clock, false);

    WebhookDelivery first = dispatcher.dispatch(registration(PUBLIC_TARGET), event(), DELIVERY_ID);
    assertEquals(WebhookDelivery.State.FAILED, first.state());
    assertEquals(0, first.lastStatusCode());
    assertEquals("webhooks.timeout", first.failureCode());

    clock.advance(Duration.ofSeconds(30));
    WebhookDelivery second = dispatcher.dispatch(registration(PUBLIC_TARGET), event(), DELIVERY_ID);
    assertEquals(WebhookDelivery.State.DELIVERED, second.state());
    assertEquals(2, second.attempts());
  }

  @Test
  void recordsSenderFailureInsteadOfPropagatingIt() throws Exception {
    WebhookSender sender =
        new WebhookSender() {
          @Override
          public SendResult send(WebhookTarget target, byte[] body, int timeoutMillis) {
            throw new IllegalStateException("transport exploded");
          }
        };
    MutableClock clock = new MutableClock(START);
    WebhookDispatcher dispatcher = dispatcher(sender, store(), clock, false);

    WebhookDelivery delivery =
        dispatcher.dispatch(registration(PUBLIC_TARGET), event(), DELIVERY_ID);

    assertEquals(WebhookDelivery.State.FAILED, delivery.state());
    assertEquals(0, delivery.lastStatusCode());
    assertEquals("webhooks.failed", delivery.failureCode());
  }

  @Test
  void neverRetriesDeadLetterOrDeliveredDeliveries() throws Exception {
    FakeSender sender = new FakeSender();
    sender.results.add(SendResult.rejected(400));
    MutableClock clock = new MutableClock(START);
    WebhookDispatcher dispatcher = dispatcher(sender, store(), clock, false);

    WebhookDelivery deadLetter =
        dispatcher.dispatch(registration(PUBLIC_TARGET), event(), DELIVERY_ID);
    WebhookDelivery again = dispatcher.dispatch(registration(PUBLIC_TARGET), event(), DELIVERY_ID);

    assertEquals(deadLetter.toJson(), again.toJson());
    assertEquals(1, sender.calls.size());

    sender.results.add(SendResult.delivered(200));
    WebhookDelivery delivered =
        dispatcher.dispatch(registration(PUBLIC_TARGET), event(), OTHER_DELIVERY_ID);
    WebhookDelivery deliveredAgain =
        dispatcher.dispatch(registration(PUBLIC_TARGET), event(), OTHER_DELIVERY_ID);

    assertEquals(WebhookDelivery.State.DELIVERED, delivered.state());
    assertEquals(delivered.toJson(), deliveredAgain.toJson());
    assertEquals(2, sender.calls.size());
  }

  @Test
  void rejectsConcurrentDeliveryForTheSameWebhook() throws Exception {
    final MutableClock clock = new MutableClock(START);
    final WebhookDispatcher[] dispatcher = new WebhookDispatcher[1];
    final WebhookDispatchException[] nestedFailure = new WebhookDispatchException[1];
    WebhookSender sender =
        new WebhookSender() {
          @Override
          public SendResult send(WebhookTarget target, byte[] body, int timeoutMillis) {
            return SendResult.delivered(200);
          }

          @Override
          public SendResult send(
              WebhookTarget target, byte[] body, String signatureHeader, int timeoutMillis) {
            try {
              dispatcher[0].dispatch(registration(PUBLIC_TARGET), event(), OTHER_DELIVERY_ID);
            } catch (WebhookDispatchException failure) {
              nestedFailure[0] = failure;
            }
            return SendResult.delivered(200);
          }
        };
    dispatcher[0] = dispatcher(sender, store(), clock, false);

    dispatcher[0].dispatch(registration(PUBLIC_TARGET), event(), DELIVERY_ID);

    assertEquals(WebhookDispatchException.Reason.BUSY, nestedFailure[0].reason());
  }

  @Test
  void rejectsEventsTheRegistrationDoesNotSubscribeTo() throws Exception {
    FakeSender sender = new FakeSender();
    MutableClock clock = new MutableClock(START);
    WebhookDispatcher dispatcher = dispatcher(sender, store(), clock, false);
    WebhookEvent snapshot =
        WebhookEvent.create(
            EVENT_ID,
            WebhookEventType.SNAPSHOT_CREATED,
            START,
            payload("snapshotId", "snap_0123456789abcdefghijklmnop"));

    assertThrows(
        IllegalArgumentException.class,
        () -> dispatcher.dispatch(registration(PUBLIC_TARGET), snapshot, DELIVERY_ID));
    assertTrue(sender.calls.isEmpty());
  }

  private WebhookDeliveryStore store() throws WebhookDeliveryStoreException {
    return WebhookDeliveryStore.load(tempDir.resolve("deliveries.d"));
  }

  private static WebhookDispatcher dispatcher(
      WebhookSender sender, WebhookDeliveryStore store, Clock clock, boolean allowPrivateTargets) {
    return new WebhookDispatcher(
        sender, store, clock, new WebhookRetryPolicy(), allowPrivateTargets, 16);
  }

  private static WebhookRegistration registration(String target) {
    return WebhookRegistration.create(
        REGISTRATION_ID,
        target,
        EnumSet.of(WebhookEventType.DEPLOYMENT_STATE),
        true,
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

  private static Map<String, String> payload(String key, String value) {
    Map<String, String> payload = new LinkedHashMap<String, String>();
    payload.put(key, value);
    return payload;
  }

  private static final class MutableClock extends Clock {
    private Instant instant;

    private MutableClock(Instant instant) {
      this.instant = instant;
    }

    private void advance(Duration duration) {
      this.instant = this.instant.plus(duration);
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
    private final List<Call> calls = new ArrayList<Call>();

    @Override
    public SendResult send(WebhookTarget target, byte[] body, int timeoutMillis) {
      return send(target, body, "", timeoutMillis);
    }

    @Override
    public SendResult send(
        WebhookTarget target, byte[] body, String signatureHeader, int timeoutMillis) {
      calls.add(new Call(target, body, signatureHeader, timeoutMillis));
      return results.isEmpty() ? SendResult.delivered(200) : results.removeFirst();
    }
  }

  private static final class Call {
    private final WebhookTarget target;
    private final byte[] body;
    private final String signatureHeader;
    private final int timeoutMillis;

    private Call(WebhookTarget target, byte[] body, String signatureHeader, int timeoutMillis) {
      this.target = target;
      this.body = body;
      this.signatureHeader = signatureHeader;
      this.timeoutMillis = timeoutMillis;
    }
  }
}
