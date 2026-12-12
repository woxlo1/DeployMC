package io.github.woxlo1.deploymc.api.internal;

import java.util.Objects;

/**
 * Immutable record of one hook invocation inside a pipeline run.
 *
 * <p>This type is an implementation detail and is excluded from the public API surface.
 */
public final class HookExecution {

  private final String id;
  private final HookOutcome outcome;

  public HookExecution(String id, HookOutcome outcome) {
    this.id = Objects.requireNonNull(id, "id");
    this.outcome = Objects.requireNonNull(outcome, "outcome");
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
  public HookOutcome outcome() {
    return outcome;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof HookExecution)) {
      return false;
    }
    HookExecution that = (HookExecution) other;
    return id.equals(that.id) && outcome == that.outcome;
  }

  @Override
  public int hashCode() {
    return Objects.hash(id, outcome);
  }

  @Override
  public String toString() {
    return "HookExecution{id='" + id + "', outcome=" + outcome + '}';
  }
}
