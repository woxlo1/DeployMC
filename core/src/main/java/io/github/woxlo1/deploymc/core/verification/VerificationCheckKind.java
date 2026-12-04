package io.github.woxlo1.deploymc.core.verification;

/** Closed WP-5.6 verification kinds; no unknown or custom bundle kind is accepted. */
public enum VerificationCheckKind {
  PLUGIN_ENABLED("PLUGIN_ENABLED"),
  SERVER_READY("SERVER_READY"),
  NO_ATTRIBUTED_EXCEPTION("NO_ATTRIBUTED_EXCEPTION"),
  LOG_REGEX_MUST_APPEAR("LOG_REGEX_MUST_APPEAR"),
  LOG_REGEX_MUST_NOT_APPEAR("LOG_REGEX_MUST_NOT_APPEAR"),
  CONSOLE_COMMAND_OUTPUT("CONSOLE_COMMAND_OUTPUT"),
  HTTP_PROBE("HTTP_PROBE");

  private final String wire;

  VerificationCheckKind(String wire) {
    this.wire = wire;
  }

  public String wire() {
    return wire;
  }

  public static VerificationCheckKind parse(String value) {
    for (VerificationCheckKind kind : values()) {
      if (kind.wire.equals(value)) {
        return kind;
      }
    }
    return null;
  }
}
