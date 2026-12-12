package io.github.woxlo1.deploymc.api.internal;

import java.util.Objects;

/**
 * Immutable record of one validator invocation inside a pipeline run.
 *
 * <p>This type is an implementation detail and is excluded from the public API surface.
 */
public final class ValidatorExecution {

  private final String id;
  private final ValidatorOutcome outcome;
  private final int findingCount;

  public ValidatorExecution(String id, ValidatorOutcome outcome, int findingCount) {
    this.id = Objects.requireNonNull(id, "id");
    this.outcome = Objects.requireNonNull(outcome, "outcome");
    this.findingCount = findingCount;
  }

  /**
   * Returns the registration id.
   *
   * @return the id, never {@code null}
   */
  public String id() {
    return id;
  }

  /**
   * Returns the closed outcome.
   *
   * @return the outcome, never {@code null}
   */
  public ValidatorOutcome outcome() {
    return outcome;
  }

  /**
   * Returns how many findings the validator returned before merging.
   *
   * @return a non-negative count
   */
  public int findingCount() {
    return findingCount;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof ValidatorExecution)) {
      return false;
    }
    ValidatorExecution that = (ValidatorExecution) other;
    return findingCount == that.findingCount && id.equals(that.id) && outcome == that.outcome;
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, outcome, Integer.valueOf(findingCount));
  }

  @Override
  public String toString() {
    return "ValidatorExecution{id='"
        + id
        + "', outcome="
        + outcome
        + ", findingCount="
        + findingCount
        + '}';
  }
}
