package io.github.woxlo1.deploymc.platform.bukkit;

import io.github.woxlo1.deploymc.api.DeployMCService;
import io.github.woxlo1.deploymc.api.ServerInfo;
import io.github.woxlo1.deploymc.api.internal.ApiServiceLookup;
import io.github.woxlo1.deploymc.api.internal.ExtensionRegistry;
import java.util.Objects;
import java.util.Optional;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.ServicesManager;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Registers the public Java API service with the Bukkit service registry and installs the static
 * accessor lookup.
 *
 * <p>The runtime registers exactly one {@link DeployMCService} and fails closed when one already
 * exists. It never exposes server internals to consumers.
 */
final class PublicApiRuntime implements AutoCloseable {

  /** Closed startup failure reason. */
  static final class StartupFailure extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String reasonCode;

    StartupFailure(String reasonCode) {
      super(reasonCode);
      this.reasonCode = reasonCode;
    }

    String reasonCode() {
      return reasonCode;
    }
  }

  private final ServicesManager services;
  private final ExtensionRegistry service;

  private PublicApiRuntime(ServicesManager services, ExtensionRegistry service) {
    this.services = services;
    this.service = service;
  }

  static PublicApiRuntime start(JavaPlugin plugin, ServerInfo serverInfo, String javaApiVersion) {
    Objects.requireNonNull(plugin, "plugin");
    return start(plugin.getServer().getServicesManager(), plugin, serverInfo, javaApiVersion);
  }

  static PublicApiRuntime start(
      ServicesManager services, Plugin plugin, ServerInfo serverInfo, String javaApiVersion) {
    Objects.requireNonNull(services, "services");
    Objects.requireNonNull(serverInfo, "serverInfo");
    if (services.load(DeployMCService.class) != null) {
      throw new StartupFailure("already-registered");
    }
    final ExtensionRegistry registry = new ExtensionRegistry(serverInfo, javaApiVersion);
    try {
      services.register(DeployMCService.class, registry, plugin, ServicePriority.Normal);
    } catch (RuntimeException failure) {
      registry.close();
      throw new StartupFailure("registration-failed");
    }
    try {
      ApiServiceLookup.install(
          new ApiServiceLookup.Lookup() {
            @Override
            public Optional<DeployMCService> find() {
              return Optional.ofNullable(services.load(DeployMCService.class));
            }
          });
    } catch (RuntimeException failure) {
      services.unregister(DeployMCService.class, registry);
      registry.close();
      throw new StartupFailure("lookup-install-failed");
    }
    return new PublicApiRuntime(services, registry);
  }

  @Override
  public void close() {
    ApiServiceLookup.clear();
    try {
      services.unregister(DeployMCService.class, service);
    } finally {
      service.close();
    }
  }
}
