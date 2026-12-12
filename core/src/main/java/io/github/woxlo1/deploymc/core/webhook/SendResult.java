package io.github.woxlo1.deploymc.core.webhook;

/**
 * Immutable bounded outcome of one webhook delivery attempt.
 *
 * <p>The outcome is a closed set and the HTTP status is bounded to {@code 0..599}; {@code 0} means
 * no status was received. The sender classifies the outcome, so the dispatcher never has to guess
 * whether a status is retryable: only {@link Outcome#FAILED} and {@link Outcome#TIMEOUT} are.
 */
public final class SendResult {

  /** Closed delivery outcomes. */
  public enum Outcome {
    DELIVERED,
    REJECTED,
    FAILED,
    TIMEOUT
  }

  private final Outcome outcome;
  private final int statusCode;

  private SendResult(Outcome outcome, int statusCode) {
    this.outcome = outcome;
    this.statusCode = statusCode;
  }

  /** The target accepted the delivery. */
  public static SendResult delivered(int statusCode) {
    return new SendResult(Outcome.DELIVERED, requireStatusCode(statusCode));
  }

  /** The target rejected the delivery; retrying cannot succeed. */
  public static SendResult rejected(int statusCode) {
    return new SendResult(Outcome.REJECTED, requireStatusCode(statusCode));
  }

  /** The attempt failed transiently and may be retried. */
  public static SendResult failed(int statusCode) {
    return new SendResult(Outcome.FAILED, requireStatusCode(statusCode));
  }

  /** The attempt exceeded the timeout and may be retried. */
  public static SendResult timeout() {
    return new SendResult(Outcome.TIMEOUT, 0);
  }

  public Outcome outcome() {
    return outcome;
  }

  public int statusCode() {
    return statusCode;
  }

  /** True when a later attempt is allowed to succeed. */
  public boolean retryable() {
    return outcome == Outcome.FAILED || outcome == Outcome.TIMEOUT;
  }

  @Override
  public String toString() {
    return "SendResult{outcome=" + outcome + ", statusCode=" + statusCode + "}";
  }

  private static int requireStatusCode(int statusCode) {
    if (statusCode < 0 || statusCode > 599) {
      throw new IllegalArgumentException("status code must be between 0 and 599");
    }
    return statusCode;
  }
}
