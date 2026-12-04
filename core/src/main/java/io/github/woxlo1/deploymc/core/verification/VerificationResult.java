package io.github.woxlo1.deploymc.core.verification;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Immutable closed verification result; no free-form sensitive detail is retained. */
public final class VerificationResult {
  private final String name;
  private final VerificationCheckKind kind;
  private final VerificationStatus status;
  private final String code;
  private final String messageKey;

  private VerificationResult(
      String name,
      VerificationCheckKind kind,
      VerificationStatus status,
      String code,
      String messageKey) {
    this.name = Objects.requireNonNull(name, "name");
    this.kind = Objects.requireNonNull(kind, "kind");
    this.status = Objects.requireNonNull(status, "status");
    this.code = Objects.requireNonNull(code, "code");
    this.messageKey = Objects.requireNonNull(messageKey, "messageKey");
  }

  public static VerificationResult of(
      String name,
      VerificationCheckKind kind,
      VerificationStatus status,
      String code,
      String messageKey) {
    return new VerificationResult(name, kind, status, code, messageKey);
  }

  public static VerificationResult passed(String name, VerificationCheckKind kind) {
    return of(
        name, kind, VerificationStatus.PASSED, "verification.passed", "verification.checks-passed");
  }

  public static VerificationResult failed(
      String name, VerificationCheckKind kind, String messageKey) {
    return of(name, kind, VerificationStatus.FAILED, messageKey, messageKey);
  }

  public static VerificationResult timeout(
      String name, VerificationCheckKind kind, String messageKey) {
    return of(name, kind, VerificationStatus.TIMEOUT, messageKey, messageKey);
  }

  public static VerificationResult notRun(
      String name, VerificationCheckKind kind, String messageKey) {
    return of(name, kind, VerificationStatus.NOT_RUN, messageKey, messageKey);
  }

  public static VerificationResult notImplemented(String name, VerificationCheckKind kind) {
    return of(
        name,
        kind,
        VerificationStatus.NOT_IMPLEMENTED,
        "verification.not-implemented",
        "verification.not-implemented");
  }

  public static VerificationResult unknown(
      String name, VerificationCheckKind kind, String messageKey) {
    return of(name, kind, VerificationStatus.UNKNOWN, messageKey, messageKey);
  }

  public String name() {
    return name;
  }

  public VerificationCheckKind kind() {
    return kind;
  }

  public VerificationStatus status() {
    return status;
  }

  public String code() {
    return code;
  }

  public String messageKey() {
    return messageKey;
  }

  public boolean success() {
    return status.success();
  }

  /** Schema-compatible persistence entry; no raw probe output or exception is stored. */
  public Map<String, Object> toVerificationEntry() {
    Map<String, Object> result = new LinkedHashMap<String, Object>();
    result.put("name", name);
    result.put("result", status.wire());
    result.put("messageKey", messageKey);
    result.put("code", code);
    return Collections.unmodifiableMap(result);
  }
}
