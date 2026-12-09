package io.github.woxlo1.deploymc.core.console;

/** Closed command execution outcome. Only EXECUTED and SCHEDULED are successful dispatch. */
public enum CommandOutcome {
  EXECUTED,
  SCHEDULED,
  FAILED,
  DENIED,
  UNSAFE,
  RATE_LIMITED,
  CONFIRMATION_REQUIRED,
  CONFIRMATION_INVALID,
  INVALID;

  public boolean success() {
    return this == EXECUTED || this == SCHEDULED;
  }
}
