package io.github.woxlo1.deploymc.core.restart;

/** Closed restart modes from WP-5.5. */
public enum RestartMode {
  SHUTDOWN_ONLY("shutdown-only"),
  SPIGOT_RESTART_SCRIPT("spigot-restart-script"),
  NONE("none");

  private final String wire;

  RestartMode(String wire) {
    this.wire = wire;
  }

  public String wire() {
    return wire;
  }

  public static RestartMode parse(String value) {
    for (RestartMode mode : values()) {
      if (mode.wire.equals(value)) {
        return mode;
      }
    }
    return null;
  }
}
