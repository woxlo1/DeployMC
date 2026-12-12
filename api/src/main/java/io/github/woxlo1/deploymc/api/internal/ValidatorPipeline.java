package io.github.woxlo1.deploymc.api.internal;

import io.github.woxlo1.deploymc.api.PreDeploymentValidator;
import io.github.woxlo1.deploymc.api.ValidationContext;
import io.github.woxlo1.deploymc.api.ValidationFinding;
import io.github.woxlo1.deploymc.api.ValidationResult;
import io.github.woxlo1.deploymc.api.ValidationSeverity;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;

/**
 * Runs registered pre-deployment validators in deterministic registration order and merges their
 * findings.
 *
 * <p>The pipeline is fail closed: a validator that returns {@code null}, throws, times out, or
 * reports an error blocks the deployment. Each callback runs with a bounded wait on a daemon worker
 * and receives the same immutable {@link ValidationContext}; the pipeline passes no registry
 * reference, so a callback cannot add or remove registrations. A registry mutation during a run
 * does not change the snapshot already being processed.
 *
 * <p>This type is an implementation detail and is excluded from the public API surface.
 */
public final class ValidatorPipeline {

  /** Maximum number of findings merged across all validators. */
  public static final int MAX_MERGED_FINDINGS = 1024;

  /** Stable code used for a validator that returned {@code null}, threw, or timed out. */
  public static final String FAILURE_CODE = "api.validator-failed";

  private final ExtensionRegistry registry;
  private final long timeoutMillis;

  /**
   * Creates a pipeline with the default per-validator timeout.
   *
   * @param registry source registry, not {@code null}
   */
  public ValidatorPipeline(ExtensionRegistry registry) {
    this(registry, CallbackInvoker.DEFAULT_TIMEOUT_MILLIS);
  }

  /**
   * Creates a pipeline.
   *
   * @param registry source registry, not {@code null}
   * @param timeoutMillis positive per-validator timeout, at most {@link
   *     CallbackInvoker#MAX_TIMEOUT_MILLIS}
   * @throws NullPointerException if {@code registry} is {@code null}
   * @throws IllegalArgumentException if the timeout is out of range
   */
  public ValidatorPipeline(ExtensionRegistry registry, long timeoutMillis) {
    this.registry = Objects.requireNonNull(registry, "registry");
    if (timeoutMillis <= 0L || timeoutMillis > CallbackInvoker.MAX_TIMEOUT_MILLIS) {
      throw new IllegalArgumentException(
          "timeoutMillis must be between 1 and " + CallbackInvoker.MAX_TIMEOUT_MILLIS);
    }
    this.timeoutMillis = timeoutMillis;
  }

  /**
   * Runs one snapshot of the registered validators.
   *
   * <p>Every validator of the snapshot runs even after a failure so that all findings are
   * collected; the result is blocked if any of them failed.
   *
   * @param context immutable candidate context, not {@code null}
   * @return the bounded result, never {@code null}
   * @throws NullPointerException if {@code context} is {@code null}
   */
  public ValidatorRunResult run(final ValidationContext context) {
    Objects.requireNonNull(context, "context");
    List<ExtensionRegistry.RegisteredExtension> validators =
        registry.snapshot(ExtensionRegistry.Kind.VALIDATOR);
    List<ValidationFinding> merged = new ArrayList<ValidationFinding>();
    List<ValidatorExecution> executions = new ArrayList<ValidatorExecution>(validators.size());
    boolean blocked = false;
    boolean truncated = false;

    for (ExtensionRegistry.RegisteredExtension registration : validators) {
      final PreDeploymentValidator validator = (PreDeploymentValidator) registration.extension();
      CallbackInvoker.Invocation<ValidationResult> invocation =
          CallbackInvoker.invoke(
              registration.id(),
              new Callable<ValidationResult>() {
                @Override
                public ValidationResult call() {
                  return validator.validate(context);
                }
              },
              timeoutMillis);

      ValidatorOutcome outcome;
      int findingCount = 0;
      boolean validatorHasErrors = false;
      switch (invocation.status()) {
        case COMPLETED:
          ValidationResult result = invocation.value();
          if (result == null) {
            outcome = ValidatorOutcome.THREW;
            truncated |= !merge(merged, failure(registration.id(), "returned null"));
          } else {
            findingCount = result.findings().size();
            validatorHasErrors = result.hasErrors();
            outcome = validatorHasErrors ? ValidatorOutcome.FAILED : ValidatorOutcome.PASSED;
            for (ValidationFinding finding : result.findings()) {
              if (!merge(merged, finding)) {
                truncated = true;
              }
            }
          }
          break;
        case THREW:
          outcome = ValidatorOutcome.THREW;
          truncated |= !merge(merged, failure(registration.id(), "threw an exception"));
          break;
        case TIMED_OUT:
        default:
          outcome = ValidatorOutcome.TIMED_OUT;
          truncated |=
              !merge(
                  merged,
                  failure(registration.id(), "did not complete within " + timeoutMillis + " ms"));
          break;
      }

      if (!outcome.isSuccess() || validatorHasErrors) {
        blocked = true;
      }
      executions.add(new ValidatorExecution(registration.id(), outcome, findingCount));
    }

    return new ValidatorRunResult(merged, executions, blocked, truncated);
  }

  private static boolean merge(List<ValidationFinding> merged, ValidationFinding finding) {
    if (merged.size() >= MAX_MERGED_FINDINGS) {
      return false;
    }
    merged.add(finding);
    return true;
  }

  private static ValidationFinding failure(String id, String reason) {
    return new ValidationFinding(
        ValidationSeverity.ERROR, FAILURE_CODE, "Validator " + id + " " + reason + ".", null);
  }
}
