package io.github.woxlo1.deploymc.core.bundle;

/** Closed health-check vocabulary. Execution belongs to WP-5.6. */
public enum BundleHealthCheckKind {
  PLUGIN_ENABLED("PLUGIN_ENABLED"),
  SERVER_READY("SERVER_READY"),
  NO_ATTRIBUTED_EXCEPTION("NO_ATTRIBUTED_EXCEPTION");

  private final String wire;

  BundleHealthCheckKind(String wire) {
    this.wire = wire;
  }

  public String wire() {
    return wire;
  }

  public static BundleHealthCheckKind parse(String value) {
    for (BundleHealthCheckKind kind : values()) {
      if (kind.wire.equals(value)) {
        return kind;
      }
    }
    return null;
  }
}
