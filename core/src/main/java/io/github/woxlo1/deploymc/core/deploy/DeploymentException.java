package io.github.woxlo1.deploymc.core.deploy;

import java.io.IOException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Fail-closed deployment failure with a stable API code and localized diagnostic. */
public final class DeploymentException extends IOException {

  private static final long serialVersionUID = 1L;

  /** Stable reasons. Codes follow {@code specification/api/errors.md}. */
  public enum Reason {
    NOT_FOUND("deployments.not-found", "deployments.error.notFound"),
    BUSY("deployments.busy", "deployments.error.busy"),
    INVALID_STATE("deployments.invalid-state", "deployments.error.invalidState"),
    VALIDATION_FAILED("deployments.validation-failed", "deployments.error.validationFailed"),
    IDEMPOTENCY_CONFLICT(
        "deployments.idempotency-conflict", "deployments.error.idempotencyConflict"),
    APPROVAL_REQUIRED("deployments.approval-required", "deployments.error.approvalRequired"),
    VERIFICATION_FAILED("deployments.verification-failed", "deployments.error.verificationFailed"),
    ROLLBACK_FAILED("deployments.rollback-failed", "deployments.error.rollbackFailed"),
    RESTART_UNSUPPORTED("deployments.restart-unsupported", "deployments.error.restartUnsupported"),
    ARTIFACT_INVALID("deployments.artifact-invalid", "deployments.error.artifactInvalid"),
    RECORD_CORRUPT("deployments.record-corrupt", "deployments.error.recordCorrupt"),
    RECOVERY_BLOCKED("deployments.recovery-blocked", "deployments.error.recoveryBlocked"),
    STAGING_INVALID("deployments.staging-invalid", "deployments.error.stagingInvalid"),
    HASH_MISMATCH("deployments.hash-mismatch", "deployments.error.hashMismatch"),
    APPLICATION_UNSUPPORTED(
        "deployments.application-unsupported", "deployments.error.applicationUnsupported"),
    DATA_FOLDER_PROTECTED(
        "deployments.data-folder-protected", "deployments.error.dataFolderProtected"),
    BUNDLE_INVALID("deployments.bundle-invalid", "deployments.error.bundleInvalid"),
    BUNDLE_CONFLICT("deployments.bundle-conflict", "deployments.error.bundleConflict"),
    BUNDLE_NOT_ATOMIC("deployments.bundle-not-atomic", "deployments.error.bundleNotAtomic"),
    ROLLBACK_INCOMPLETE("deployments.rollback-incomplete", "deployments.error.rollbackIncomplete"),
    INVALID_REQUEST("request.invalid", "deployments.error.invalidRequest");

    private final String code;
    private final String messageKey;

    Reason(String code, String messageKey) {
      this.code = code;
      this.messageKey = messageKey;
    }

    public String code() {
      return code;
    }

    public String messageKey() {
      return messageKey;
    }
  }

  private final Reason reason;
  private final Serializable[] parameters;

  public DeploymentException(Reason reason, Object... parameters) {
    this(reason, null, parameters);
  }

  public DeploymentException(Reason reason, Throwable cause, Object... parameters) {
    super(message(reason, parameters), cause);
    this.reason = reason;
    this.parameters = copy(parameters);
  }

  public Reason reason() {
    return reason;
  }

  public String code() {
    return reason.code();
  }

  public String localizedMessage(Locale locale) {
    return DeploymentMessages.format(locale, reason.messageKey(), (Object[]) parameters);
  }

  public List<String> parameters() {
    List<String> result = new ArrayList<String>();
    for (Object parameter : parameters) {
      result.add(String.valueOf(parameter));
    }
    return Collections.unmodifiableList(result);
  }

  private static String message(Reason reason, Object... parameters) {
    return DeploymentMessages.format(Locale.ROOT, reason.messageKey(), parameters);
  }

  private static Serializable[] copy(Object... parameters) {
    List<Serializable> copied = new ArrayList<Serializable>();
    if (parameters != null) {
      for (Object parameter : parameters) {
        copied.add(String.valueOf(parameter));
      }
    }
    return copied.toArray(new Serializable[0]);
  }
}
