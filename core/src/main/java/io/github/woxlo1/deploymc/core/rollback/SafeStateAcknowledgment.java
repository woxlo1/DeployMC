package io.github.woxlo1.deploymc.core.rollback;

import java.time.Instant;
import java.util.Objects;

/** Immutable human safe-state acknowledgment. Does not clear safe state or prove restoration. */
public final class SafeStateAcknowledgment {

  public static final int MAX_TEXT_LENGTH = 256;
  public static final int MAX_SCOPE_LENGTH = 128;

  private final String actor;
  private final Instant at;
  private final String reason;
  private final String scope;
  private final String acknowledgmentId;
  private final String auditRecordId;
  private final String evidenceDigest;

  public SafeStateAcknowledgment(
      String actor,
      Instant at,
      String reason,
      String scope,
      String acknowledgmentId,
      String auditRecordId,
      String evidenceDigest) {
    this.actor = requireText(actor, "actor", MAX_TEXT_LENGTH);
    this.at = Objects.requireNonNull(at, "at");
    this.reason = requireText(reason, "reason", MAX_TEXT_LENGTH);
    this.scope = requireText(scope, "scope", MAX_SCOPE_LENGTH);
    this.acknowledgmentId = requireText(acknowledgmentId, "acknowledgmentId", MAX_TEXT_LENGTH);
    this.auditRecordId = requireText(auditRecordId, "auditRecordId", MAX_TEXT_LENGTH);
    this.evidenceDigest = requireText(evidenceDigest, "evidenceDigest", MAX_TEXT_LENGTH);
    if ("system".equals(this.actor)) {
      throw new IllegalArgumentException("system actor");
    }
    if ("UNKNOWN".equals(this.actor) || "UNKNOWN".equals(this.scope)) {
      throw new IllegalArgumentException("unknown");
    }
  }

  public String actor() {
    return actor;
  }

  public Instant at() {
    return at;
  }

  public String reason() {
    return reason;
  }

  public String scope() {
    return scope;
  }

  public String acknowledgmentId() {
    return acknowledgmentId;
  }

  public String auditRecordId() {
    return auditRecordId;
  }

  public String evidenceDigest() {
    return evidenceDigest;
  }

  private static String requireText(String value, String field, int maximum) {
    if (value == null || value.isEmpty() || value.length() > maximum) {
      throw new IllegalArgumentException(field);
    }
    return value;
  }
}
