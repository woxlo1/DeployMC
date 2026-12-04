package io.github.woxlo1.deploymc.core.verification;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;

/** Localized verification diagnostics; stable keys remain machine-readable. */
public final class VerificationMessages {
  private static final String BUNDLE_NAME =
      "io.github.woxlo1.deploymc.core.verification.verification-messages";
  private static final ResourceBundle.Control CONTROL =
      ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES);

  private VerificationMessages() {}

  public static String format(Locale locale, String key, Object... parameters) {
    if (key == null || key.trim().isEmpty()) {
      throw new IllegalArgumentException("verification.message-key");
    }
    ResourceBundle bundle = bundle(locale);
    String pattern;
    try {
      pattern = bundle.getString(key);
    } catch (java.util.MissingResourceException missing) {
      pattern = bundle(Locale.ROOT).getString(key);
    }
    return new MessageFormat(pattern, Locale.ROOT).format(parameters);
  }

  private static ResourceBundle bundle(Locale locale) {
    Locale effective = locale == null ? Locale.ROOT : locale;
    return ResourceBundle.getBundle(
        BUNDLE_NAME, effective, VerificationMessages.class.getClassLoader(), CONTROL);
  }
}
