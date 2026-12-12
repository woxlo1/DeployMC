package io.github.woxlo1.deploymc.core.webhook;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.audit.AuditJson;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WebhookRegistrationTest {

  private static final String ID = "wh_0123456789abcdefghijklmnop";
  private static final String TARGET = "https://hooks.example.com/deploy";
  private static final Instant CREATED = Instant.parse("2026-12-12T00:00:00Z");
  private static final Instant UPDATED = Instant.parse("2026-12-12T01:00:00Z");
  private static final byte[] SECRET =
      "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.US_ASCII);
  private static final byte[] OTHER_SECRET =
      "fedcba9876543210fedcba9876543210".getBytes(StandardCharsets.US_ASCII);
  private static final EnumSet<WebhookEventType> EVENTS =
      EnumSet.of(WebhookEventType.DEPLOYMENT_STATE, WebhookEventType.SNAPSHOT_CREATED);

  @Test
  void createsAndExposesBoundedFields() {
    WebhookRegistration registration = registration(ID, TARGET, EVENTS, true, SECRET);

    assertEquals(ID, registration.id());
    assertEquals(TARGET, registration.targetUrl());
    assertEquals("hooks.example.com", registration.target().host());
    assertEquals(EVENTS, registration.events());
    assertTrue(registration.enabled());
    assertEquals(CREATED, registration.createdAt());
    assertEquals(UPDATED, registration.updatedAt());
    assertArrayEquals(SECRET, registration.signingSecret());
  }

  @Test
  void normalizesEventsToDeclarationOrder() {
    EnumSet<WebhookEventType> reversed =
        EnumSet.of(WebhookEventType.SERVER_RESTARTING, WebhookEventType.AUTH_DENIED);
    WebhookRegistration registration = registration(ID, TARGET, reversed, true, SECRET);

    List<WebhookEventType> ordered = new ArrayList<WebhookEventType>(registration.events());
    assertEquals(
        Arrays.asList(WebhookEventType.AUTH_DENIED, WebhookEventType.SERVER_RESTARTING), ordered);
  }

  @Test
  void rejectsInvalidIdentifiersTargetsEventsAndSecrets() {
    assertThrows(
        IllegalArgumentException.class,
        () -> registration("WH_0123456789abcdefghijklmnop", TARGET, EVENTS, true, SECRET));
    assertThrows(
        IllegalArgumentException.class,
        () -> registration("wh_short", TARGET, EVENTS, true, SECRET));
    assertThrows(
        IllegalArgumentException.class,
        () -> registration(ID, "ftp://hooks.example.com/deploy", EVENTS, true, SECRET));
    assertThrows(
        IllegalArgumentException.class,
        () -> registration(ID, "https://user:pass@hooks.example.com/deploy", EVENTS, true, SECRET));
    assertThrows(
        IllegalArgumentException.class,
        () -> registration(ID, TARGET, EnumSet.noneOf(WebhookEventType.class), true, SECRET));
    assertThrows(
        IllegalArgumentException.class, () -> registration(ID, TARGET, null, true, SECRET));
    assertThrows(
        IllegalArgumentException.class, () -> registration(ID, TARGET, EVENTS, true, new byte[31]));
    assertThrows(
        IllegalArgumentException.class, () -> registration(ID, TARGET, EVENTS, true, null));
    assertThrows(
        IllegalArgumentException.class,
        () -> WebhookRegistration.create(ID, TARGET, EVENTS, true, UPDATED, CREATED, SECRET));
    assertThrows(
        IllegalArgumentException.class,
        () -> WebhookRegistration.create(ID, TARGET, EVENTS, true, null, UPDATED, SECRET));
  }

  @Test
  void secretIsAbsentFromToStringEqualsHashCodeAndPublicJson() {
    WebhookRegistration registration = registration(ID, TARGET, EVENTS, true, SECRET);
    WebhookRegistration samePublicFields = registration(ID, TARGET, EVENTS, true, OTHER_SECRET);

    String secretHex = hex(SECRET);
    String publicJson = registration.toJson();
    assertFalse(registration.toString().contains(secretHex));
    assertFalse(registration.toString().contains("secret"));
    assertFalse(publicJson.contains(secretHex));
    assertFalse(publicJson.contains("secret"));
    assertTrue(registration.toPersistedJson().contains(secretHex));

    assertEquals(registration, samePublicFields);
    assertEquals(registration.hashCode(), samePublicFields.hashCode());
    assertNotEquals(
        registration,
        registration(ID, TARGET, EnumSet.of(WebhookEventType.AUTH_DENIED), true, SECRET));
  }

  @Test
  void signingSecretAccessorReturnsACopy() {
    WebhookRegistration registration = registration(ID, TARGET, EVENTS, true, SECRET);

    byte[] exposed = registration.signingSecret();
    exposed[0] = (byte) (exposed[0] ^ 0xff);

    assertArrayEquals(SECRET, registration.signingSecret());
  }

  @Test
  void persistedRecordRoundTripsIncludingTheSecret() {
    WebhookRegistration registration = registration(ID, TARGET, EVENTS, true, SECRET);

    WebhookRegistration parsed =
        WebhookRegistration.parse(registration.toPersistedJson().getBytes(StandardCharsets.UTF_8));

    assertEquals(registration, parsed);
    assertArrayEquals(SECRET, parsed.signingSecret());
    assertEquals(registration.toPersistedJson(), parsed.toPersistedJson());
    assertEquals(registration.toJson(), parsed.toJson());
  }

  @Test
  void publicJsonCannotBeParsedAsAPersistedRecord() {
    WebhookRegistration registration = registration(ID, TARGET, EVENTS, true, SECRET);

    assertThrows(
        IllegalArgumentException.class,
        () -> WebhookRegistration.parse(registration.toJson().getBytes(StandardCharsets.UTF_8)));
  }

  @Test
  void parseRejectsNonCanonicalUnknownAndOutOfBoundsRecords() {
    WebhookRegistration registration = registration(ID, TARGET, EVENTS, true, SECRET);
    Map<String, Object> values = persistedValues(registration);

    assertThrows(
        IllegalArgumentException.class,
        () -> parse(registration.toPersistedJson().replace("{", "{ ")));

    Map<String, Object> unknown = new LinkedHashMap<String, Object>(values);
    unknown.put("extra", "x");
    assertThrows(IllegalArgumentException.class, () -> parse(AuditJson.canonical(unknown)));

    Map<String, Object> badTarget = new LinkedHashMap<String, Object>(values);
    badTarget.put("target", "ftp://hooks.example.com/deploy");
    assertThrows(IllegalArgumentException.class, () -> parse(AuditJson.canonical(badTarget)));

    Map<String, Object> uppercaseSecret = new LinkedHashMap<String, Object>(values);
    uppercaseSecret.put("secret", String.format("%64s", "").replace(' ', 'A'));
    assertThrows(IllegalArgumentException.class, () -> parse(AuditJson.canonical(uppercaseSecret)));

    Map<String, Object> shortSecret = new LinkedHashMap<String, Object>(values);
    shortSecret.put("secret", "00");
    assertThrows(IllegalArgumentException.class, () -> parse(AuditJson.canonical(shortSecret)));

    Map<String, Object> unknownEvent = new LinkedHashMap<String, Object>(values);
    unknownEvent.put("events", Arrays.asList("deployment.state", "not.an.event"));
    assertThrows(IllegalArgumentException.class, () -> parse(AuditJson.canonical(unknownEvent)));

    Map<String, Object> duplicateEvent = new LinkedHashMap<String, Object>(values);
    duplicateEvent.put("events", Arrays.asList("deployment.state", "deployment.state"));
    assertThrows(IllegalArgumentException.class, () -> parse(AuditJson.canonical(duplicateEvent)));

    Map<String, Object> reorderedEvents = new LinkedHashMap<String, Object>(values);
    reorderedEvents.put("events", Arrays.asList("snapshot.created", "deployment.state"));
    assertThrows(IllegalArgumentException.class, () -> parse(AuditJson.canonical(reorderedEvents)));

    Map<String, Object> nonBooleanEnabled = new LinkedHashMap<String, Object>(values);
    nonBooleanEnabled.put("enabled", "true");
    assertThrows(
        IllegalArgumentException.class, () -> parse(AuditJson.canonical(nonBooleanEnabled)));

    Map<String, Object> nonUtcTimestamp = new LinkedHashMap<String, Object>(values);
    nonUtcTimestamp.put("createdAt", "2026-12-12T00:00:00+01:00");
    assertThrows(IllegalArgumentException.class, () -> parse(AuditJson.canonical(nonUtcTimestamp)));
  }

  @Test
  void parseRejectsOversizedInput() {
    assertThrows(
        IllegalArgumentException.class,
        () -> WebhookRegistration.parse(new byte[WebhookRegistration.MAX_SERIALIZED_BYTES + 1]));
  }

  private static WebhookRegistration registration(
      String id, String target, EnumSet<WebhookEventType> events, boolean enabled, byte[] secret) {
    return WebhookRegistration.create(id, target, events, enabled, CREATED, UPDATED, secret);
  }

  private static Map<String, Object> persistedValues(WebhookRegistration registration) {
    return AuditJson.parseObject(registration.toPersistedJson());
  }

  private static WebhookRegistration parse(String json) {
    return WebhookRegistration.parse(json.getBytes(StandardCharsets.UTF_8));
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
