package io.github.woxlo1.deploymc.api;

/**
 * Observes one finished deployment.
 *
 * <p>Hooks observe only; they cannot veto a completed deployment. They run at most once per
 * outcome, may run concurrently for different deployments, and must tolerate duplicate delivery
 * after a restart. Idempotency is the hook's responsibility, keyed by {@link
 * DeploymentOutcome#deploymentId()} and {@link DeploymentOutcome#state()}. A hook must return
 * promptly and must not block on a network call, a main-thread task, or the deployment lock. An
 * exception is isolated and recorded; it does not roll back an already committed deployment.
 *
 * @since 1.0.0
 */
@FunctionalInterface
public interface PostDeploymentHook {

  /**
   * Observes a finished deployment.
   *
   * @param outcome immutable outcome, never {@code null}
   * @since 1.0.0
   */
  void afterDeployment(DeploymentOutcome outcome);
}
