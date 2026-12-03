package io.github.woxlo1.deploymc.core.restart;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Bounded restart request. Unknown pre-checks cannot be constructed. */
public final class RestartRequest {

  public static final int DEFAULT_COUNTDOWN_SECONDS = 30;
  public static final int MAX_COUNTDOWN_SECONDS = 3600;
  public static final int MIN_SAVE_ALL_TIMEOUT_SECONDS = 1;
  public static final int MAX_SAVE_ALL_TIMEOUT_SECONDS = 600;
  public static final int DEFAULT_MINIMUM_INTERVAL_SECONDS = 300;

  private final RestartMode mode;
  private final int countdownSeconds;
  private final int saveAllTimeoutSeconds;
  private final int minimumIntervalSeconds;
  private final Set<PreRestartCheck> preChecks;
  private final boolean noCriticalTasks;
  private final long lastRestartEpochMillis;
  private final String reason;

  public RestartRequest(
      RestartMode mode,
      int countdownSeconds,
      int saveAllTimeoutSeconds,
      int minimumIntervalSeconds,
      Set<PreRestartCheck> preChecks,
      boolean noCriticalTasks,
      long lastRestartEpochMillis,
      String reason) {
    if (mode == null) {
      throw new IllegalArgumentException("mode");
    }
    if (countdownSeconds < 0 || countdownSeconds > MAX_COUNTDOWN_SECONDS) {
      throw new IllegalArgumentException("countdownSeconds");
    }
    if (saveAllTimeoutSeconds < MIN_SAVE_ALL_TIMEOUT_SECONDS
        || saveAllTimeoutSeconds > MAX_SAVE_ALL_TIMEOUT_SECONDS) {
      throw new IllegalArgumentException("saveAllTimeoutSeconds");
    }
    if (minimumIntervalSeconds < 0) {
      throw new IllegalArgumentException("minimumIntervalSeconds");
    }
    if (lastRestartEpochMillis < 0L) {
      throw new IllegalArgumentException("lastRestartEpochMillis");
    }
    if (reason != null && reason.length() > 256) {
      throw new IllegalArgumentException("reason");
    }
    this.mode = mode;
    this.countdownSeconds = countdownSeconds;
    this.saveAllTimeoutSeconds = saveAllTimeoutSeconds;
    this.minimumIntervalSeconds = minimumIntervalSeconds;
    this.preChecks =
        Collections.unmodifiableSet(
            new HashSet<PreRestartCheck>(
                preChecks == null ? Collections.<PreRestartCheck>emptySet() : preChecks));
    this.noCriticalTasks = noCriticalTasks;
    this.lastRestartEpochMillis = lastRestartEpochMillis;
    this.reason = reason == null || reason.isEmpty() ? "deployment" : reason;
  }

  public RestartMode mode() {
    return mode;
  }

  public int countdownSeconds() {
    return countdownSeconds;
  }

  public int saveAllTimeoutSeconds() {
    return saveAllTimeoutSeconds;
  }

  public int minimumIntervalSeconds() {
    return minimumIntervalSeconds;
  }

  public Set<PreRestartCheck> preChecks() {
    return preChecks;
  }

  public boolean noCriticalTasks() {
    return noCriticalTasks;
  }

  public long lastRestartEpochMillis() {
    return lastRestartEpochMillis;
  }

  public String reason() {
    return reason;
  }
}
