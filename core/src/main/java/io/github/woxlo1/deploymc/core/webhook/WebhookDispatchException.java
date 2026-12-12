package io.github.woxlo1.deploymc.core.webhook;

/** Bounded failure to accept or persist a webhook delivery attempt. */
public final class WebhookDispatchException extends Exception {

  private static final long serialVersionUID = 1L;

  /** Stable categories used by localized delivery messages. */
  public enum Reason {
    BUSY,
    PENDING_LIMIT,
    DISABLED,
    RECORD,
    STORE
  }

  private final Reason reason;
  private final String detail;

  public WebhookDispatchException(Reason reason, String detail) {
    super(detail);
    this.reason = reason;
    this.detail = detail == null ? "" : detail;
  }

  public WebhookDispatchException(Reason reason, String detail, Throwable cause) {
    super(detail, cause);
    this.reason = reason;
    this.detail = detail == null ? "" : detail;
  }

  public Reason reason() {
    return reason;
  }

  public String detail() {
    return detail;
  }
}
