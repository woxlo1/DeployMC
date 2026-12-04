package io.github.woxlo1.deploymc.core.verification;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Immutable bounded verification request. */
public final class VerificationRequest {
  private final List<VerificationCheck> checks;
  private final long timeoutSeconds;

  private VerificationRequest(List<VerificationCheck> checks, long timeoutSeconds) {
    this.checks = Collections.unmodifiableList(new ArrayList<VerificationCheck>(checks));
    this.timeoutSeconds = timeoutSeconds;
  }

  public static VerificationRequest of(List<VerificationCheck> checks, long timeoutSeconds) {
    Objects.requireNonNull(checks, "checks");
    if (checks.size() > VerificationLimits.MAX_CHECKS) {
      throw new VerificationException("verification.too-many-checks");
    }
    if (timeoutSeconds < 1L || timeoutSeconds > VerificationLimits.MAX_TIMEOUT_SECONDS) {
      throw new VerificationException("verification.invalid-timeout");
    }
    for (VerificationCheck check : checks) {
      if (check == null) {
        throw new VerificationException("verification.invalid-check");
      }
    }
    return new VerificationRequest(checks, timeoutSeconds);
  }

  public List<VerificationCheck> checks() {
    return checks;
  }

  public long timeoutSeconds() {
    return timeoutSeconds;
  }

  /** Returns the same checks with a smaller absolute remaining total timeout. */
  public VerificationRequest withTimeoutSeconds(long timeoutSeconds) {
    return of(checks, Math.max(1L, Math.min(this.timeoutSeconds, timeoutSeconds)));
  }
}
