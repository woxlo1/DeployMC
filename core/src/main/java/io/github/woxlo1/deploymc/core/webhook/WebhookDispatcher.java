package io.github.woxlo1.deploymc.core.webhook;

import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Runs one bounded webhook delivery attempt and records its state.
 *
 * <p>Every attempt re-validates the target at delivery time, builds the canonical {@link
 * WebhookPayload}, signs it with the registration secret, and calls the host-supplied {@link
 * WebhookSender} with a 10-second timeout. The resulting {@link WebhookDelivery} is persisted as
 * {@code DELIVERED}, {@code FAILED} with the next attempt time, or {@code DEAD_LETTER} after the
 * final attempt or a non-retryable rejection. A dead-letter or delivered record is never sent
 * again.
 *
 * <p>Admission is bounded in process: at most one attempt per webhook id may be in flight and the
 * pending set is capped, so a slow target cannot grow unbounded work.
 */
public final class WebhookDispatcher {

  /** Per-attempt timeout required by the master specification. */
  public static final int TIMEOUT_MILLIS = 10 * 1000;

  /** Default bound on queued or in-flight deliveries. */
  public static final int DEFAULT_MAX_PENDING_DELIVERIES = 1024;

  /** Hard upper bound on the configurable pending set. */
  public static final int MAX_PENDING_DELIVERIES = 4096;

  private static final String FAILURE_FAILED = "webhooks.failed";
  private static final String FAILURE_REJECTED = "webhooks.rejected";
  private static final String FAILURE_TIMEOUT = "webhooks.timeout";
  private static final String FAILURE_SSRF = "webhooks.ssrf-blocked";

  private final WebhookSender sender;
  private final WebhookDeliveryStore store;
  private final Clock clock;
  private final WebhookRetryPolicy retryPolicy;
  private final boolean allowPrivateTargets;
  private final int maxPendingDeliveries;
  private final Object admissionLock = new Object();
  private final Set<String> inFlightWebhooks = new HashSet<String>();
  private final Set<String> pendingDeliveries = new HashSet<String>();

  /** Default dispatcher: default retry policy, private targets blocked, default pending bound. */
  public WebhookDispatcher(WebhookSender sender, WebhookDeliveryStore store, Clock clock) {
    this(sender, store, clock, new WebhookRetryPolicy(), false, DEFAULT_MAX_PENDING_DELIVERIES);
  }

  /** Fully specified dispatcher. */
  public WebhookDispatcher(
      WebhookSender sender,
      WebhookDeliveryStore store,
      Clock clock,
      WebhookRetryPolicy retryPolicy,
      boolean allowPrivateTargets,
      int maxPendingDeliveries) {
    this.sender = Objects.requireNonNull(sender, "sender");
    this.store = Objects.requireNonNull(store, "store");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.retryPolicy = Objects.requireNonNull(retryPolicy, "retryPolicy");
    if (maxPendingDeliveries < 1 || maxPendingDeliveries > MAX_PENDING_DELIVERIES) {
      throw new IllegalArgumentException(
          "maxPendingDeliveries must be between 1 and " + MAX_PENDING_DELIVERIES);
    }
    this.allowPrivateTargets = allowPrivateTargets;
    this.maxPendingDeliveries = maxPendingDeliveries;
  }

  /**
   * Attempts delivery of one event under one registration. The delivery id is supplied by the host
   * so the same record is reused across retries and a redelivery can use a fresh id.
   */
  public WebhookDelivery dispatch(
      WebhookRegistration registration, WebhookEvent event, String deliveryId)
      throws WebhookDispatchException {
    return dispatch(registration, event, deliveryId, null);
  }

  /**
   * Attempts delivery and records the new delivery as a redelivery of {@code redeliveryOf}.
   *
   * <p>An existing record keeps the link it was created with: retrying a redelivery through the
   * three-argument overload never drops or changes it, and passing a different link for an existing
   * id fails closed.
   */
  public WebhookDelivery dispatch(
      WebhookRegistration registration, WebhookEvent event, String deliveryId, String redeliveryOf)
      throws WebhookDispatchException {
    Objects.requireNonNull(registration, "registration");
    Objects.requireNonNull(event, "event");
    if (deliveryId == null || !WebhookJson.DELIVERY_ID.matcher(deliveryId).matches()) {
      throw new IllegalArgumentException("invalid delivery id");
    }
    if (redeliveryOf != null
        && (!WebhookJson.DELIVERY_ID.matcher(redeliveryOf).matches()
            || redeliveryOf.equals(deliveryId))) {
      throw new IllegalArgumentException("invalid redelivery id");
    }
    if (!registration.events().contains(event.type())) {
      throw new IllegalArgumentException("event type is not subscribed by the webhook");
    }
    if (!registration.enabled()) {
      throw new WebhookDispatchException(
          WebhookDispatchException.Reason.DISABLED, "webhook is disabled");
    }

    Instant now = clock.instant();
    WebhookDelivery existing = find(deliveryId);
    if (existing != null) {
      requireSameIdentity(existing, registration, event);
      if (redeliveryOf != null && !redeliveryOf.equals(existing.redeliveryOf())) {
        throw new WebhookDispatchException(
            WebhookDispatchException.Reason.RECORD,
            "delivery id already belongs to another redelivery chain");
      }
      redeliveryOf = existing.redeliveryOf();
      if (existing.state() == WebhookDelivery.State.DELIVERED
          || existing.state() == WebhookDelivery.State.DEAD_LETTER) {
        return existing;
      }
      if (existing.attempts() >= retryPolicy.maxAttempts()
          || existing.nextAttemptAt().isAfter(now)) {
        return existing;
      }
    }

    admit(registration.id(), deliveryId);
    try {
      return attempt(registration, event, deliveryId, existing, now, redeliveryOf);
    } finally {
      release(registration.id(), deliveryId);
    }
  }

