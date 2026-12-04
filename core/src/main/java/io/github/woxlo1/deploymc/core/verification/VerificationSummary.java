package io.github.woxlo1.deploymc.core.verification;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Immutable verification outcome. Only all-passed is a success. */
public final class VerificationSummary {
  private final List<VerificationResult> results;
  private final boolean checksPassed;
  private final String messageKey;

  public VerificationSummary(List<VerificationResult> results) {
    this.results = Collections.unmodifiableList(new ArrayList<VerificationResult>(results));
    boolean passed = true;
    for (VerificationResult result : this.results) {
      passed = passed && result.success();
    }
    // An empty verification cannot prove any required check; fail closed.
    this.checksPassed = passed && !this.results.isEmpty();
    this.messageKey =
        this.checksPassed ? "verification.checks-passed" : "verification.check-failed";
  }

  public List<VerificationResult> results() {
    return results;
  }

  public boolean checksPassed() {
    return checksPassed;
  }

  public String messageKey() {
    return messageKey;
  }

  public List<Map<String, Object>> verificationChecks() {
    List<Map<String, Object>> checks = new ArrayList<Map<String, Object>>();
    for (VerificationResult result : results) {
      checks.add(result.toVerificationEntry());
    }
    return checks;
  }
}
