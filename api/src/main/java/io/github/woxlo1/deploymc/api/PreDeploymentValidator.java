package io.github.woxlo1.deploymc.api;

/**
 * Validates one candidate deployment before it is applied.
 *
 * <p>Validators run in registration order on a bounded worker, never on the server main thread, and
 * each receives an independent immutable context. A validator must return promptly and must not
 * block on a network call, a main-thread task, or the deployment lock.
 *
 * <p>An {@link ValidationResult} containing an {@link ValidationSeverity#ERROR} blocks the
 * deployment. Returning {@code null} or throwing is treated as one error with code {@code
 * api.validator-failed}.
 *
 * @since 1.0.0
 */
@FunctionalInterface
public interface PreDeploymentValidator {

  /**
   * Validates the candidate deployment.
   *
   * @param context immutable snapshot of the candidate, never {@code null}
   * @return findings; never return {@code null} in a correct implementation
   * @since 1.0.0
   */
  ValidationResult validate(ValidationContext context);
}
