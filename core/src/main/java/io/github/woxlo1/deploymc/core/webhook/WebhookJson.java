package io.github.woxlo1.deploymc.core.webhook;

import io.github.woxlo1.deploymc.core.audit.AuditJson;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.regex.Pattern;

/** Shared strict JSON helpers for the bounded webhook models. */
final class WebhookJson {

  static final Pattern EVENT_ID = Pattern.compile("evt_[0-9a-z]{26}");
  static final Pattern DELIVERY_ID = Pattern.compile("dlv_[0-9a-z]{26}");
  static final Pattern WEBHOOK_ID = Pattern.compile("whk_[0-9a-z]{26}");
  static final Pattern REGISTRATION_ID = Pattern.compile("wh_[0-9a-z]{26}");

  private WebhookJson() {}

  /** Strict UTF-8 decode with an explicit byte limit checked before any parsing. */
  static String decode(byte[] bytes, int maxBytes) {
    if (bytes == null) {
      throw new IllegalArgumentException("webhook json is null");
    }
    if (bytes.length > maxBytes) {
      throw new IllegalArgumentException("webhook json exceeds the size limit");
    }
    try {
      return StandardCharsets.UTF_8
          .newDecoder()
          .onMalformedInput(CodingErrorAction.REPORT)
          .onUnmappableCharacter(CodingErrorAction.REPORT)
          .decode(ByteBuffer.wrap(bytes))
          .toString();
    } catch (CharacterCodingException invalid) {
      throw new IllegalArgumentException("webhook json is not valid UTF-8", invalid);
    }
  }

  /** Rejects any input that is not already in canonical form, including key reordering. */
  static void requireCanonical(String source, Map<String, Object> values) {
    if (!source.equals(AuditJson.canonical(values))) {
      throw new IllegalArgumentException("webhook json is not canonical");
    }
  }

  static String requireString(Object value, String field, int minimum, int maximum) {
    if (!(value instanceof String)) {
      throw invalid(field);
    }
    String text = (String) value;
    if (text.length() < minimum || text.length() > maximum) {
      throw invalid(field);
    }
    for (int index = 0; index < text.length(); index++) {
      char character = text.charAt(index);
      if (character < 0x20 || character == 0x7f) {
        throw invalid(field);
      }
    }
    return text;
  }

  static String requireId(Object value, Pattern pattern, String field) {
    String text = requireString(value, field, 1, 64);
    if (!pattern.matcher(text).matches()) {
      throw invalid(field);
    }
    return text;
  }

  /** Requires a canonical UTC instant such as {@code 2026-12-12T00:00:00Z}. */
  static Instant requireTimestamp(Object value, String field) {
    String text = requireString(value, field, 20, 30);
    if (!text.endsWith("Z")) {
      throw invalid(field);
    }
    Instant instant;
    try {
      instant = Instant.parse(text);
    } catch (DateTimeParseException failure) {
      throw invalid(field);
    }
    if (!instant.toString().equals(text)) {
      throw invalid(field);
    }
    return instant;
  }

  static int requireInt(Object value, String field, int minimum, int maximum) {
    if (!(value instanceof Long)) {
      throw invalid(field);
    }
    long number = ((Long) value).longValue();
    if (number < minimum || number > maximum) {
      throw invalid(field);
    }
    return (int) number;
  }

  static void requireSize(String json, int maxBytes) {
    if (json.getBytes(StandardCharsets.UTF_8).length > maxBytes) {
      throw new IllegalArgumentException("webhook json exceeds the size limit");
    }
  }

  static IllegalArgumentException invalid(String field) {
    return new IllegalArgumentException("invalid webhook field: " + field);
  }
}
