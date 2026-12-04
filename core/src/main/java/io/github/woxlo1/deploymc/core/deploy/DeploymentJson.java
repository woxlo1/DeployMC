package io.github.woxlo1.deploymc.core.deploy;

import io.github.woxlo1.deploymc.core.audit.AuditJson;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Strict canonical JSON boundary for persisted deployment transaction records. */
public final class DeploymentJson {

  static final int MAX_RECORD_BYTES = 1024 * 1024;

  private static final Set<String> RECORD_KEYS =
      new HashSet<String>(
          Arrays.asList(
              "schemaVersion",
              "id",
              "idempotencyKey",
              "idempotencyFingerprint",
              "requester",
              "source",
              "state",
              "createdAt",
              "updatedAt",
              "manifest",
              "validationReportRef",
              "snapshots",
              "approval",
              "restart",
              "history",
              "verification",
              "rollback",
              "targetWritesOccurred",
              "recovery"));

  private DeploymentJson() {}

  public static String canonical(Map<String, Object> values) {
    return AuditJson.canonical(values);
  }

  /** Validates every persisted field and returns an immutable deep copy. */
  public static Map<String, Object> validate(Map<String, Object> values) {
    if (values == null || !RECORD_KEYS.equals(values.keySet())) {
      throw new IllegalArgumentException("invalid deployment record keys");
    }
    requireVersion(values.get("schemaVersion"));
    String id = requireText(values.get("id"), 1, 128, "id");
    if (!id.matches("dep-[0-9a-f]{32}")) {
      throw new IllegalArgumentException("invalid deployment id");
    }
    String key = requireText(values.get("idempotencyKey"), 1, 128, "idempotencyKey");
    if (!key.matches("[A-Za-z0-9._:-]+")) {
      throw new IllegalArgumentException("invalid idempotency key");
    }
    if (!DeploymentHash.isLowerHex64(
        requireText(values.get("idempotencyFingerprint"), 64, 64, "idempotencyFingerprint"))) {
      throw new IllegalArgumentException("invalid idempotency fingerprint");
    }
    String requester = requireText(values.get("requester"), 1, 256, "requester");
    if (DeploymentSource.parse(requireText(values.get("source"), 1, 32, "source")) == null) {
      throw new IllegalArgumentException("invalid deployment source");
    }
    if (DeploymentState.parse(requireText(values.get("state"), 1, 64, "state")) == null) {
      throw new IllegalArgumentException("invalid deployment state");
    }
    requireTimestamp(values.get("createdAt"), "createdAt");
    requireTimestamp(values.get("updatedAt"), "updatedAt");
    DeploymentOperation.fromJsonObjects(values.get("manifest"));
    requireNullableText(values.get("validationReportRef"), 1, 1024, "validationReportRef");
    validateSnapshots(values.get("snapshots"));
    validateApproval(values.get("approval"), requester);
    validateRestart(values.get("restart"));
    validateHistory(values.get("history"));
    validateVerification(values.get("verification"));
    validateRollback(values.get("rollback"));
    validateRecovery(values.get("recovery"));
    return freeze(values);
  }

  /** Parses canonical UTF-8 bytes and rejects any non-canonical representation. */
  public static Map<String, Object> parse(byte[] bytes) throws DeploymentException {
    if (bytes == null || bytes.length > MAX_RECORD_BYTES) {
      throw new DeploymentException(DeploymentException.Reason.RECORD_CORRUPT);
    }
    String source;
    try {
      source = strictDecode(bytes);
    } catch (CharacterCodingException invalid) {
      throw new DeploymentException(DeploymentException.Reason.RECORD_CORRUPT, invalid);
    }
    try {
      Map<String, Object> values = AuditJson.parseObject(source);
      Map<String, Object> validated = validate(values);
      if (!source.equals(canonical(validated))) {
        throw new IllegalArgumentException("non-canonical deployment record");
      }
      return validated;
    } catch (IllegalArgumentException invalid) {
      throw new DeploymentException(DeploymentException.Reason.RECORD_CORRUPT, invalid);
    }
  }

