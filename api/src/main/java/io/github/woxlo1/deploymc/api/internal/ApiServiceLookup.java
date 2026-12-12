package io.github.woxlo1.deploymc.api.internal;

import io.github.woxlo1.deploymc.api.DeployMCService;
import java.util.Objects;
import java.util.Optional;

/**
 * Mutable holder for the platform service lookup used by the public static accessor.
 *
 * <p>This class is an implementation detail for platform adapters. It is excluded from Javadoc and
 * from the binary-compatibility gate. A lookup is installed once during plugin startup and cleared
 * during shutdown; it never caches a service instance.
 */
public final class ApiServiceLookup {

  /** Resolves the currently registered service from the platform registry. */
  public interface Lookup {

    /** Returns the registered service, or {@link Optional#empty()} when none is registered. */
    Optional<DeployMCService> find();
  }

  private static final Lookup UNAVAILABLE =
      new Lookup() {
        @Override
        public Optional<DeployMCService> find() {
          return Optional.empty();
        }
      };

  private static volatile Lookup current = UNAVAILABLE;

  private ApiServiceLookup() {}

  /**
   * Resolves the service through the installed lookup. Absence, a broken lookup, or a lookup that
   * returns {@code null} all produce {@link Optional#empty()}.
   */
  public static Optional<DeployMCService> service() {
    Lookup lookup = current;
    try {
      Optional<DeployMCService> found = lookup.find();
      return found == null ? Optional.<DeployMCService>empty() : found;
    } catch (RuntimeException failure) {
      return Optional.empty();
    }
  }

  /**
   * Installs the platform lookup. Only one lookup may be installed at a time; startup must clear
   * the previous one during shutdown.
   *
   * @throws IllegalStateException when a lookup is already installed
   */
  public static void install(Lookup lookup) {
    Objects.requireNonNull(lookup, "lookup");
    synchronized (ApiServiceLookup.class) {
      if (current != UNAVAILABLE) {
        throw new IllegalStateException("a service lookup is already installed");
      }
      current = lookup;
    }
  }

  /** Removes the installed lookup. Safe to call when none is installed. */
  public static void clear() {
    synchronized (ApiServiceLookup.class) {
      current = UNAVAILABLE;
    }
  }
}
