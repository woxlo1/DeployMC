package io.github.woxlo1.deploymc.core.rollback;

import java.io.IOException;
// Java 8 NIO atomic move.
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Properties;

/** Atomic restart-persistent boot-loop guard independent of `DeploymentRecord`. */
public final class BootLoopGuard {

  public static final int MAX_RESTART_ATTEMPTS = 10;
  public static final int DEFAULT_MAX_RESTART_ATTEMPTS = 2;
  public static final int MAX_CONSECUTIVE_FAILURES = 100;

  private final Path stateFile;
  private final Clock clock;
  private final String deploymentId;
  private final int maxRestartAttempts;
  private final int maxConsecutiveFailures;

  public BootLoopGuard(Path dataRoot, String deploymentId, Clock clock) throws BootLoopException {
    this(dataRoot, deploymentId, DEFAULT_MAX_RESTART_ATTEMPTS, MAX_CONSECUTIVE_FAILURES, clock);
  }

  public BootLoopGuard(
      Path dataRoot,
      String deploymentId,
      int maxRestartAttempts,
      int maxConsecutiveFailures,
      Clock clock)
      throws BootLoopException {
    Objects.requireNonNull(dataRoot, "dataRoot");
    Objects.requireNonNull(clock, "clock");
    if (maxRestartAttempts < 0 || maxRestartAttempts > MAX_RESTART_ATTEMPTS) {
      throw new BootLoopException("maxRestartAttempts");
    }
    if (maxConsecutiveFailures < 1 || maxConsecutiveFailures > MAX_CONSECUTIVE_FAILURES) {
      throw new BootLoopException("maxConsecutiveFailures");
    }
    this.deploymentId = requireDeploymentId(deploymentId);
    this.maxRestartAttempts = maxRestartAttempts;
    this.maxConsecutiveFailures = maxConsecutiveFailures;
    this.clock = clock;
    this.stateFile =
        dataRoot
            .resolve(".deploymc")
            .resolve("boot-loop")
            .resolve(safeFileName(this.deploymentId) + ".properties");
    try {
      Files.createDirectories(this.stateFile.getParent());
    } catch (IOException failure) {
      throw new BootLoopException("boot-loop directory", failure);
    }
  }

  public BootLoopState read() throws BootLoopException {
    if (!Files.exists(stateFile, LinkOption.NOFOLLOW_LINKS)) {
      BootLoopState initial =
          BootLoopState.stable(deploymentId, maxRestartAttempts, clock.instant());
      write(initial);
      return initial;
    }
    if (Files.isSymbolicLink(stateFile)
        || !Files.isRegularFile(stateFile, LinkOption.NOFOLLOW_LINKS)) {
      return safeState(clock.instant(), "UNKNOWN");
    }
    Properties properties = new Properties();
    try (java.io.InputStream in = Files.newInputStream(stateFile)) {
      properties.load(in);
      BootLoopState state = fromProperties(properties);
      if (!deploymentId.equals(state.deploymentId())
          || state.maxRestartAttempts() != maxRestartAttempts) {
        return safeState(clock.instant(), "UNKNOWN");
      }
      return state;
    } catch (RuntimeException | IOException failure) {
      return safeState(clock.instant(), "UNKNOWN");
    }
  }

  /** Atomically increments attempts/generation before restart. Never overflows. */
  public BootLoopState recordRestart() throws BootLoopException {
    BootLoopState current = read();
    if (current.state() == BootLoopStatus.SAFE_STATE
        || current.state() == BootLoopStatus.UNKNOWN
        || current.attempts() >= current.maxRestartAttempts()
        || current.attempts() == Long.MAX_VALUE
        || current.restartGeneration() == Long.MAX_VALUE
        || current.consecutiveFailures() >= maxConsecutiveFailures) {
      BootLoopState safe = safeState(clock.instant(), "RESTART_LIMIT");
      write(safe);
      return safe;
    }
    Instant at = clock.instant();
    BootLoopState next =
        new BootLoopState(
            current.deploymentId(),
            current.restartGeneration() + 1L,
            current.consecutiveFailures(),
            current.attempts() + 1L,
            current.maxRestartAttempts(),
            current.windowStartedAt(),
            at,
            current.lastStableAt(),
            current.lastFailureAt(),
            current.lastFailureCode(),
            current.acknowledgedAt(),
            current.acknowledgedBy(),
            at,
            BootLoopStatus.RESTARTING);
    write(next);
    return next;
  }

