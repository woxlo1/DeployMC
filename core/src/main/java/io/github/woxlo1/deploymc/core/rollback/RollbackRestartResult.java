package io.github.woxlo1.deploymc.core.rollback;

import io.github.woxlo1.deploymc.core.restart.RestartMode;
import java.util.Objects;

/** Closed rollback restart outcome. No rollback success or raw probe output is represented. */
public final class RollbackRestartResult {

  public enum Status {
    RESTARTING,
    RESTART_PENDING,
    NOT_IMPLEMENTED,
    FAILED,
    UNKNOWN;

    public boolean success() {
      return false;
    }
  }

  public static final String NOT_IMPLEMENTED_MESSAGE_KEY = "rollback.restart.not-implemented";

  private final Status status;
  private final RestartMode mode;
  private final String messageKey;
  private final String code;

  private RollbackRestartResult(Status status, RestartMode mode, String messageKey, String code) {
    this.status = Objects.requireNonNull(status, "status");
    this.mode = mode;
    this.messageKey = requireKey(messageKey, "messageKey");
    this.code = requireKey(code, "code");
  }

  public static RollbackRestartResult restarting(RestartMode mode) {
    return new RollbackRestartResult(
        Status.RESTARTING, requireKnownMode(mode), "rollback.restarting", "RESTARTING");
  }

  public static RollbackRestartResult restartPending(RestartMode mode) {
    return new RollbackRestartResult(
        Status.RESTART_PENDING,
        requireKnownMode(mode),
        "rollback.restart-pending",
        "RESTART_PENDING");
  }

  public static RollbackRestartResult notImplemented(RestartMode mode) {
    return new RollbackRestartResult(
        Status.NOT_IMPLEMENTED, mode, NOT_IMPLEMENTED_MESSAGE_KEY, "NOT_IMPLEMENTED");
  }

  public static RollbackRestartResult failed(RestartMode mode) {
    return new RollbackRestartResult(
        Status.FAILED, mode, "rollback.restart-failed", "RESTART_FAILED");
  }

  public static RollbackRestartResult unknown(RestartMode mode) {
    return new RollbackRestartResult(Status.UNKNOWN, mode, "rollback.unknown", "UNKNOWN");
  }

  public Status status() {
    return status;
  }

  public RestartMode mode() {
    return mode;
  }

  public String messageKey() {
    return messageKey;
  }

  public String code() {
    return code;
  }

  public boolean success() {
    return false;
  }

  private static RestartMode requireKnownMode(RestartMode mode) {
    if (mode == null) {
      throw new IllegalArgumentException("mode");
    }
    return mode;
  }

  private static String requireKey(String value, String field) {
    if (value == null || value.isEmpty() || value.length() > 128) {
      throw new IllegalArgumentException(field);
    }
    return value;
  }
}
