package io.github.woxlo1.deploymc.api.internal;

import io.github.woxlo1.deploymc.api.DeploymentOutcome;
import io.github.woxlo1.deploymc.api.PostDeploymentHook;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;

/**
 * Runs registered post-deployment hooks in deterministic registration order.
 *
 * <p>A hook observes an already finished deployment. Its exception or timeout is recorded in a
 * closed outcome, never propagated, and never rolls back the deployment or stops the remaining
 * hooks. Each callback receives the same immutable {@link DeploymentOutcome}; the pipeline passes
 * no registry reference, so a callback cannot add or remove registrations.
 *
 * <p>This type is an implementation detail and is excluded from the public API surface.
 */
public final class HookPipeline {

  private final ExtensionRegistry registry;
  private final long timeoutMillis;

  /**
   * Creates a pipeline with the default per-hook timeout.
   *
   * @param registry source registry, not {@code null}
   */
  public HookPipeline(ExtensionRegistry registry) {
    this(registry, CallbackInvoker.DEFAULT_TIMEOUT_MILLIS);
  }

  /**
   * Creates a pipeline.
   *
   * @param registry source registry, not {@code null}
   * @param timeoutMillis positive per-hook timeout, at most {@link
   *     CallbackInvoker#MAX_TIMEOUT_MILLIS}
   * @throws NullPointerException if {@code registry} is {@code null}
   * @throws IllegalArgumentException if the timeout is out of range
   */
  public HookPipeline(ExtensionRegistry registry, long timeoutMillis) {
    this.registry = Objects.requireNonNull(registry, "registry");
    if (timeoutMillis <= 0L || timeoutMillis > CallbackInvoker.MAX_TIMEOUT_MILLIS) {
      throw new IllegalArgumentException(
          "timeoutMillis must be between 1 and " + CallbackInvoker.MAX_TIMEOUT_MILLIS);
    }
    this.timeoutMillis = timeoutMillis;
  }

  /**
   * Runs one snapshot of the registered hooks.
   *
   * @param outcome immutable finished deployment, not {@code null}
   * @return the closed results, never {@code null}
   * @throws NullPointerException if {@code outcome} is {@code null}
   */
  public HookRunResult run(final DeploymentOutcome outcome) {
    Objects.requireNonNull(outcome, "outcome");
    List<ExtensionRegistry.RegisteredExtension> hooks =
        registry.snapshot(ExtensionRegistry.Kind.HOOK);
    List<HookExecution> executions = new ArrayList<HookExecution>(hooks.size());

    for (ExtensionRegistry.RegisteredExtension registration : hooks) {
      final PostDeploymentHook hook = (PostDeploymentHook) registration.extension();
      CallbackInvoker.Invocation<Void> invocation =
          CallbackInvoker.invoke(
              registration.id(),
              new Callable<Void>() {
                @Override
                public Void call() {
                  hook.afterDeployment(outcome);
                  return null;
                }
              },
              timeoutMillis);

      HookOutcome hookOutcome;
      switch (invocation.status()) {
        case COMPLETED:
          hookOutcome = HookOutcome.COMPLETED;
          break;
        case THREW:
          hookOutcome = HookOutcome.FAILED;
          break;
        case TIMED_OUT:
        default:
          hookOutcome = HookOutcome.TIMED_OUT;
          break;
      }
      executions.add(new HookExecution(registration.id(), hookOutcome));
    }

    return new HookRunResult(executions);
  }
}
