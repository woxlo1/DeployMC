package io.github.woxlo1.deploymc.platform.bukkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.api.DeployMCApi;
import io.github.woxlo1.deploymc.api.DeployMCService;
import io.github.woxlo1.deploymc.api.PlatformInfo;
import io.github.woxlo1.deploymc.api.ServerInfo;
import io.github.woxlo1.deploymc.api.internal.ApiServiceLookup;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.ServicesManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class PublicApiRuntimeTest {

  private static final ServerInfo SERVER_INFO =
      new ServerInfo(
          "0.1.0",
          "v1",
          new PlatformInfo("Paper", "1.21.1-123", "1.21.1", "21.0.11", "Windows 11"),
          Collections.<String, io.github.woxlo1.deploymc.api.CapabilityState>emptyMap());

  @AfterEach
  void clearLookup() {
    ApiServiceLookup.clear();
  }

  @Test
  void lookupIsUnavailableBeforeStartup() {
    assertFalse(DeployMCApi.service().isPresent());
  }

  @Test
  void registersTheServiceAndResolvesItThroughTheLookup() {
    FakeServicesManager services = new FakeServicesManager();

    PublicApiRuntime runtime = PublicApiRuntime.start(services, null, SERVER_INFO, "1.0.0");

    DeployMCService registered = services.load(DeployMCService.class);
    assertTrue(registered != null);
    assertSame(registered, DeployMCApi.service().get());
    assertSame(SERVER_INFO, registered.serverInfo());
    assertEquals("1.0.0", registered.javaApiVersion());

    runtime.close();

    assertNull(services.load(DeployMCService.class));
    assertFalse(DeployMCApi.service().isPresent());
  }

  @Test
  void failsClosedWhenAServiceIsAlreadyRegistered() {
    FakeServicesManager services = new FakeServicesManager();
    DeployMCService existing =
        new io.github.woxlo1.deploymc.api.internal.ExtensionRegistry(SERVER_INFO, "0.9.0");
    services.register(DeployMCService.class, existing, null, ServicePriority.Normal);

    PublicApiRuntime.StartupFailure failure =
        assertThrows(
            PublicApiRuntime.StartupFailure.class,
            () -> PublicApiRuntime.start(services, null, SERVER_INFO, "1.0.0"));

    assertEquals("already-registered", failure.reasonCode());
    assertSame(existing, services.load(DeployMCService.class));
    assertFalse(DeployMCApi.service().isPresent());
  }

  @Test
  void closeIsIdempotentAndAllowsARestart() {
    FakeServicesManager services = new FakeServicesManager();
    PublicApiRuntime first = PublicApiRuntime.start(services, null, SERVER_INFO, "1.0.0");

    first.close();
    first.close();

    PublicApiRuntime second = PublicApiRuntime.start(services, null, SERVER_INFO, "1.0.0");
    assertTrue(DeployMCApi.service().isPresent());
    second.close();
  }

  private static final class FakeServicesManager implements ServicesManager {

    private final Map<Class<?>, Object> providers = new LinkedHashMap<Class<?>, Object>();

    @Override
    public <T> void register(
        Class<T> service, T provider, Plugin plugin, ServicePriority priority) {
      if (providers.containsKey(service)) {
        throw new IllegalStateException("already registered");
      }
      providers.put(service, provider);
    }

    @Override
    public void unregisterAll(Plugin plugin) {
      providers.clear();
    }

    @Override
    public void unregister(Class<?> service, Object provider) {
      if (providers.get(service) == provider) {
        providers.remove(service);
      }
    }

    @Override
    public void unregister(Object provider) {
      providers.values().remove(provider);
    }

    @Override
    public <T> T load(Class<T> service) {
      return service.cast(providers.get(service));
    }

    @Override
    public <T> RegisteredServiceProvider<T> getRegistration(Class<T> service) {
      throw new UnsupportedOperationException();
    }

    @Override
    public List<RegisteredServiceProvider<?>> getRegistrations(Plugin plugin) {
      throw new UnsupportedOperationException();
    }

    @Override
    public <T> Collection<RegisteredServiceProvider<T>> getRegistrations(Class<T> service) {
      throw new UnsupportedOperationException();
    }

    @Override
    public Collection<Class<?>> getKnownServices() {
      return Collections.unmodifiableSet(providers.keySet());
    }

    @Override
    public <T> boolean isProvidedFor(Class<T> service) {
      return providers.containsKey(service);
    }
  }
}
