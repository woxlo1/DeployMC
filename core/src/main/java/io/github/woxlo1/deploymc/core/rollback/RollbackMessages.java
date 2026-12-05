package io.github.woxlo1.deploymc.core.rollback;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;

/** Localized rollback/safe-state/boot-loop/recovery messages; no secrets/raw output. */
public final class RollbackMessages {

  private static final String BUNDLE_NAME =
      "io.github.woxlo1.deploymc.core.rollback.rollback-messages";
  private static final ResourceBundle.Control CONTROL =
      ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES);

  private RollbackMessages() {}

  public static String format(Locale locale, String key, Object... parameters) {
    if (key == null || key.isEmpty()) {
      throw new IllegalArgumentException("message key");
    }
    ResourceBundle bundle = bundle(locale == null ? Locale.ROOT : locale);
    String pattern;
    try {
      pattern = bundle.getString(key);
    } catch (java.util.MissingResourceException missing) {
      pattern = bundle(Locale.ROOT).getString(key);
    }
    return new MessageFormat(pattern, Locale.ROOT).format(parameters);
  }

  private static ResourceBundle bundle(Locale locale) {
    return ResourceBundle.getBundle(
        BUNDLE_NAME, locale, RollbackMessages.class.getClassLoader(), CONTROL);
  }
}
