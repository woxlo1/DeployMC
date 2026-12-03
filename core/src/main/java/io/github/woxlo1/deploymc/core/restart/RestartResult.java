package io.github.woxlo1.deploymc.core.restart;

/** Outcome of one restart attempt. No success claim before shutdown is accepted. */
public final class RestartResult {
  public enum Status {
    REFUSED,
    PRE_CHECK_FAILED,
    SAVE_ALL_FAILED,
    SAVE_ALL_TIMEOUT,
    RESTART_REJECTED,
    SHUTDOWN_ACCEPTED
  }

  private final Status status;
  private final RestartMode mode;
  private final String messageKey;
  private final long elapsedMillis;

  public RestartResult(Status status, RestartMode mode, String messageKey, long elapsedMillis) {
    this.status = status;
    this.mode = mode;
    this.messageKey = messageKey;
    this.elapsedMillis = elapsedMillis;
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

  public long elapsedMillis() {
    return elapsedMillis;
  }

  public boolean shutdownAccepted() {
    return status == Status.SHUTDOWN_ACCEPTED;
  }
}
