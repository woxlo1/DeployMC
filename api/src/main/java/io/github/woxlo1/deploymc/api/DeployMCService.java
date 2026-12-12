package io.github.woxlo1.deploymc.api;

import io.github.woxlo1.deploymc.api.schema.ConfigSchema;

/**
 * Service registered by DeployMC for other plugins running in the same server.
 *
 * <p>Consumers obtain the service from the platform service registry (for Bukkit, {@code
 * org.bukkit.plugin.ServicesManager}) or through {@link DeployMCApi#service()}. They never
 * construct an implementation. Implementations are thread-safe; registration may happen during
 * plugin enable and callbacks may run on bounded worker threads.
 *
 * <p>The service is a convenience for in-process plugins. It is not a second transport and does not
 * bypass authentication, authorization, the sandbox resolver, or audit recording.
 *
 * @since 1.0.0
 */
public interface DeployMCService {

  /**
   * Returns an immutable snapshot of the current server information.
   *
   * @return the information, never {@code null}
   * @since 1.0.0
   */
  ServerInfo serverInfo();

  /**
   * Returns the semantic version of this Java API artifact.
   *
   * <p>This is independent of the product version and of the HTTP API version reported by {@link
   * ServerInfo#apiVersion()}.
   *
   * @return the version, never {@code null}
   * @since 1.0.0
   */
  String javaApiVersion();

  /**
   * Registers one pre-deployment validator.
   *
   * @param id non-empty id, at most {@link ApiRegistration#MAX_ID_LENGTH} characters, unique among
   *     validators
   * @param validator validator, not {@code null}
   * @return an idempotent handle owned by the caller, never {@code null}
   * @throws NullPointerException if an argument is {@code null}
   * @throws IllegalArgumentException if the id is empty, too long, or already registered for this
   *     kind
   * @throws IllegalStateException if the service is closed or the per-kind bound is reached
   * @since 1.0.0
   */
  ApiRegistration registerPreDeploymentValidator(String id, PreDeploymentValidator validator);

  /**
   * Registers one post-deployment hook.
   *
   * @param id non-empty id, at most {@link ApiRegistration#MAX_ID_LENGTH} characters, unique among
   *     hooks
   * @param hook hook, not {@code null}
   * @return an idempotent handle owned by the caller, never {@code null}
   * @throws NullPointerException if an argument is {@code null}
   * @throws IllegalArgumentException if the id is empty, too long, or already registered for this
   *     kind
   * @throws IllegalStateException if the service is closed or the per-kind bound is reached
   * @since 1.0.0
   */
  ApiRegistration registerPostDeploymentHook(String id, PostDeploymentHook hook);

  /**
   * Registers one configuration schema.
   *
   * @param schema schema with a namespaced id and a bounded root, not {@code null}
   * @return an idempotent handle owned by the caller, never {@code null}
   * @throws NullPointerException if {@code schema} is {@code null}
   * @throws IllegalArgumentException if the id is invalid or already registered, or the root is
   *     missing or too deep
   * @throws IllegalStateException if the service is closed or the per-kind bound is reached
   * @since 1.0.0
   */
  ApiRegistration registerConfigSchema(ConfigSchema schema);

  /**
   * Subscribes one event consumer with a filter.
   *
   * @param id non-empty id, at most {@link ApiRegistration#MAX_ID_LENGTH} characters, unique among
   *     subscriptions
   * @param filter filter, not {@code null}
   * @param consumer consumer, not {@code null}
   * @return an idempotent handle owned by the caller, never {@code null}
   * @throws NullPointerException if an argument is {@code null}
   * @throws IllegalArgumentException if the id is empty, too long, or already registered for this
   *     kind
   * @throws IllegalStateException if the service is closed or the per-kind bound is reached
   * @since 1.0.0
   */
  ApiRegistration subscribe(String id, EventFilter filter, EventConsumer consumer);
}