  /** Atomically increments consecutive failures. No reset on UNKNOWN/NOT_RUN. */
  public BootLoopState recordFailure(String code) throws BootLoopException {
    BootLoopState current = read();
    if (current.consecutiveFailures() == Long.MAX_VALUE) {
      BootLoopState safe = safeState(clock.instant(), "OVERFLOW");
      write(safe);
      return safe;
    }
    Instant at = clock.instant();
    long failures = current.consecutiveFailures() + 1L;
    BootLoopStatus nextState =
        failures >= maxConsecutiveFailures ? BootLoopStatus.SAFE_STATE : BootLoopStatus.FAILED;
    BootLoopState next =
        new BootLoopState(
            current.deploymentId(),
            current.restartGeneration(),
            failures,
            current.attempts(),
            current.maxRestartAttempts(),
            current.windowStartedAt(),
            current.lastRestartAt(),
            current.lastStableAt(),
            at,
            requireFailureCode(code),
            current.acknowledgedAt(),
            current.acknowledgedBy(),
            at,
            nextState);
    write(next);
    return next;
  }

  /** Requires persisted full verification evidence. Only then resets consecutive failures. */
  public BootLoopState markStable(boolean fullVerificationPassed) throws BootLoopException {
    BootLoopState current = read();
    if (!fullVerificationPassed) {
      throw new BootLoopException("full verification required");
    }
    if (current.state() == BootLoopStatus.SAFE_STATE || current.state() == BootLoopStatus.UNKNOWN) {
      throw new BootLoopException("safe state cannot be cleared");
    }
    Instant at = clock.instant();
    BootLoopState next =
        new BootLoopState(
            current.deploymentId(),
            current.restartGeneration(),
            0L,
            current.attempts(),
            current.maxRestartAttempts(),
            current.windowStartedAt(),
            current.lastRestartAt(),
            at,
            current.lastFailureAt(),
            current.lastFailureCode(),
            current.acknowledgedAt(),
            current.acknowledgedBy(),
            at,
            BootLoopStatus.STABLE);
    write(next);
    return next;
  }

  /** Stops automatic restarts. Does not clear SAFE_STATE. */
  public BootLoopState markSafeState(String code) throws BootLoopException {
    BootLoopState safe = safeState(clock.instant(), requireFailureCode(code));
    write(safe);
    return safe;
  }

  public boolean restartAllowed() throws BootLoopException {
    BootLoopState current = read();
    return current.state() != BootLoopStatus.SAFE_STATE
        && current.state() != BootLoopStatus.UNKNOWN
        && current.attempts() < current.maxRestartAttempts()
        && current.consecutiveFailures() < maxConsecutiveFailures
        && current.attempts() != Long.MAX_VALUE
        && current.restartGeneration() != Long.MAX_VALUE;
  }

  private BootLoopState safeState(Instant at, String code) {
    return new BootLoopState(
        deploymentId,
        Long.MAX_VALUE,
        Long.MAX_VALUE,
        Long.MAX_VALUE,
        maxRestartAttempts,
        at,
        null,
        null,
        at,
        requireFailureCode(code),
        null,
        null,
        at,
        BootLoopStatus.SAFE_STATE);
  }

  private BootLoopState fromProperties(Properties properties) {
    BootLoopStatus state = BootLoopStatus.valueOf(requireProperty(properties, "state"));
    return new BootLoopState(
        requireProperty(properties, "deploymentId"),
        parseLong(properties, "restartGeneration"),
        parseLong(properties, "consecutiveFailures"),
        parseLong(properties, "attempts"),
        Integer.parseInt(requireProperty(properties, "maxRestartAttempts")),
        Instant.parse(requireProperty(properties, "windowStartedAt")),
        parseNullableInstant(properties.getProperty("lastRestartAt")),
        parseNullableInstant(properties.getProperty("lastStableAt")),
        parseNullableInstant(properties.getProperty("lastFailureAt")),
        emptyToNull(properties.getProperty("lastFailureCode")),
        parseNullableInstant(properties.getProperty("acknowledgedAt")),
        emptyToNull(properties.getProperty("acknowledgedBy")),
        Instant.parse(requireProperty(properties, "updatedAt")),
        state);
  }