  static String strictDecode(byte[] bytes) throws CharacterCodingException {
    CharsetDecoder decoder =
        StandardCharsets.UTF_8
            .newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT);
    return decoder.decode(ByteBuffer.wrap(bytes)).toString();
  }

  @SuppressWarnings("unchecked")
  static Map<String, Object> freeze(Map<String, Object> values) {
    Map<String, Object> frozen = new LinkedHashMap<String, Object>();
    for (Map.Entry<String, Object> entry : values.entrySet()) {
      frozen.put(entry.getKey(), freezeValue(entry.getValue()));
    }
    return Collections.unmodifiableMap(frozen);
  }

  @SuppressWarnings("unchecked")
  private static Object freezeValue(Object value) {
    if (value instanceof Map) {
      Map<String, Object> frozen = new LinkedHashMap<String, Object>();
      for (Map.Entry<String, Object> entry : ((Map<String, Object>) value).entrySet()) {
        frozen.put(entry.getKey(), freezeValue(entry.getValue()));
      }
      return Collections.unmodifiableMap(frozen);
    }
    if (value instanceof List) {
      List<Object> frozen = new ArrayList<Object>();
      for (Object entry : (List<?>) value) {
        frozen.add(freezeValue(entry));
      }
      return Collections.unmodifiableList(frozen);
    }
    return value;
  }

  private static void requireVersion(Object value) {
    if (!(value instanceof Long) || ((Long) value).longValue() != 1L) {
      throw new IllegalArgumentException("unsupported deployment record version");
    }
  }

  private static void validateSnapshots(Object raw) {
    Map<String, Object> snapshots = requireMap(raw, "snapshots");
    if (snapshots.size() > 1000) {
      throw new IllegalArgumentException("snapshot map is too large");
    }
    for (Map.Entry<String, Object> entry : snapshots.entrySet()) {
      DeploymentOperation.requireRelativePath(entry.getKey());
      requireSnapshotId(entry.getValue());
    }
  }

  private static void validateHistory(Object raw) {
    if (!(raw instanceof List)) {
      throw new IllegalArgumentException("history is not an array");
    }
    List<?> history = (List<?>) raw;
    if (history.isEmpty() || history.size() > 500) {
      throw new IllegalArgumentException("history size is out of bounds");
    }
    Set<String> keys =
        new HashSet<String>(Arrays.asList("state", "at", "actor", "reasonCode", "attempts"));
    for (int index = 0; index < history.size(); index++) {
      Map<String, Object> entry = requireMap(history.get(index), "history entry");
      if (!keys.equals(entry.keySet())) {
        throw new IllegalArgumentException("invalid history entry keys");
      }
      if (DeploymentState.parse(requireText(entry.get("state"), 1, 64, "state")) == null) {
        throw new IllegalArgumentException("invalid history state");
      }
      requireTimestamp(entry.get("at"), "at");
      requireText(entry.get("actor"), 1, 256, "actor");
      String reason = requireText(entry.get("reasonCode"), 1, 128, "reasonCode");
      if (!reason.matches("deploy\\.[a-z0-9-]{1,120}")) {
        throw new IllegalArgumentException("invalid history reason code");
      }
      if (!(entry.get("attempts") instanceof Long)
          || ((Long) entry.get("attempts")).longValue() < 0L) {
        throw new IllegalArgumentException("invalid history attempts");
      }
      if (index == 0
          && (!"CREATED".equals(entry.get("state")) || !"deploy.created".equals(reason))) {
        throw new IllegalArgumentException("history must begin with CREATED");
      }
    }
  }

  private static void validateApproval(Object raw, String requester) {
    if (raw == null) {
      return;
    }
    Map<String, Object> approval = requireExactMap(raw, "approval", "actor", "role", "at");
    String actor = requireText(approval.get("actor"), 1, 256, "approval actor");
    if (actor.equals(requester)) {
      throw new IllegalArgumentException("requester cannot approve their own deployment");
    }
    requireText(approval.get("role"), 1, 128, "approval role");
    requireTimestamp(approval.get("at"), "approval at");
  }

  private static void validateRestart(Object raw) {
    if (raw == null) {
      return;
    }
    Map<String, Object> restart =
        requireExactMap(raw, "restart", "mode", "requestedAt", "operatorRequested");
    Set<String> modes =
        new HashSet<String>(Arrays.asList("shutdown-only", "spigot-restart-script", "none"));
    if (!modes.contains(requireText(restart.get("mode"), 1, 64, "restart mode"))) {
      throw new IllegalArgumentException("invalid restart mode");
    }
    requireTimestamp(restart.get("requestedAt"), "restart requestedAt");
    if (!(restart.get("operatorRequested") instanceof Boolean)) {
      throw new IllegalArgumentException("invalid restart operatorRequested");
    }
  }

  private static void validateVerification(Object raw) {
    if (raw == null) {
      return;
    }
    Map<String, Object> verification =
        requireExactMap(raw, "verification", "timeoutSeconds", "checks");
    if (!(verification.get("timeoutSeconds") instanceof Long)
        || ((Long) verification.get("timeoutSeconds")).longValue() < 0L
        || ((Long) verification.get("timeoutSeconds")).longValue() > 1800L) {
      throw new IllegalArgumentException("invalid verification timeout");
    }
    if (!(verification.get("checks") instanceof List)) {
      throw new IllegalArgumentException("invalid verification checks");
    }
    List<?> checks = (List<?>) verification.get("checks");
    if (checks.size() > 100) {
      throw new IllegalArgumentException("verification checks are too large");
    }
    Set<String> allowedCheckKeys =
        new HashSet<String>(Arrays.asList("name", "result", "messageKey", "code"));
    for (Object entry : checks) {
      if (!(entry instanceof Map)) {
        throw new IllegalArgumentException("invalid verification check");
      }
      Map<?, ?> check = (Map<?, ?>) entry;
      if (!check.keySet().containsAll(Arrays.asList("name", "result"))) {
        throw new IllegalArgumentException("invalid verification check keys");
      }
      for (Object key : check.keySet()) {
        if (!(key instanceof String) || !allowedCheckKeys.contains(key)) {
          throw new IllegalArgumentException("invalid verification check keys");
        }
      }
      requireText(check.get("name"), 1, 128, "check name");
      requireText(check.get("result"), 1, 64, "check result");
      if (check.containsKey("messageKey")) {
        requireText(check.get("messageKey"), 1, 128, "check message key");
      }
      if (check.containsKey("code")) {
        requireText(check.get("code"), 1, 128, "check code");
      }
    }
  }

  private static void validateRollback(Object raw) {
    if (raw == null) {
      return;
    }
    Map<String, Object> rollback =
        requireExactMap(raw, "rollback", "snapshotIds", "attempts", "result");
    if (!(rollback.get("snapshotIds") instanceof List)) {
      throw new IllegalArgumentException("invalid rollback snapshot ids");
    }
    List<?> ids = (List<?>) rollback.get("snapshotIds");
    if (ids.size() > 1000) {
      throw new IllegalArgumentException("rollback snapshot ids are too large");
    }
    for (Object id : ids) {
      requireSnapshotId(id);
    }
    if (!(rollback.get("attempts") instanceof Long)
        || ((Long) rollback.get("attempts")).longValue() < 0L
        || ((Long) rollback.get("attempts")).longValue() > 10L) {
      throw new IllegalArgumentException("invalid rollback attempts");
    }
    requireNullableText(rollback.get("result"), 1, 128, "rollback result");
  }

  private static void validateRecovery(Object raw) {
    if (raw == null) {
      return;
    }
    Map<String, Object> recovery = requireExactMap(raw, "recovery", "plan", "evaluatedAt");
    if (RecoveryPlan.parse(requireText(recovery.get("plan"), 1, 64, "plan")) == null) {
      throw new IllegalArgumentException("invalid recovery plan");
    }
    requireTimestamp(recovery.get("evaluatedAt"), "recovery evaluatedAt");
  }

  private static Map<String, Object> requireExactMap(Object raw, String name, String... keys) {
    Map<String, Object> values = requireMap(raw, name);
    Set<String> expected = new HashSet<String>(Arrays.asList(keys));
    if (!expected.equals(values.keySet())) {
      throw new IllegalArgumentException("invalid deployment " + name + " keys");
    }
    return values;
  }

  private static String requireText(Object raw, int minimum, int maximum, String name) {
    if (!(raw instanceof String)) {
      throw new IllegalArgumentException("invalid deployment " + name);
    }
    String text = (String) raw;
    if (text.length() < minimum || text.length() > maximum) {
      throw new IllegalArgumentException("invalid deployment " + name);
    }
    for (int index = 0; index < text.length(); index++) {
      char character = text.charAt(index);
      if ((character < 0x20 && character != '\t') || character == 0x7f) {
        throw new IllegalArgumentException("invalid deployment " + name);
      }
    }
    return text;
  }

  private static void requireNullableText(Object raw, int minimum, int maximum, String name) {
    if (raw != null) {
      requireText(raw, minimum, maximum, name);
    }
  }

  private static void requireTimestamp(Object raw, String name) {
    String text = requireText(raw, 1, 64, name);
    if (!text.endsWith("Z")) {
      throw new IllegalArgumentException("deployment timestamp is not UTC");
    }
    try {
      Instant.parse(text);
    } catch (RuntimeException invalid) {
      throw new IllegalArgumentException("invalid deployment timestamp");
    }
  }

  private static void requireSnapshotId(Object raw) {
    if ("absent".equals(raw)) {
      return;
    }
    String id = requireText(raw, 1, 128, "snapshotId");
    if (id.matches("snap_[0-9a-z]{26}") || DeploymentHash.isLowerHex64(id)) {
      return;
    }
    throw new IllegalArgumentException("invalid snapshot id");
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> requireMap(Object raw, String name) {
    if (!(raw instanceof Map)) {
      throw new IllegalArgumentException("invalid deployment " + name);
    }
    return (Map<String, Object>) raw;
  }
}
