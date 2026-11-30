package io.github.woxlo1.deploymc.core.staging;

/** Closed capability state supplied by the host, never inferred from platform identity. */
public enum CapabilityState {
  AVAILABLE("available"),
  UNAVAILABLE("unavailable"),
  UNKNOWN("unknown");

  private final String wire;

  CapabilityState(String wire) {
    this.wire = wire;
  }

  public String wire() {
    return wire;
  }

  public boolean available() {
    return this == AVAILABLE;
  }
}