  private WebhookDelivery attempt(
      WebhookRegistration registration,
      WebhookEvent event,
      String deliveryId,
      WebhookDelivery existing,
      Instant now,
      String redeliveryOf)
      throws WebhookDispatchException {
    int attempts = existing == null ? 0 : existing.attempts();
    int attempt = attempts + 1;
    Instant createdAt = existing == null ? now : existing.createdAt();

    WebhookPayload payload = WebhookPayload.create(event, deliveryId, now);
    byte[] body = payload.toJsonBytes();
    String signatureHeader =
        WebhookSignature.sign(registration.signingSecret(), now.getEpochSecond(), body);

    try {
      registration.target().resolveAndValidate(allowPrivateTargets);
    } catch (WebhookTargetException blocked) {
      WebhookDelivery delivery =
          record(
              existing,
              deliveryId,
              registration,
              event,
              WebhookDelivery.State.DEAD_LETTER,
              attempt,
              0,
              FAILURE_SSRF,
              createdAt,
              now,
              now,
              redeliveryOf);
      return delivery;
    }

    SendResult result;
    try {
      result = sender.send(registration.target(), body, signatureHeader, TIMEOUT_MILLIS);
      if (result == null) {
        result = SendResult.failed(0);
      }
    } catch (RuntimeException senderFailure) {
      // A host sender must not be able to crash the dispatcher or skip the record.
      result = SendResult.failed(0);
    }

    WebhookDelivery.State state;
    String failureCode;
    Instant nextAttemptAt;
    switch (result.outcome()) {
      case DELIVERED:
        state = WebhookDelivery.State.DELIVERED;
        failureCode = "";
        nextAttemptAt = now;
        break;
      case REJECTED:
        state = WebhookDelivery.State.DEAD_LETTER;
        failureCode = FAILURE_REJECTED;
        nextAttemptAt = now;
        break;
      case TIMEOUT:
      case FAILED:
        failureCode =
            result.outcome() == SendResult.Outcome.TIMEOUT ? FAILURE_TIMEOUT : FAILURE_FAILED;
        if (result.retryable() && attempt < retryPolicy.maxAttempts()) {
          state = WebhookDelivery.State.FAILED;
          nextAttemptAt = now.plusMillis(retryPolicy.nextDelayMillis(attempt));
        } else {
          state = WebhookDelivery.State.DEAD_LETTER;
          nextAttemptAt = now;
        }
        break;
      default:
        throw new IllegalStateException("unexpected send outcome");
    }
    return record(
        existing,
        deliveryId,
        registration,
        event,
        state,
        attempt,
        result.statusCode(),
        failureCode,
        createdAt,
        now,
        nextAttemptAt,
        redeliveryOf);
  }

  private WebhookDelivery record(
      WebhookDelivery existing,
      String deliveryId,
      WebhookRegistration registration,
      WebhookEvent event,
      WebhookDelivery.State state,
      int attempts,
      int lastStatusCode,
      String failureCode,
      Instant createdAt,
      Instant updatedAt,
      Instant nextAttemptAt,
      String redeliveryOf)
      throws WebhookDispatchException {
    WebhookDelivery delivery =
        WebhookDelivery.create(
            deliveryId,
            registration.id(),
            event.id(),
            state,
            attempts,
            lastStatusCode,
            failureCode,
            createdAt,
            updatedAt,
            nextAttemptAt,
            redeliveryOf);
    try {
      if (existing == null) {
        store.write(delivery);
      } else {
        store.replace(existing, delivery);
      }
    } catch (WebhookDeliveryStoreException failure) {
      throw new WebhookDispatchException(
          WebhookDispatchException.Reason.STORE, "cannot persist webhook delivery", failure);
    }
    return delivery;
  }

  private WebhookDelivery find(String deliveryId) throws WebhookDispatchException {
    try {
      Optional<WebhookDelivery> found = store.find(deliveryId);
      return found.isPresent() ? found.get() : null;
    } catch (RuntimeException failure) {
      throw new WebhookDispatchException(
          WebhookDispatchException.Reason.STORE, "cannot read webhook delivery", failure);
    }
  }

  private static void requireSameIdentity(
      WebhookDelivery existing, WebhookRegistration registration, WebhookEvent event)
      throws WebhookDispatchException {
    if (!existing.webhookId().equals(registration.id()) || !existing.eventId().equals(event.id())) {
      throw new WebhookDispatchException(
          WebhookDispatchException.Reason.RECORD,
          "delivery id already belongs to another webhook or event");
    }
  }

  private void admit(String webhookId, String deliveryId) throws WebhookDispatchException {
    synchronized (admissionLock) {
      if (inFlightWebhooks.contains(webhookId)) {
        throw new WebhookDispatchException(
            WebhookDispatchException.Reason.BUSY,
            "a delivery is already in flight for this webhook");
      }
      if (pendingDeliveries.size() >= maxPendingDeliveries) {
        throw new WebhookDispatchException(
            WebhookDispatchException.Reason.PENDING_LIMIT, "webhook delivery queue is full");
      }
      inFlightWebhooks.add(webhookId);
      pendingDeliveries.add(deliveryId);
    }
  }

  private void release(String webhookId, String deliveryId) {
    synchronized (admissionLock) {
      inFlightWebhooks.remove(webhookId);
      pendingDeliveries.remove(deliveryId);
    }
  }
}
