package io.github.woxlo1.deploymc.core.webhook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.woxlo1.deploymc.core.audit.AuditJson;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WebhookEventTest {

  private static final String EVENT_ID = "evt_0123456789abcdefghijklmnop";
  private static final String DEPLOYMENT_ID = "dep-0123456789abcdef0123456789abcdef";
  private static final String SNAPSHOT_ID = "snap_0123456789abcdefghijklmnop";
  private static final String REVISION = "sha256:" + repeat("ab", 32);
  private static final String TIMESTAMP = "2026-12-12T00:00:00Z";
  private static final Instant INSTANT = Instant.parse(TIMESTAMP);

  @Test
  void everyEventTypeRoundTrips() {
    for (WebhookEventType type : WebhookEventType.values()) {
      WebhookEvent event = WebhookEvent.create(EVENT_ID, type, INSTANT, requiredPayload(type));
      WebhookEvent parsed = WebhookEvent.parse(event.toJsonBytes());
      assertEquals(type, parsed.type());
      assertEquals(EVENT_ID, parsed.id());
      assertEquals(INSTANT, parsed.occurredAt());
      assertEquals(event.payload(), parsed.payload());
      assertEquals(event.toJson(), parsed.toJson());
    }
  }

  @Test
  void optionalPayloadKeysAreAccepted() {
    Map<WebhookEventType, Map<String, String>> optional =
        new LinkedHashMap<WebhookEventType, Map<String, String>>();
    optional.put(WebhookEventType.DEPLOYMENT_STATE, payload("previousState", "APPLYING"));
    optional.put(
        WebhookEventType.FILE_CHANGED, payload("fileId", "file-1", "snapshotId", SNAPSHOT_ID));
    optional.put(WebhookEventType.SNAPSHOT_CREATED, payload("revision", REVISION));
    optional.put(WebhookEventType.SNAPSHOT_RESTORED, payload("revision", REVISION));
    optional.put(WebhookEventType.AUTH_DENIED, payload("permission", "files.read"));
    optional.put(WebhookEventType.SERVER_RESTARTING, payload("deploymentId", DEPLOYMENT_ID));
    for (Map.Entry<WebhookEventType, Map<String, String>> entry : optional.entrySet()) {
      Map<String, String> payload = requiredPayload(entry.getKey());
      payload.putAll(entry.getValue());
      WebhookEvent event = WebhookEvent.create(EVENT_ID, entry.getKey(), INSTANT, payload);
      assertEquals(event.payload(), WebhookEvent.parse(event.toJsonBytes()).payload());
    }
  }

  @Test
  void createRejectsInvalidIdentifiersAndTypes() {
    Map<String, String> payload = requiredPayload(WebhookEventType.DEPLOYMENT_STATE);
    assertThrows(
        IllegalArgumentException.class,
        () -> WebhookEvent.create(null, WebhookEventType.DEPLOYMENT_STATE, INSTANT, payload));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            WebhookEvent.create("evt_short", WebhookEventType.DEPLOYMENT_STATE, INSTANT, payload));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            WebhookEvent.create(
                "EVT_0123456789abcdefghijklmnop",
                WebhookEventType.DEPLOYMENT_STATE,
                INSTANT,
                payload));
    assertThrows(
        IllegalArgumentException.class,
        () -> WebhookEvent.create(EVENT_ID, null, INSTANT, payload));
    assertThrows(
        IllegalArgumentException.class,
        () -> WebhookEvent.create(EVENT_ID, WebhookEventType.DEPLOYMENT_STATE, null, payload));
    assertThrows(
        IllegalArgumentException.class,
        () -> WebhookEvent.create(EVENT_ID, WebhookEventType.DEPLOYMENT_STATE, INSTANT, null));
  }

  @Test
  void parseRejectsInvalidEnvelopeFields() {
    Map<String, Object> values =
        eventValues(
            WebhookEventType.DEPLOYMENT_STATE, requiredPayload(WebhookEventType.DEPLOYMENT_STATE));
    values.put("id", "dlv_0123456789abcdefghijklmnop");
    assertRejected(bytes(values));

    values =
        eventValues(
            WebhookEventType.DEPLOYMENT_STATE, requiredPayload(WebhookEventType.DEPLOYMENT_STATE));
    values.put("type", "deployment.created");
    assertRejected(bytes(values));

    values =
        eventValues(
            WebhookEventType.DEPLOYMENT_STATE, requiredPayload(WebhookEventType.DEPLOYMENT_STATE));
    values.put("occurredAt", "2026-12-12T00:00:00+00:00");
    assertRejected(bytes(values));

    values =
        eventValues(
            WebhookEventType.DEPLOYMENT_STATE, requiredPayload(WebhookEventType.DEPLOYMENT_STATE));
    values.put("occurredAt", "2026-12-12T00:00:00.000Z");
    assertRejected(bytes(values));

    values =
        eventValues(
            WebhookEventType.DEPLOYMENT_STATE, requiredPayload(WebhookEventType.DEPLOYMENT_STATE));
    values.put("occurredAt", "2026-12-12T00:00:00");
    assertRejected(bytes(values));

    values =
        eventValues(
            WebhookEventType.DEPLOYMENT_STATE, requiredPayload(WebhookEventType.DEPLOYMENT_STATE));
    values.put("occurredAt", Long.valueOf(1L));
    assertRejected(bytes(values));

    values =
        eventValues(
            WebhookEventType.DEPLOYMENT_STATE, requiredPayload(WebhookEventType.DEPLOYMENT_STATE));
    values.put("payload", "deployment.state");
    assertRejected(bytes(values));

    values =
        eventValues(
            WebhookEventType.DEPLOYMENT_STATE, requiredPayload(WebhookEventType.DEPLOYMENT_STATE));
    values.put("extra", "value");
    assertRejected(bytes(values));
  }

  @Test
  void parseRejectsInvalidPayloadKeysAndValues() {
    assertPayloadRejected(
        WebhookEventType.DEPLOYMENT_STATE, payload("path", "plugins/example.jar"));
    assertPayloadRejected(WebhookEventType.DEPLOYMENT_STATE, payload("token", "secret"));
    assertPayloadRejected(WebhookEventType.DEPLOYMENT_STATE, payload("State", "SUCCEEDED"));
    assertPayloadRejected(
        WebhookEventType.DEPLOYMENT_STATE,
        payload("state", "SUCCEEDED", "deploymentId", "dep-XYZ"));
    assertPayloadRejected(
        WebhookEventType.DEPLOYMENT_STATE,
        payload("state", "DEPLOYED", "deploymentId", DEPLOYMENT_ID));
    assertPayloadRejected(WebhookEventType.DEPLOYMENT_STATE, payload("state", "SUCCEEDED"));
    assertPayloadRejected(
        WebhookEventType.FILE_CHANGED, payload("change", "RENAMED", "revision", REVISION));
    assertPayloadRejected(
        WebhookEventType.FILE_CHANGED, payload("change", "MODIFIED", "revision", "sha256:abc"));
    assertPayloadRejected(
        WebhookEventType.FILE_CHANGED,
        payload("change", "MODIFIED", "revision", REVISION, "fileId", "a/b"));
    assertPayloadRejected(WebhookEventType.SNAPSHOT_CREATED, payload("snapshotId", "snap-UPPER"));
    assertPayloadRejected(WebhookEventType.AUTH_DENIED, payload("reason", "DEPLOYMENT"));
    assertPayloadRejected(WebhookEventType.SERVER_RESTARTING, payload("reason", "FORBIDDEN"));
    assertPayloadRejected(
        WebhookEventType.AUTH_DENIED, payload("reason", "FORBIDDEN", "permission", "Files.Read"));
  }

  @Test
  void payloadEntryLimitIsEnforced() {
    Map<String, String> payload = new LinkedHashMap<String, String>();
    for (int index = 0; index <= WebhookEvent.MAX_PAYLOAD_ENTRIES; index++) {
      payload.put("key" + index, "value");
    }
    assertThrows(
        IllegalArgumentException.class,
        () -> WebhookEvent.create(EVENT_ID, WebhookEventType.DEPLOYMENT_STATE, INSTANT, payload));
  }

  @Test
  void parseRejectsNonCanonicalInput() {
    String canonical =
        AuditJson.canonical(
            eventValues(
                WebhookEventType.DEPLOYMENT_STATE,
                requiredPayload(WebhookEventType.DEPLOYMENT_STATE)));
    assertThrows(
        IllegalArgumentException.class,
        () -> WebhookEvent.parse(canonical.replace(",", ", ").getBytes(StandardCharsets.UTF_8)));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            WebhookEvent.parse(
                canonical
                    .replaceFirst("\\{", "{\"id\":\"" + EVENT_ID + "\",")
                    .getBytes(StandardCharsets.UTF_8)));
    assertThrows(
        IllegalArgumentException.class,
        () -> WebhookEvent.parse((canonical + "x").getBytes(StandardCharsets.UTF_8)));
    assertThrows(
        IllegalArgumentException.class,
        () -> WebhookEvent.parse("[]".getBytes(StandardCharsets.UTF_8)));
    assertThrows(
        IllegalArgumentException.class,
        () -> WebhookEvent.parse(new byte[] {(byte) 0xc3, (byte) 0x28}));
  }

  @Test
  void parseRejectsOversizedInput() {
    byte[] oversized = new byte[WebhookEvent.MAX_SERIALIZED_BYTES + 1];
    java.util.Arrays.fill(oversized, (byte) ' ');
    assertRejected(oversized);

    String canonical =
        AuditJson.canonical(
            eventValues(
                WebhookEventType.DEPLOYMENT_STATE,
                requiredPayload(WebhookEventType.DEPLOYMENT_STATE)));
    StringBuilder padded = new StringBuilder(canonical);
    while (padded.length() <= WebhookEvent.MAX_SERIALIZED_BYTES) {
      padded.append(' ');
    }
    assertRejected(padded.toString().getBytes(StandardCharsets.UTF_8));
  }

  @Test
  void canonicalFormIsSortedAndDeterministic() {
    WebhookEvent event =
        WebhookEvent.create(
            EVENT_ID,
            WebhookEventType.DEPLOYMENT_STATE,
            INSTANT,
            requiredPayload(WebhookEventType.DEPLOYMENT_STATE));
    assertEquals(event.toJson(), event.toJson());
    assertEquals(
        "{\"id\":\""
            + EVENT_ID
            + "\",\"occurredAt\":\""
            + TIMESTAMP
            + "\",\"payload\":{\"deploymentId\":\""
            + DEPLOYMENT_ID
            + "\",\"state\":\"SUCCEEDED\"},\"type\":\"deployment.state\"}",
        event.toJson());
  }

  private static void assertPayloadRejected(WebhookEventType type, Map<String, String> payload) {
    assertRejected(bytes(eventValues(type, payload)));
  }

  private static void assertRejected(byte[] json) {
    assertThrows(IllegalArgumentException.class, () -> WebhookEvent.parse(json));
  }

  private static byte[] bytes(Map<String, Object> values) {
    return AuditJson.canonical(values).getBytes(StandardCharsets.UTF_8);
  }

  private static Map<String, Object> eventValues(
      WebhookEventType type, Map<String, String> payload) {
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    values.put("id", EVENT_ID);
    values.put("type", type.code());
    values.put("occurredAt", TIMESTAMP);
    values.put("payload", new LinkedHashMap<String, Object>(payload));
    return values;
  }

  private static Map<String, String> requiredPayload(WebhookEventType type) {
    switch (type) {
      case DEPLOYMENT_STATE:
        return payload("deploymentId", DEPLOYMENT_ID, "state", "SUCCEEDED");
      case FILE_CHANGED:
        return payload("change", "MODIFIED", "revision", REVISION);
      case SNAPSHOT_CREATED:
      case SNAPSHOT_RESTORED:
        return payload("snapshotId", SNAPSHOT_ID);
      case AUTH_DENIED:
        return payload("reason", "FORBIDDEN");
      case SERVER_RESTARTING:
        return payload("reason", "DEPLOYMENT");
      default:
        throw new AssertionError(type);
    }
  }

  private static Map<String, String> payload(String... pairs) {
    Map<String, String> payload = new LinkedHashMap<String, String>();
    for (int index = 0; index < pairs.length; index += 2) {
      payload.put(pairs[index], pairs[index + 1]);
    }
    return payload;
  }

  private static String repeat(String value, int count) {
    StringBuilder result = new StringBuilder(value.length() * count);
    for (int index = 0; index < count; index++) {
      result.append(value);
    }
    return result.toString();
  }
}
