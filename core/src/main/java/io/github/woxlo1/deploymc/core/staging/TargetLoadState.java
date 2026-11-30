package io.github.woxlo1.deploymc.core.staging;

/** Host-observed load state of the target artifact. */
public enum TargetLoadState {
  LOADED("loaded"),
  UNLOADED("unloaded"),
  UNKNOWN("unknown");

  private final String wire;

  TargetLoadState(String wire) {
    this.wire = wire;
  }

  public String wire() {
    return wire;
  }
}
