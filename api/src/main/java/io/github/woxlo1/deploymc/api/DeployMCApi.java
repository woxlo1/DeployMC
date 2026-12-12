package io.github.woxlo1.deploymc.api;

import io.github.woxlo1.deploymc.api.internal.ApiServiceLookup;
import java.util.Optional;

/**
 * Convenience static accessor for the registered {@link DeployMCService}.
 *
 * <p>The accessor delegates to the platform service registry. It never creates an implementation,
 * never caches a service across reloads or restarts, and is not a second registration mechanism.
 * The preferred documented lookup is the platform registry itself; this accessor is a shorter
 * alternative.
 *
 * @since 1.0.0
 */
public final class DeployMCApi {

  /** Semantic version of the v1 Java API surface. */
  public static final String JAVA_API_VERSION = "1.0.0";

  private DeployMCApi() {}

  /**
   * Resolves the currently registered service.
   *
   * <p>Returns {@link Optional#empty()} when DeployMC is absent, disabled, failed to start, or
   * still starting. It never returns {@code null}, never throws for absence, and never returns a
   * placeholder implementation.
   *
   * @return the registered service, or empty
   * @since 1.0.0
   */
  public static Optional<DeployMCService> service() {
    return ApiServiceLookup.service();
  }
}
