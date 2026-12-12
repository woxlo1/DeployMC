package io.github.woxlo1.deploymc.core.webhook;

/**
 * Host-supplied audit sink for webhook activity.
 *
 * <p>{@code core} never depends on the audit store, so the host receives a bounded callback and
 * writes the durable record itself. The action vocabulary is the reserved audit action set and the
 * outcome vocabulary matches the audit result field, so a host can map one callback directly onto
 * one audit record.
 */
public interface WebhookAudit {

  /** Reserved audit actions for webhooks. */
  enum Action {
    REGISTER("webhooks.register"),
    DELIVER("webhooks.deliver");

    private final String wire;

    Action(String wire) {
      this.wire = wire;
    }

    public String wire() {
      return wire;
    }
  }

  /** Audit result vocabulary shared with the audit log format. */
  enum Outcome {
    PENDING("pending"),
    SUCCESS("success"),
    FAILED("failed"),
    DENIED("denied");

    private final String wire;

    Outcome(String wire) {
      this.wire = wire;
    }

    public String wire() {
      return wire;
    }
  }

  /** Discards every callback. */
  WebhookAudit NONE =
      new WebhookAudit() {
        @Override
        public void record(Action action, String webhookId, String deliveryId, Outcome outcome) {
          // Intentionally empty: auditing is opt-in.
        }
      };

  /**
   * Records one webhook audit event.
   *
   * @param action reserved audit action
   * @param webhookId bounded webhook id, or {@code null} when it is unknown
   * @param deliveryId bounded delivery id, or {@code null} when it is unknown
   * @param outcome audit result
   */
  void record(Action action, String webhookId, String deliveryId, Outcome outcome);
}
