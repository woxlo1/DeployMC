package io.github.woxlo1.deploymc.api;

/**
 * State of a platform capability.
 *
 * <p>A capability describes a runtime feature that may be available, unavailable, or not yet
 * determined on the current platform. Clients must degrade gracefully when a capability is not
 * available and must never assume that an unknown capability is available.
 *
 * @since 1.0.0
 */
public enum CapabilityState {
  /** The capability is present and usable on this platform. */
  AVAILABLE,
  /** The platform reported that the capability is absent. */
  UNAVAILABLE,
  /** The platform did not report the capability; treat it as unavailable. */
  UNKNOWN;

  /**
   * Returns whether the capability is available.
   *
   * @return {@code true} only for {@link #AVAILABLE}
   * @since 1.0.0
   */
  public boolean isAvailable() {
    return this == AVAILABLE;
  }
}
