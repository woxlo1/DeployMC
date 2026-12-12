package io.github.woxlo1.deploymc.core.webhook;

import java.util.Optional;

/** Immutable result of one redelivery request. */
public final class WebhookRedeliveryResult {

  private final WebhookRedeliveryOutcome outcome;
  private final WebhookDelivery delivery;

  private WebhookRedeliveryResult(WebhookRedeliveryOutcome outcome, WebhookDelivery delivery) {
    this.outcome = outcome;
    this.delivery = delivery;
  }

  static WebhookRedeliveryResult refused(WebhookRedeliveryOutcome outcome) {
    return new WebhookRedeliveryResult(outcome, null);
  }

  static WebhookRedeliveryResult redelivered(WebhookDelivery delivery) {
    return new WebhookRedeliveryResult(WebhookRedeliveryOutcome.REDELIVERED, delivery);
  }

  public WebhookRedeliveryOutcome outcome() {
    return outcome;
  }

  /** The new delivery record, present only for {@link WebhookRedeliveryOutcome#REDELIVERED}. */
  public Optional<WebhookDelivery> delivery() {
    return Optional.ofNullable(delivery);
  }
}
