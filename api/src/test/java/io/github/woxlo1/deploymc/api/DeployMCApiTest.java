package io.github.woxlo1.deploymc.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.woxlo1.deploymc.api.internal.ApiServiceLookup;
import io.github.woxlo1.deploymc.api.internal.ExtensionRegistry;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class DeployMCApiTest {

  @AfterEach
  void clearLookup() {
    ApiServiceLookup.clear();
  }

  @Test
  void reportsUnavailableWhenNoServiceIsRegistered() {
    assertFalse(DeployMCApi.service().isPresent());
  }

  @Test
  void resolvesTheInstalledLookup() {
    final ExtensionRegistry registry = new ExtensionRegistry(TestSupport.serverInfo(), "1.0.0");
    ApiServiceLookup.install(
        new ApiServiceLookup.Lookup() {
          @Override
          public Optional<DeployMCService> find() {
            return Optional.<DeployMCService>of(registry);
          }
        });

    assertSame(registry, DeployMCApi.service().get());
  }

  @Test
  void reportsUnavailableAfterTheLookupIsCleared() {
    ApiServiceLookup.install(
        new ApiServiceLookup.Lookup() {
          @Override
          public Optional<DeployMCService> find() {
            return Optional.<DeployMCService>of(
                new ExtensionRegistry(TestSupport.serverInfo(), "1.0.0"));
          }
        });
    ApiServiceLookup.clear();

    assertFalse(DeployMCApi.service().isPresent());
  }

  @Test
  void doesNotCacheTheServiceAcrossLookups() {
    final ExtensionRegistry first = new ExtensionRegistry(TestSupport.serverInfo(), "1.0.0");
    final ExtensionRegistry second = new ExtensionRegistry(TestSupport.serverInfo(), "1.0.0");
    final AtomicReference<DeployMCService> current = new AtomicReference<DeployMCService>(first);
    ApiServiceLookup.install(
        new ApiServiceLookup.Lookup() {
          @Override
          public Optional<DeployMCService> find() {
            return Optional.ofNullable(current.get());
          }
        });

    assertSame(first, DeployMCApi.service().get());
    current.set(second);
    assertSame(second, DeployMCApi.service().get());
  }

  @Test
  void failsClosedWhenTheLookupThrows() {
    ApiServiceLookup.install(
        new ApiServiceLookup.Lookup() {
          @Override
          public Optional<DeployMCService> find() {
            throw new IllegalStateException("registry unavailable");
          }
        });

    assertFalse(DeployMCApi.service().isPresent());
  }

  @Test
  void failsClosedWhenTheLookupReturnsNull() {
    ApiServiceLookup.install(
        new ApiServiceLookup.Lookup() {
          @Override
          public Optional<DeployMCService> find() {
            return null;
          }
        });

    assertFalse(DeployMCApi.service().isPresent());
  }

  @Test
  void rejectsASecondLookupInstallation() {
    ApiServiceLookup.Lookup lookup =
        new ApiServiceLookup.Lookup() {
          @Override
          public Optional<DeployMCService> find() {
            return Optional.empty();
          }
        };
    ApiServiceLookup.install(lookup);

    assertThrows(IllegalStateException.class, () -> ApiServiceLookup.install(lookup));
  }

  @Test
  void exposesTheV1SurfaceVersion() {
    assertEquals("1.0.0", DeployMCApi.JAVA_API_VERSION);
  }
}
