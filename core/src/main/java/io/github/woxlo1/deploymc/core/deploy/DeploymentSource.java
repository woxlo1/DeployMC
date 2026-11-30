package io.github.woxlo1.deploymc.core.deploy;

/** Closed request-source registry for deployment transactions. */
public enum DeploymentSource {
  UI("ui"),
  API("api"),
  CLI("cli"),
  ACTION("action"),
  SYSTEM("system");

  private final String wire;

  DeploymentSource(String wire) {
    this.wire = wire;
  }

  public String wire() {
    return wire;
  }

  public static DeploymentSource parse(String value) {
    for (DeploymentSource source : values()) {
      if (source.wire.equals(value)) {
        return source;
      }
    }
    return null;
  }
}
