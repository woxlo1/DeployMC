package io.github.woxlo1.deploymc.example;

import io.github.woxlo1.deploymc.api.DeployMCService;

/**
 * Minimal stand-in for a platform service registry.
 *
 * <p>A real plugin obtains the service from its platform registry first. On Bukkit-family platforms
 * that registry is {@code org.bukkit.plugin.ServicesManager}; a consumer adapts its {@code
 * load(DeployMCService.class)} call to this interface. The abstraction keeps this sample free of
 * any platform dependency while still demonstrating the required absent-service handling.
 *
 * @since 1.0.0
 */
@FunctionalInterface
public interface ServiceRegistry {

  /**
   * Finds the registered service.
   *
   * @return the service, or {@code null} when DeployMC is absent, disabled, or still starting
   */
  DeployMCService findService();
}