  private void write(BootLoopState state) throws BootLoopException {
    Properties properties = new Properties();
    properties.setProperty("deploymentId", state.deploymentId());
    properties.setProperty("restartGeneration", Long.toString(state.restartGeneration()));
    properties.setProperty("consecutiveFailures", Long.toString(state.consecutiveFailures()));
    properties.setProperty("attempts", Long.toString(state.attempts()));
    properties.setProperty("maxRestartAttempts", Integer.toString(state.maxRestartAttempts()));
    properties.setProperty("windowStartedAt", state.windowStartedAt().toString());
    properties.setProperty("lastRestartAt", nullable(state.lastRestartAt()));
    properties.setProperty("lastStableAt", nullable(state.lastStableAt()));
    properties.setProperty("lastFailureAt", nullable(state.lastFailureAt()));
    properties.setProperty(
        "lastFailureCode", state.lastFailureCode() == null ? "" : state.lastFailureCode());
    properties.setProperty("acknowledgedAt", nullable(state.acknowledgedAt()));
    properties.setProperty(
        "acknowledgedBy", state.acknowledgedBy() == null ? "" : state.acknowledgedBy());
    properties.setProperty("updatedAt", state.updatedAt().toString());
    properties.setProperty("state", state.state().name());

    Path temporary = null;
    try {
      temporary = Files.createTempFile(stateFile.getParent(), ".boot-loop-", ".tmp");
      java.io.OutputStream out = Files.newOutputStream(temporary);
      try {
        properties.store(out, "DeployMC boot-loop state");
      } finally {
        out.close();
      }
      Files.move(
          temporary,
          stateFile,
          StandardCopyOption.ATOMIC_MOVE,
          StandardCopyOption.REPLACE_EXISTING);
      temporary = null;
    } catch (IOException failure) {
      throw new BootLoopException("boot-loop write", failure);
    } finally {
      if (temporary != null) {
        try {
          Files.deleteIfExists(temporary);
        } catch (IOException ignored) {
        }
      }
    }
  }

  private static String requireDeploymentId(String value) {
    if (value == null
        || value.isEmpty()
        || value.length() > BootLoopState.MAX_DEPLOYMENT_ID_LENGTH) {
      throw new IllegalArgumentException("deploymentId");
    }
    return value;
  }

  private static String requireFailureCode(String value) {
    if (value == null
        || value.isEmpty()
        || value.length() > BootLoopState.MAX_LAST_FAILURE_CODE_LENGTH) {
      return "UNKNOWN";
    }
    return value;
  }

  private static String requireProperty(Properties properties, String key) {
    String value = properties.getProperty(key);
    if (value == null || value.isEmpty()) {
      throw new IllegalArgumentException(key);
    }
    return value;
  }

  private static long parseLong(Properties properties, String key) {
    long value = Long.parseLong(requireProperty(properties, key));
    if (value < 0L) {
      throw new IllegalArgumentException(key);
    }
    return value;
  }

  private static Instant parseNullableInstant(String value) {
    return value == null || value.isEmpty() ? null : Instant.parse(value);
  }

  private static String emptyToNull(String value) {
    return value == null || value.isEmpty() ? null : value;
  }

  private static String nullable(Instant value) {
    return value == null ? "" : value.toString();
  }

  private static String safeFileName(String value) {
    StringBuilder result = new StringBuilder();
    for (int index = 0; index < value.length(); index++) {
      char c = value.charAt(index);
      if ((c >= 'a' && c <= 'z')
          || (c >= 'A' && c <= 'Z')
          || (c >= '0' && c <= '9')
          || c == '-'
          || c == '_') {
        result.append(c);
      } else {
        result.append('_');
      }
    }
    return result.toString();
  }
}
