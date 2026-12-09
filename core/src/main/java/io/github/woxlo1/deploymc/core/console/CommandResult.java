package io.github.woxlo1.deploymc.core.console;

/** Bounded command result. Detail never repeats the raw command. */
public final class CommandResult {

  public static final int MAX_DETAIL_CHARS = 256;

  private final CommandOutcome outcome;
  private final String detail;
  private final String confirmationToken;

  private CommandResult(CommandOutcome outcome, String detail, String confirmationToken) {
    this.outcome = outcome;
    this.detail = bounded(detail);
    this.confirmationToken = confirmationToken;
  }

  public static CommandResult of(CommandOutcome outcome, String detail) {
    return new CommandResult(outcome, detail, null);
  }

  public static CommandResult confirmationRequired(String token) {
    return new CommandResult(CommandOutcome.CONFIRMATION_REQUIRED, "confirmation required", token);
  }

  public CommandOutcome outcome() {
    return outcome;
  }

  public String detail() {
    return detail;
  }

  public String confirmationToken() {
    return confirmationToken;
  }

  private static String bounded(String value) {
    if (value == null) {
      return "";
    }
    if (value.length() <= MAX_DETAIL_CHARS) {
      return value;
    }
    return value.substring(0, MAX_DETAIL_CHARS);
  }
}
