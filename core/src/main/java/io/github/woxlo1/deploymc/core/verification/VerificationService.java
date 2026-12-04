package io.github.woxlo1.deploymc.core.verification;

import io.github.woxlo1.deploymc.core.deploy.DeploymentCoordinator;
import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentRecord;
import io.github.woxlo1.deploymc.core.deploy.DeploymentState;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/** Persisted {@code VERIFYING} driver. It performs no rollback and no target-file write. */
public final class VerificationService {
  private static final String SYSTEM_ACTOR = "system";

  private final DeploymentCoordinator coordinator;
  private final VerificationEngine engine;
  private final Clock clock;

  public VerificationService(DeploymentCoordinator coordinator, VerificationEngine engine) {
    this(coordinator, engine, Clock.systemUTC());
  }

  public VerificationService(
      DeploymentCoordinator coordinator, VerificationEngine engine, Clock clock) {
    this.coordinator = Objects.requireNonNull(coordinator, "coordinator");
    this.engine = Objects.requireNonNull(engine, "engine");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  /**
   * Runs checks, writes bounded results, then applies exactly one closed transition. Remaining
   * total timeout is derived from persisted `updatedAt`, not a client-only timer.
   */
  public VerificationOutcome verify(String id, VerificationRequest request)
      throws DeploymentException {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(request, "request");
    DeploymentRecord record = coordinator.read(id);
    if (record.state() != DeploymentState.VERIFYING) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE, id);
    }

    long totalTimeoutSeconds = persistedTimeout(record, request.timeoutSeconds());
    long remainingNanos = remainingNanos(record.updatedAt(), clock.instant(), totalTimeoutSeconds);
    VerificationSummary summary;
    if (remainingNanos <= 0L) {
      summary = new VerificationSummary(timedOutChecks(request.checks()));
    } else {
      summary = engine.verify(request, remainingNanos);
    }

    DeploymentRecord withVerification =
        coordinator.withVerification(id, totalTimeoutSeconds, summary.verificationChecks());
    String trigger = summary.checksPassed() ? "checks-passed" : "check-failed";
    DeploymentRecord completed = coordinator.transition(id, trigger, SYSTEM_ACTOR, 0L, null);
    return new VerificationOutcome(withVerification, completed, summary);
  }

  private static long persistedTimeout(DeploymentRecord record, long requested) {
    Map<String, Object> verification = record.verification();
    Object raw = verification == null ? null : verification.get("timeoutSeconds");
    if (raw instanceof Number) {
      long persisted = ((Number) raw).longValue();
      if (persisted >= 0L && persisted <= VerificationLimits.MAX_TIMEOUT_SECONDS) {
        return persisted;
      }
    }
    return requested;
  }

  private static long remainingNanos(Instant startedAt, Instant now, long timeoutSeconds) {
    long totalNanos = TimeUnit.SECONDS.toNanos(timeoutSeconds);
    long elapsedNanos;
    try {
      elapsedNanos = Duration.between(startedAt, now).toNanos();
    } catch (ArithmeticException overflow) {
      elapsedNanos = totalNanos;
    }
    return Math.max(0L, totalNanos - Math.max(0L, elapsedNanos));
  }

  private static List<VerificationResult> timedOutChecks(List<VerificationCheck> checks) {
    List<VerificationResult> results = new ArrayList<VerificationResult>();
    for (VerificationCheck check : checks) {
      results.add(VerificationResult.timeout(check.name(), check.kind(), "verification.timeout"));
    }
    return results;
  }
}
