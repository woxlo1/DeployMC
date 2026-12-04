package io.github.woxlo1.deploymc.core.verification;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** Immutable bounded command evidence. Dispatch alone is not output proof. */
public final class CommandOutput {
  private final boolean completionKnown;
  private final boolean successKnown;
  private final boolean success;
  private final boolean outputComplete;
  private final boolean correlationKnown;
  private final boolean outputSupported;
  private final boolean truncated;
  private final String output;

  public CommandOutput(
      boolean completionKnown,
      boolean successKnown,
      boolean success,
      boolean outputComplete,
      boolean correlationKnown,
      boolean outputSupported,
      boolean truncated,
      String output) {
    this.completionKnown = completionKnown;
    this.successKnown = successKnown;
    this.success = success;
    this.outputComplete = outputComplete;
    this.correlationKnown = correlationKnown;
    this.outputSupported = outputSupported;
    this.truncated = truncated;
    this.output = Objects.requireNonNull(output, "output");
    if (this.output.getBytes(StandardCharsets.UTF_8).length
        > VerificationLimits.MAX_CONSOLE_OUTPUT_LENGTH) {
      throw new VerificationException("verification.output-truncated");
    }
  }

  public boolean completionKnown() {
    return completionKnown;
  }

  public boolean successKnown() {
    return successKnown;
  }

  public boolean success() {
    return success;
  }

  public boolean outputComplete() {
    return outputComplete;
  }

  public boolean correlationKnown() {
    return correlationKnown;
  }

  public boolean outputSupported() {
    return outputSupported;
  }

  public boolean truncated() {
    return truncated;
  }

  public String output() {
    return output;
  }
}
