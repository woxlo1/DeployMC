package io.github.woxlo1.deploymc.core.webhook;

import io.github.woxlo1.deploymc.core.audit.AuditJson;
import io.github.woxlo1.deploymc.core.deploy.DeploymentState;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Immutable, bounded webhook event.
 *
 * <p>The payload is restricted to opaque references, ids, hashes, and closed enums. It never
 * carries file contents, tokens, identity secrets, or host paths. The canonical JSON form is
 * produced by {@link AuditJson} and {@link #parse(byte[])} rejects any non-canonical or oversized
 * input instead of normalizing it.
 */
public final class WebhookEvent {

  /** Maximum serialized event size, matching the 256 KiB webhook payload cap. */
  public static final int MAX_SERIALIZED_BYTES = 256 * 1024;

  /** Maximum number of payload entries. */
  public static final int MAX_PAYLOAD_ENTRIES = 16;

  private static final Set<String> KEYS =
      Collections.unmodifiableSet(
          new HashSet<String>(Arrays.asList("id", "type", "occurredAt", "payload")));
  private static final Pattern PAYLOAD_KEY = Pattern.compile("[a-z][a-zA-Z0-9]{0,31}");
  private static final Pattern TOKEN = Pattern.compile("[A-Za-z0-9._-]{1,128}");
  private static final Pattern DEPLOYMENT_ID = Pattern.compile("dep-[0-9a-f]{32}");
  private static final Pattern SNAPSHOT_ID = Pattern.compile("snap_[0-9a-z]{26}");
  private static final Pattern REVISION = Pattern.compile("sha256:[0-9a-f]{64}");
  private static final Pattern PERMISSION = Pattern.compile("[a-z][a-z0-9]*(\\.[a-z][a-z0-9-]*)+");

  private static final Set<String> FILE_CHANGES =
      Collections.unmodifiableSet(
          new LinkedHashSet<String>(Arrays.asList("CREATED", "MODIFIED", "DELETED", "MOVED")));
  private static final Set<String> AUTH_DENIAL_REASONS =
      Collections.unmodifiableSet(
          new LinkedHashSet<String>(
              Arrays.asList(
                  "UNAUTHENTICATED",
                  "FORBIDDEN",
                  "RATE_LIMITED",
                  "TOKEN_EXPIRED",
                  "TOKEN_REVOKED")));
  private static final Set<String> RESTART_REASONS =
      Collections.unmodifiableSet(
          new LinkedHashSet<String>(Arrays.asList("DEPLOYMENT", "MANUAL", "ROLLBACK")));

  private final String id;
  private final WebhookEventType type;
  private final Instant occurredAt;
  private final Map<String, String> payload;

  private WebhookEvent(
      String id, WebhookEventType type, Instant occurredAt, Map<String, String> payload) {
    this.id = id;
    this.type = type;
    this.occurredAt = occurredAt;
    this.payload = payload;
  }

  /** Creates a validated event. */
  public static WebhookEvent create(
      String id, WebhookEventType type, Instant occurredAt, Map<String, String> payload) {
    if (id == null || !WebhookJson.EVENT_ID.matcher(id).matches()) {
      throw WebhookJson.invalid("id");
    }
    if (type == null) {
      throw WebhookJson.invalid("type");
    }
    if (occurredAt == null) {
      throw WebhookJson.invalid("occurredAt");
    }
    return new WebhookEvent(id, type, occurredAt, validatePayload(type, payload));
  }

  /**
   * Parses canonical JSON, rejecting unknown keys, out-of-bounds values, and non-canonical input.
   */
  public static WebhookEvent parse(byte[] json) {
    String source = WebhookJson.decode(json, MAX_SERIALIZED_BYTES);
    Map<String, Object> values = AuditJson.parseObject(source);
    if (!KEYS.equals(values.keySet())) {
      throw WebhookJson.invalid("keys");
    }
    String id = WebhookJson.requireId(values.get("id"), WebhookJson.EVENT_ID, "id");
    String typeCode = WebhookJson.requireString(values.get("type"), "type", 1, 32);
    WebhookEventType type = WebhookEventType.fromCode(typeCode);
    Instant occurredAt = WebhookJson.requireTimestamp(values.get("occurredAt"), "occurredAt");
    Object rawPayload = values.get("payload");
    if (!(rawPayload instanceof Map)) {
      throw WebhookJson.invalid("payload");
    }
    Map<?, ?> entries = (Map<?, ?>) rawPayload;
    if (entries.size() > MAX_PAYLOAD_ENTRIES) {
      throw WebhookJson.invalid("payload");
    }
    Map<String, String> payload = new LinkedHashMap<String, String>();
    for (Map.Entry<?, ?> entry : entries.entrySet()) {
      if (!(entry.getKey() instanceof String) || !(entry.getValue() instanceof String)) {
        throw WebhookJson.invalid("payload");
      }
      payload.put((String) entry.getKey(), (String) entry.getValue());
    }
    Map<String, String> validated = validatePayload(type, payload);
    WebhookJson.requireCanonical(source, values);
    return new WebhookEvent(id, type, occurredAt, validated);
  }

  public String id() {
    return id;
  }

  public WebhookEventType type() {
    return type;
  }

  public Instant occurredAt() {
    return occurredAt;
  }

  public Map<String, String> payload() {
    return payload;
  }

  /** Serializes this event to canonical JSON. */
  public String toJson() {
    String json = AuditJson.canonical(toJsonMap());
    WebhookJson.requireSize(json, MAX_SERIALIZED_BYTES);
    return json;
  }

  Map<String, Object> toJsonMap() {
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    values.put("id", id);
    values.put("type", type.code());
    values.put("occurredAt", occurredAt.toString());
    values.put("payload", payload);
    return values;
  }

  public byte[] toJsonBytes() {
    return toJson().getBytes(StandardCharsets.UTF_8);
  }

  private static Map<String, String> validatePayload(
      WebhookEventType type, Map<String, String> payload) {
    if (payload == null || payload.size() > MAX_PAYLOAD_ENTRIES) {
      throw WebhookJson.invalid("payload");
    }
    Map<String, String> validated = new LinkedHashMap<String, String>();
    for (Map.Entry<String, String> entry : payload.entrySet()) {
      String key = entry.getKey();
      String value = entry.getValue();
      if (key == null || !PAYLOAD_KEY.matcher(key).matches() || !type.allowsKey(key)) {
        throw WebhookJson.invalid("payload key");
      }
      validateValue(type, key, value);
      validated.put(key, value);
    }
    for (String required : type.requiredKeys()) {
      if (!validated.containsKey(required)) {
        throw WebhookJson.invalid("payload");
      }
    }
    return Collections.unmodifiableMap(validated);
  }

  private static void validateValue(WebhookEventType type, String key, String value) {
    if (value == null) {
      throw WebhookJson.invalid(key);
    }
    switch (key) {
      case "deploymentId":
        require(DEPLOYMENT_ID, value, key);
        break;
      case "snapshotId":
        require(SNAPSHOT_ID, value, key);
        break;
      case "revision":
        require(REVISION, value, key);
        break;
      case "fileId":
        require(TOKEN, value, key);
        break;
      case "permission":
        require(PERMISSION, value, key);
        break;
      case "state":
      case "previousState":
        requireDeploymentState(value, key);
        break;
      case "change":
        requireOneOf(FILE_CHANGES, value, key);
        break;
      case "reason":
        requireOneOf(
            type == WebhookEventType.AUTH_DENIED ? AUTH_DENIAL_REASONS : RESTART_REASONS,
            value,
            key);
        break;
      default:
        throw WebhookJson.invalid(key);
    }
  }

  private static void require(Pattern pattern, String value, String field) {
    if (!pattern.matcher(value).matches()) {
      throw WebhookJson.invalid(field);
    }
  }

  private static void requireDeploymentState(String value, String field) {
    for (DeploymentState state : DeploymentState.values()) {
      if (state.name().equals(value)) {
        return;
      }
    }
    throw WebhookJson.invalid(field);
  }

  private static void requireOneOf(Set<String> allowed, String value, String field) {
    if (!allowed.contains(value)) {
      throw WebhookJson.invalid(field);
    }
  }
}
