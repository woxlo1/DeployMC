package io.github.woxlo1.deploymc.core.verification;

/** Host-configured command; never constructed from target-file content. */
public final class CommandInvocation {
  private final String command;
  private final long timeoutMillis;

  public CommandInvocation(String command, long timeoutMillis) {
    this.command = command;
    this.timeoutMillis = timeoutMillis;
  }

  public String command() {
    return command;
  }

  public long timeoutMillis() {
    return timeoutMillis;
  }
}
