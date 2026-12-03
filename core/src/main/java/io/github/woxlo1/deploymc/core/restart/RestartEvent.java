package io.github.woxlo1.deploymc.core.restart;

/** Bounded restart event. Message keys are catalog keys; no localized prose is embedded. */
public final class RestartEvent {

  public enum Type {
    COUNTDOWN,
    COUNTDOWN_FINISHED,
    SAVE_ALL_STARTED,
    SAVE_ALL_SUCCEEDED,
    SAVE_ALL_FAILED,
    SAVE_ALL_TIMEOUT,
    RESTART_REJECTED,
    SHUTDOWN_ACCEPTED,
    RESTARTING,
    VERIFYING
  }

  private final Type type;
  private final RestartMode mode;
  private final String messageKey;
  private final int secondsRemaining;
  private final String deploymentId;

  public RestartEvent(
      Type type, RestartMode mode, String messageKey, int secondsRemaining, String deploymentId) {
    if (type == null) {
      throw new IllegalArgumentException("type");
    }
    if (mode == null) {
      throw new IllegalArgumentException("mode");
    }
    if (messageKey == null || messageKey.isEmpty() || messageKey.length() > 128) {
      throw new IllegalArgumentException("messageKey");
    }
    if (secondsRemaining < 0 || secondsRemaining > 3600) {
      throw new IllegalArgumentException("secondsRemaining");
    }
    if (deploymentId != null && (deploymentId.isEmpty() || deploymentId.length() > 128)) {
      throw new IllegalArgumentException("deploymentId");
    }
    this.type = type;
    this.mode = mode;
    this.messageKey = messageKey;
    this.secondsRemaining = secondsRemaining;
    this.deploymentId = deploymentId;
  }

  public Type type() {
    return type;
  }

  public RestartMode mode() {
    return mode;
  }

  public String messageKey() {
    return messageKey;
  }

  public int secondsRemaining() {
    return secondsRemaining;
  }

  public String deploymentId() {
    return deploymentId;
  }
}
