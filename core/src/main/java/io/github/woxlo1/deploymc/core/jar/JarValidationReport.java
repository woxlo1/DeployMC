package io.github.woxlo1.deploymc.core.jar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Immutable result of one bounded static JAR validation. */
public final class JarValidationReport {

  private final String sha256;
  private final long size;
  private final JarVerdict verdict;
  private final JarChecks checks;
  private final JarDescriptor descriptor;
  private final List<JarFinding> findings;

  public JarValidationReport(
      String sha256,
      long size,
      JarVerdict verdict,
      JarChecks checks,
      JarDescriptor descriptor,
      List<JarFinding> findings) {
    this.sha256 = Objects.requireNonNull(sha256, "sha256");
    this.size = size;
    this.verdict = Objects.requireNonNull(verdict, "verdict");
    this.checks = Objects.requireNonNull(checks, "checks");
    this.descriptor = descriptor;
    if (findings == null || findings.isEmpty()) {
      this.findings = Collections.emptyList();
    } else {
      this.findings = Collections.unmodifiableList(new ArrayList<JarFinding>(findings));
    }
  }

  public String sha256() {
    return sha256;
  }

  public long size() {
    return size;
  }

  public JarVerdict verdict() {
    return verdict;
  }

  public boolean staticOnly() {
    return true;
  }

  public JarChecks checks() {
    return checks;
  }

  public JarDescriptor descriptor() {
    return descriptor;
  }

  public List<JarFinding> findings() {
    return findings;
  }

  public boolean hasCode(String code) {
    for (JarFinding finding : findings) {
      if (finding.code().equals(code)) {
        return true;
      }
    }
    return false;
  }
}
