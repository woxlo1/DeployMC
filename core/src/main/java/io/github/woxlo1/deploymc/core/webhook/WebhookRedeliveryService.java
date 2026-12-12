package io.github.woxlo1.deploymc.core.webhook;

import java.time.Clock;
import java.util.Objects;
import java.util.Optional;

/**
 * Creates at most one redelivery for a stored webhook delivery.
 *
 * <p>A redelivery is a brand-new {@link WebhookDelivery} linked to the original through {@link
 * WebhookDelivery#redeliveryOf()}; the original record is never reset, replaced, or deleted. The
 * link lives on the delivery record instead of in a separate link store so the single bounded
 * delivery directory stays the only source of truth and the store's atomic write and byte-compare
 * checks cover the link too.
 *
 * <p>The chain is bounded to one hop. A delivered original is never re-sent, a record that is
 * itself a redelivery is refused, and an original that already has a redelivery is refused. A
 * failed or dead-letter redelivery is retried through {@link WebhookDispatcher} on its own id, not
 * by creating another link.
 */
public final class WebhookRedeliveryService {

  private final WebhookDeliveryStore store;
  private final WebhookDispatcher dispatcher;
  private final WebhookAudit audit;

  /** Default service: default retry policy, private targets blocked, no audit sink. */
  public WebhookRedeliveryService(WebhookSender sender, WebhookDeliveryStore store, Clock clock) {
    this(sender, store, clock, new WebhookRetryPolicy(), false, WebhookAudit.NONE);
  }

  /** Default service with an audit sink. */
  public WebhookRedeliveryService(
      WebhookSender sender, WebhookDeliveryStore store, Clock clock, WebhookAudit audit) {
    this(sender, store, clock, new WebhookRetryPolicy(), false, audit);
  }

  /** Fully specified service. */
  public WebhookRedeliveryService(
      WebhookSender sender,
      WebhookDeliveryStore store,
      Clock clock,
      WebhookRetryPolicy retryPolicy,
      boolean allowPrivateTargets,
      WebhookAudit audit) {
    this.store = Objects.requireNonNull(store, "store");
    this.audit = Objects.requireNonNull(audit, "audit");
    this.dispatcher =
        new WebhookDispatcher(
            sender,
            store,
            clock,
            retryPolicy,
            allowPrivateTargets,
            WebhookDispatcher.DEFAULT_MAX_PENDING_DELIVERIES);
  }

  /**
   * Re-delivers one stored delivery under a fresh id and reports a closed outcome.
   *
   * <p>The registration and event must match the original record's webhook and event. A refusal
   * writes one {@code webhooks.deliver} audit callback with outcome {@code denied}; an attempt
   * writes {@code pending} before the send and then {@code success} or {@code failed}.
   *
   * @throws WebhookDispatchException when the attempt cannot be admitted or persisted
   */
  public WebhookRedeliveryResult redeliver(
      String originalDeliveryId,
      WebhookRegistration registration,
      WebhookEvent event,
      String redeliveryId)
      throws WebhookDispatchException {
    Objects.requireNonNull(registration, "registration");
    Objects.requireNonNull(event, "event");
    requireDeliveryId(originalDeliveryId, "original delivery id");
    requireDeliveryId(redeliveryId, "redelivery id");
    if (originalDeliveryId.equals(redeliveryId)) {
      throw new IllegalArgumentException("redelivery id must differ from the original");
    }

    Optional<WebhookDelivery> found = store.find(originalDeliveryId);
    if (!found.isPresent()) {
      return WebhookRedeliveryResult.refused(WebhookRedeliveryOutcome.NOT_FOUND);
    }
    WebhookDelivery original = found.get();
    if (!original.webhookId().equals(registration.id()) || !original.eventId().equals(event.id())) {
      throw new IllegalArgumentException(
          "registration or event does not match the original delivery");
    }
    if (original.state() == WebhookDelivery.State.DELIVERED) {
      return refuse(original, WebhookRedeliveryOutcome.REFUSED_DELIVERED);
    }
    if (original.redeliveryOf() != null) {
      return refuse(original, WebhookRedeliveryOutcome.REFUSED_CHAIN);
    }
    for (WebhookDelivery delivery : store.list()) {
      if (original.id().equals(delivery.redeliveryOf())) {
        return refuse(original, WebhookRedeliveryOutcome.REFUSED_DUPLICATE);
      }
    }

    audit.record(
        WebhookAudit.Action.DELIVER, registration.id(), redeliveryId, WebhookAudit.Outcome.PENDING);
    WebhookDelivery redelivery;
    try {
      redelivery = dispatcher.dispatch(registration, event, redeliveryId, original.id());
    } catch (WebhookDispatchException failure) {
      audit.record(
          WebhookAudit.Action.DELIVER,
          registration.id(),
          redeliveryId,
          WebhookAudit.Outcome.FAILED);
      throw failure;
    }
    audit.record(
        WebhookAudit.Action.DELIVER,
        registration.id(),
        redeliveryId,
        redelivery.state() == WebhookDelivery.State.DELIVERED
            ? WebhookAudit.Outcome.SUCCESS
            : WebhookAudit.Outcome.FAILED);
    return WebhookRedeliveryResult.redelivered(redelivery);
  }

  private WebhookRedeliveryResult refuse(
      WebhookDelivery original, WebhookRedeliveryOutcome outcome) {
    audit.record(
        WebhookAudit.Action.DELIVER,
        original.webhookId(),
        original.id(),
        WebhookAudit.Outcome.DENIED);
    return WebhookRedeliveryResult.refused(outcome);
  }

  private static void requireDeliveryId(String id, String name) {
    if (id == null || !WebhookJson.DELIVERY_ID.matcher(id).matches()) {
      throw new IllegalArgumentException("invalid " + name);
    }
  }
}
