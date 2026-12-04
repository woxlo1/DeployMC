package io.github.woxlo1.deploymc.core.verification;

import java.util.Locale;

/** Fail-closed verification declaration/configuration error with a stable key. */
public final class VerificationException extends IllegalArgumentException {
  private static final long serialVersionUID = 1L;

  private final String messageKey;

  public VerificationException(String messageKey) {
    super(messageKey);
    this.messageKey = requireKey(messageKey);
  }

  public VerificationException(String messageKey, Throwable cause) {
    super(messageKey, cause);
    this.messageKey = requireKey(messageKey);
  }

  public String messageKey() {
    return messageKey;
  }

  public String localizedMessage(Locale locale) {
    return VerificationMessages.format(locale, messageKey);
  }

  private static String requireKey(String key) {
    if (key == null || key.trim().isEmpty()) {
      throw new IllegalArgumentException("verification.message-key");
    }
    return key;
  }
}
