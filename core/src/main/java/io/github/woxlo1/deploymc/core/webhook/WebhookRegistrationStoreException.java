package io.github.woxlo1.deploymc.core.webhook;

/** Failure to load or write the host-controlled webhook registration directory. */
public final class WebhookRegistrationStoreException extends Exception {

  private static final long serialVersionUID = 1L;

  /** Stable categories used by localized startup and command messages. */
  public enum Reason {
    DIRECTORY,
    RECORD,
    IO
  }

  private final Reason reason;
  private final String detail;

  public WebhookRegistrationStoreException(Reason reason, String detail) {
    super(detail);
    this.reason = reason;
    this.detail = detail == null ? "" : detail;
  }

  public WebhookRegistrationStoreException(Reason reason, String detail, Throwable cause) {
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
