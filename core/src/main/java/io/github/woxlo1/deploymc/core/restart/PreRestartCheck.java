package io.github.woxlo1.deploymc.core.restart;

/** Closed optional pre-restart checks. */
public enum PreRestartCheck {
  NO_CRITICAL_TASKS("no-critical-tasks"),
  MINIMUM_INTERVAL("minimum-interval");

  private final String wire;

  PreRestartCheck(String wire) {
    this.wire = wire;
  }

  public String wire() {
    return wire;
  }

  public static PreRestartCheck parse(String value) {
    for (PreRestartCheck check : values()) {
      if (check.wire.equals(value)) {
        return check;
      }
    }
    return null;
  }
}
