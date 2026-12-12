package io.github.woxlo1.deploymc.core.webhook;

import io.github.woxlo1.deploymc.core.audit.AuditJson;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable webhook registration.
 *
 * <p>The target URL is validated by {@link WebhookTarget} and the subscribed event types are a
 * closed subset of {@link WebhookEventType}. The 32-byte signing secret is part of the persisted
 * record but is deliberately absent from {@link #toString()}, {@link #equals(Object)}, {@link
 * #hashCode()}, and {@link #toJson()}; only {@link #signingSecret()} inside this package exposes it
 * for signing. {@link #parse(byte[])} accepts only the canonical persisted form written by {@link
 * #toPersistedJson()}.
 */
public final class WebhookRegistration {

  /** Maximum serialized registration size. */
  public static final int MAX_SERIALIZED_BYTES = 8 * 1024;

  /** Required signing secret length, shared with {@link WebhookSignature}. */
  public static final int SECRET_BYTES = WebhookSignature.MIN_SECRET_BYTES;

  private static final Set<String> PERSISTED_KEYS =
      Collections.unmodifiableSet(
          new HashSet<String>(
              Arrays.asList(
                  "id", "target", "events", "enabled", "createdAt", "updatedAt", "secret")));

  private final String id;
  private final WebhookTarget target;
  private final Set<WebhookEventType> events;
  private final boolean enabled;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final byte[] secret;

  private WebhookRegistration(
      String id,
      WebhookTarget target,
      Set<WebhookEventType> events,
      boolean enabled,
      Instant createdAt,
      Instant updatedAt,
      byte[] secret) {
    this.id = id;
    this.target = target;
    this.events = events;
    this.enabled = enabled;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.secret = secret;
  }

  /** Creates a validated registration. */
  public static WebhookRegistration create(
      String id,
      String targetUrl,
      Set<WebhookEventType> events,
      boolean enabled,
      Instant createdAt,
      Instant updatedAt,
      byte[] secret) {
    if (id == null || !WebhookJson.REGISTRATION_ID.matcher(id).matches()) {
      throw WebhookJson.invalid("id");
    }
    if (targetUrl == null) {
      throw WebhookJson.invalid("target");
    }
    WebhookTarget target;
    try {
      target = WebhookTarget.parse(targetUrl);
    } catch (WebhookTargetException rejected) {
      throw WebhookJson.invalid("target");
    }
    Set<WebhookEventType> subscribed = validateEvents(events);
    if (createdAt == null || updatedAt == null || updatedAt.isBefore(createdAt)) {
      throw WebhookJson.invalid("timestamp");
    }
    return new WebhookRegistration(
        id, target, subscribed, enabled, createdAt, updatedAt, validateSecret(secret));
  }

  /** Generates a fresh 32-byte signing secret. */
  public static byte[] generateSecret() {
    byte[] secret = new byte[SECRET_BYTES];
    new SecureRandom().nextBytes(secret);
    return secret;
  }

  /**
   * Parses the canonical persisted record, rejecting unknown keys, out-of-bounds values, invalid
   * URLs, and any input that is not byte-identical to {@link #toPersistedJson()}.
   */
  public static WebhookRegistration parse(byte[] json) {
    String source = WebhookJson.decode(json, MAX_SERIALIZED_BYTES);
    Map<String, Object> values = AuditJson.parseObject(source);
    if (!PERSISTED_KEYS.equals(values.keySet())) {
      throw WebhookJson.invalid("keys");
    }
    String id = WebhookJson.requireId(values.get("id"), WebhookJson.REGISTRATION_ID, "id");
    String targetUrl =
        WebhookJson.requireString(values.get("target"), "target", 1, WebhookTarget.MAX_URL_LENGTH);
    Set<WebhookEventType> events = parseEvents(values.get("events"));
    Object rawEnabled = values.get("enabled");
    if (!(rawEnabled instanceof Boolean)) {
      throw WebhookJson.invalid("enabled");
    }
    Instant createdAt = WebhookJson.requireTimestamp(values.get("createdAt"), "createdAt");
    Instant updatedAt = WebhookJson.requireTimestamp(values.get("updatedAt"), "updatedAt");
    byte[] secret = decodeSecret(values.get("secret"));
    WebhookRegistration registration =
        create(
            id,
            targetUrl,
            events,
            ((Boolean) rawEnabled).booleanValue(),
            createdAt,
            updatedAt,
            secret);
    WebhookJson.requireCanonical(source, values);
    if (!source.equals(registration.toPersistedJson())) {
      throw WebhookJson.invalid("canonical");
    }
    return registration;
  }

  public String id() {
    return id;
  }

  public WebhookTarget target() {
    return target;
  }

  public String targetUrl() {
    return target.uri().toString();
  }

  public Set<WebhookEventType> events() {
    return events;
  }

  public boolean enabled() {
    return enabled;
  }

  public Instant createdAt() {
    return createdAt;
  }

  public Instant updatedAt() {
    return updatedAt;
  }

  /** Host-only secret accessor for signing. Returns a copy; never expose this through REST. */
  byte[] signingSecret() {
    return secret.clone();
  }

  /** Serializes the API-visible view. The signing secret is never included. */
  public String toJson() {
    String json = AuditJson.canonical(publicValues());
    WebhookJson.requireSize(json, MAX_SERIALIZED_BYTES);
    return json;
  }

  public byte[] toJsonBytes() {
    return toJson().getBytes(StandardCharsets.UTF_8);
  }

  /** Serializes the persisted record, which includes the signing secret. */
  String toPersistedJson() {
    Map<String, Object> values = publicValues();
    values.put("secret", hex(secret));
    String json = AuditJson.canonical(values);
    WebhookJson.requireSize(json, MAX_SERIALIZED_BYTES);
    return json;
  }

  @Override
  public String toString() {
    return "WebhookRegistration{id='"
        + id
        + "', target='"
        + targetUrl()
        + "', events="
        + eventCodes()
        + ", enabled="
        + enabled
        + ", createdAt="
        + createdAt
        + ", updatedAt="
        + updatedAt
        + "}";
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof WebhookRegistration)) {
      return false;
    }
    WebhookRegistration that = (WebhookRegistration) other;
    return enabled == that.enabled
        && id.equals(that.id)
        && targetUrl().equals(that.targetUrl())
        && events.equals(that.events)
        && createdAt.equals(that.createdAt)
        && updatedAt.equals(that.updatedAt);
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, targetUrl(), events, Boolean.valueOf(enabled), createdAt, updatedAt);
  }

  private Map<String, Object> publicValues() {
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    values.put("id", id);
    values.put("target", targetUrl());
    values.put("events", eventCodes());
    values.put("enabled", Boolean.valueOf(enabled));
    values.put("createdAt", createdAt.toString());
    values.put("updatedAt", updatedAt.toString());
    return values;
  }

  private List<String> eventCodes() {
    List<String> codes = new ArrayList<String>(events.size());
    for (WebhookEventType type : events) {
      codes.add(type.code());
    }
    return codes;
  }

  private static Set<WebhookEventType> validateEvents(Set<WebhookEventType> events) {
    if (events == null || events.isEmpty() || events.size() > WebhookEventType.values().length) {
      throw WebhookJson.invalid("events");
    }
    Set<WebhookEventType> normalized = new LinkedHashSet<WebhookEventType>();
    for (WebhookEventType type : events) {
      if (type == null) {
        throw WebhookJson.invalid("events");
      }
    }
    for (WebhookEventType type : WebhookEventType.values()) {
      if (events.contains(type)) {
        normalized.add(type);
      }
    }
    return Collections.unmodifiableSet(normalized);
  }

  private static Set<WebhookEventType> parseEvents(Object value) {
    if (!(value instanceof List)) {
      throw WebhookJson.invalid("events");
    }
    List<?> items = (List<?>) value;
    if (items.isEmpty() || items.size() > WebhookEventType.values().length) {
      throw WebhookJson.invalid("events");
    }
    Set<WebhookEventType> events = new LinkedHashSet<WebhookEventType>();
    for (Object item : items) {
      String code = WebhookJson.requireString(item, "events", 1, 32);
      WebhookEventType type;
      try {
        type = WebhookEventType.fromCode(code);
      } catch (IllegalArgumentException unknown) {
        throw WebhookJson.invalid("events");
      }
      if (!events.add(type)) {
        throw WebhookJson.invalid("events");
      }
    }
    List<String> codes = new ArrayList<String>();
    for (WebhookEventType type : events) {
      codes.add(type.code());
    }
    List<String> normalized = new ArrayList<String>();
    for (WebhookEventType type : validateEvents(events)) {
      normalized.add(type.code());
    }
    if (!codes.equals(normalized)) {
      throw WebhookJson.invalid("events");
    }
    return events;
  }

  private static byte[] validateSecret(byte[] secret) {
    if (secret == null || secret.length != SECRET_BYTES) {
      throw WebhookJson.invalid("secret");
    }
    return secret.clone();
  }

  private static byte[] decodeSecret(Object value) {
    if (!(value instanceof String)) {
      throw WebhookJson.invalid("secret");
    }
    String text = (String) value;
    if (text.length() != SECRET_BYTES * 2) {
      throw WebhookJson.invalid("secret");
    }
    byte[] secret = new byte[SECRET_BYTES];
    for (int index = 0; index < secret.length; index++) {
      char highChar = text.charAt(index * 2);
      char lowChar = text.charAt(index * 2 + 1);
      int high = lowercaseHex(highChar);
      int low = lowercaseHex(lowChar);
      if (high < 0 || low < 0) {
        throw WebhookJson.invalid("secret");
      }
      secret[index] = (byte) ((high << 4) | low);
    }
    return secret;
  }

  private static int lowercaseHex(char character) {
    if (character >= '0' && character <= '9') {
      return character - '0';
    }
    if (character >= 'a' && character <= 'f') {
      return character - 'a' + 10;
    }
    return -1;
  }

  private static String hex(byte[] bytes) {
    StringBuilder result = new StringBuilder(bytes.length * 2);
    for (byte value : bytes) {
      result.append(Character.forDigit((value >> 4) & 0xf, 16));
      result.append(Character.forDigit(value & 0xf, 16));
    }
    return result.toString();
  }
}
