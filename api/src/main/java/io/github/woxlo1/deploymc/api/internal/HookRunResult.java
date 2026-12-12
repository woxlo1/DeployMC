package io.github.woxlo1.deploymc.api.internal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable result of running every registered post-deployment hook once.
 *
 * <p>Hooks observe only: a failure is recorded but never rolls back the deployment or stops the
 * remaining hooks.
 *
 * <p>This type is an implementation detail and is excluded from the public API surface.
 */
public final class HookRunResult {

  private final List<HookExecution> executions;

  HookRunResult(List<HookExecution> executions) {
    this.executions = Collections.unmodifiableList(new ArrayList<HookExecution>(executions));
  }

  /**
   * Returns one execution record per hook in registration order.
   *
   * @return an unmodifiable list, never {@code null}
   */
  public List<HookExecution> executions() {
    return executions;
  }

  /**
   * Returns whether every hook completed within its timeout.
   *
   * @return {@code true} only when every hook completed
   */
  public boolean allCompleted() {
    for (HookExecution execution : executions) {
      if (!execution.outcome().isSuccess()) {
        return false;
      }
    }
    return true;
  }

  @Override
  public String toString() {
    return "HookRunResult{executions=" + executions + '}';
  }
}
