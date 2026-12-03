package io.github.woxlo1.deploymc.core.restart;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;

/** Localized restart messages. Legacy Minecraft chat colors live in catalogs, never in Java. */
public final class RestartMessages {

  private static final String BUNDLE_NAME =
      "io.github.woxlo1.deploymc.core.restart.restart-messages";
  private static final ResourceBundle.Control CONTROL =
      ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES);

  private RestartMessages() {}

  public static String format(Locale locale, String key, Object... parameters) {
    if (key == null || key.isEmpty()) {
      throw new IllegalArgumentException("message key");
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
        BUNDLE_NAME, effective, RestartMessages.class.getClassLoader(), CONTROL);
  }
}
