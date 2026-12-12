package io.github.woxlo1.deploymc.api;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable, bounded list of {@link ValidationFinding} values.
 *
 * <p>An {@link ValidationSeverity#ERROR} finding blocks the deployment; warnings and informational
 * findings are reported but do not block.
 *
 * @since 1.0.0
 */
public final class ValidationResult {

  /** Maximum number of findings in one result. */
  public static final int MAX_FINDINGS = 256;

  private static final ValidationResult OK =
      new ValidationResult(Collections.<ValidationFinding>emptyList());

  private final List<ValidationFinding> findings;

  /**
   * Creates a result from findings.
   *
   * @param findings findings, copied defensively
   * @throws NullPointerException if the list or an element is {@code null}
   * @throws IllegalArgumentException if there are more than {@value #MAX_FINDINGS} findings
   * @since 1.0.0
   */
  public ValidationResult(List<ValidationFinding> findings) {
    Objects.requireNonNull(findings, "findings");
    if (findings.size() > MAX_FINDINGS) {
      throw new IllegalArgumentException(
          "findings must contain at most " + MAX_FINDINGS + " entries");
    }
    List<ValidationFinding> copy = new ArrayList<ValidationFinding>(findings.size());
    for (ValidationFinding finding : findings) {
      copy.add(Objects.requireNonNull(finding, "finding"));
    }
    this.findings = Collections.unmodifiableList(copy);
  }

  /**
   * Returns an empty successful result.
   *
   * @return the shared empty result, never {@code null}
   * @since 1.0.0
   */
  public static ValidationResult ok() {
    return OK;
  }

  /**
   * Creates a result from the given findings.
   *
   * @param findings findings, copied defensively
   * @return the result, never {@code null}
   * @since 1.0.0
   */
  public static ValidationResult of(ValidationFinding... findings) {
    Objects.requireNonNull(findings, "findings");
    return new ValidationResult(Arrays.asList(findings));
  }

  /**
   * Returns the findings.
   *
   * @return an unmodifiable list, never {@code null}
   * @since 1.0.0
   */
  public List<ValidationFinding> findings() {
    return findings;
  }

  /**
   * Returns whether any finding blocks the deployment.
   *
   * @return {@code true} when an {@link ValidationSeverity#ERROR} finding is present
   * @since 1.0.0
   */
  public boolean hasErrors() {
    for (ValidationFinding finding : findings) {
      if (finding.blocksDeployment()) {
        return true;
      }
    }
    return false;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof ValidationResult)) {
      return false;
    }
    ValidationResult that = (ValidationResult) other;
    return findings.equals(that.findings);
  }

  @Override
  public int hashCode() {
    return findings.hashCode();
  }

  @Override
  public String toString() {
    return "ValidationResult{findings=" + findings + '}';
  }
}
