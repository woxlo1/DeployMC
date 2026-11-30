package io.github.woxlo1.deploymc.core.staging;

/** Closed application strategies from the WP-5.3 decision table. */
public enum ApplicationStrategy {
  UPDATE_FOLDER("UPDATE_FOLDER", false, true),
  RESTART_TIME_SWAP("RESTART_TIME_SWAP", false, true),
  DIRECT_UNLOADED("DIRECT_UNLOADED", true, false),
  REFUSE("REFUSE", false, false);

  private final String wire;
  private final boolean directWrite;
  private final boolean requiresRestart;

  ApplicationStrategy(String wire, boolean directWrite, boolean requiresRestart) {
    this.wire = wire;
    this.directWrite = directWrite;
    this.requiresRestart = requiresRestart;
  }

  public String wire() {
    return wire;
  }

  public boolean directWrite() {
    return directWrite;
  }

  public boolean requiresRestart() {
    return requiresRestart;
  }
}
