package io.github.woxlo1.deploymc.core.webhook;

/** Closed outcome of one redelivery request. */
public enum WebhookRedeliveryOutcome {
  /** A new delivery record was created and attempted. */
  REDELIVERED,
  /** The original delivery id is unknown. */
  NOT_FOUND,
  /** The original was already delivered, so it is never sent again. */
  REFUSED_DELIVERED,
  /** The original already has a redelivery in its chain. */
  REFUSED_DUPLICATE,
  /** The requested record is itself a redelivery, so chains cannot grow. */
  REFUSED_CHAIN
}
