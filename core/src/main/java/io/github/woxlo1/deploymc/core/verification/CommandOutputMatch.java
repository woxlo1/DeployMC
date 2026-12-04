package io.github.woxlo1.deploymc.core.verification;

/** Closed matching mode for bounded console output. */
public enum CommandOutputMatch {
  EXACT("EXACT"),
  REGEX("REGEX");

  private final String wire;

  CommandOutputMatch(String wire) {
    this.wire = wire;
  }

  public String wire() {
    return wire;
  }

  public static CommandOutputMatch parse(String value) {
    for (CommandOutputMatch match : values()) {
      if (match.wire.equals(value)) {
        return match;
      }
    }
    return null;
  }
}
