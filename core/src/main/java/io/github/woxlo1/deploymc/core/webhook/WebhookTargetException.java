package io.github.woxlo1.deploymc.core.webhook;

/** Fail-closed webhook target rejection with a catalogued code. */
public final class WebhookTargetException extends Exception {

  private static final long serialVersionUID = 1L;

  public static final String INVALID_TARGET = "webhooks.invalid-target";
  public static final String SSRF_BLOCKED = "webhooks.ssrf-blocked";

  private final String code;

  public WebhookTargetException(String code, String detail) {
    super(code + (detail == null || detail.isEmpty() ? "" : ": " + detail));
    this.code = code;
  }

  public String code() {
    return code;
  }
}
