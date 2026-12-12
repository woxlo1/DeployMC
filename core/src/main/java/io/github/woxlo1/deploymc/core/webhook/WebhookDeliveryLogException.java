package io.github.woxlo1.deploymc.core.webhook;

/** Fail-closed webhook delivery log failure with a catalogued problem code. */
public final class WebhookDeliveryLogException extends Exception {

  private static final long serialVersionUID = 1L;

  /** Stable problem codes. Each maps to a catalogued REST code. */
  public enum Code {
    INVALID_CURSOR("request.invalid-cursor");

    private final String problemCode;

    Code(String problemCode) {
      this.problemCode = problemCode;
    }

    public String problemCode() {
      return problemCode;
    }
  }

  private final Code code;

  public WebhookDeliveryLogException(Code code, String message) {
    super(message);
    this.code = code;
  }

  public Code code() {
    return code;
  }

  public String problemCode() {
    return code.problemCode();
  }

  public static WebhookDeliveryLogException invalidCursor(String message) {
    return new WebhookDeliveryLogException(Code.INVALID_CURSOR, message);
  }
}
