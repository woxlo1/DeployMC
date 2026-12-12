package io.github.woxlo1.deploymc.core.webhook;

/**
 * Bounded exponential backoff for webhook retries.
 *
 * <p>The master specification bounds a delivery to 5 attempts with exponential backoff up to 1
 * hour. Delays are computed with saturating arithmetic, so a large base delay or attempt number can
 * never overflow into a negative value. Jitter is disabled by default; a supplied {@link Jitter}
 * must be a deterministic function, which keeps tests and replay reproducible.
 */
public final class WebhookRetryPolicy {

  /** Maximum attempts per delivery, shared with {@link WebhookDelivery}. */
  public static final int MAX_ATTEMPTS = WebhookDelivery.MAX_ATTEMPTS;

  /** Maximum backoff, one hour. */
  public static final long MAX_DELAY_MILLIS = 60L * 60L * 1000L;

  /** Default first retry delay. */
  public static final long DEFAULT_BASE_DELAY_MILLIS = 30L * 1000L;

  /** Deterministic delay adjustment. The result is clamped into {@code 0..maxDelayMillis}. */
  public interface Jitter {

    /** Returns the adjusted delay for a failed attempt. */
    long apply(long delayMillis, int attempt);
  }

  private final int maxAttempts;
  private final long baseDelayMillis;
  private final long maxDelayMillis;
  private final Jitter jitter;

  /** Default policy: 5 attempts, 30-second base delay, one-hour cap, no jitter. */
  public WebhookRetryPolicy() {
    this(MAX_ATTEMPTS, DEFAULT_BASE_DELAY_MILLIS, MAX_DELAY_MILLIS, null);
  }

  /** Policy without jitter. */
  public WebhookRetryPolicy(int maxAttempts, long baseDelayMillis, long maxDelayMillis) {
    this(maxAttempts, baseDelayMillis, maxDelayMillis, null);
  }

  /** Fully specified policy. */
  public WebhookRetryPolicy(
      int maxAttempts, long baseDelayMillis, long maxDelayMillis, Jitter jitter) {
    if (maxAttempts < 1 || maxAttempts > MAX_ATTEMPTS) {
      throw new IllegalArgumentException("maxAttempts must be between 1 and " + MAX_ATTEMPTS);
    }
    if (baseDelayMillis < 1) {
      throw new IllegalArgumentException("baseDelayMillis must be positive");
    }
    if (maxDelayMillis < 1 || maxDelayMillis > MAX_DELAY_MILLIS) {
      throw new IllegalArgumentException("maxDelayMillis must be between 1 and one hour");
    }
    this.maxAttempts = maxAttempts;
    this.baseDelayMillis = baseDelayMillis;
    this.maxDelayMillis = maxDelayMillis;
    this.jitter = jitter;
  }

  public int maxAttempts() {
    return maxAttempts;
  }

  public long baseDelayMillis() {
    return baseDelayMillis;
  }

  public long maxDelayMillis() {
    return maxDelayMillis;
  }

  /**
   * Delay before retrying after the given failed attempt, where attempt {@code 1} is the first
   * send. The final attempt has no next delay, so the valid range is {@code 1..maxAttempts - 1}.
   */
  public long nextDelayMillis(int attempt) {
    if (attempt < 1 || attempt >= maxAttempts) {
      throw new IllegalArgumentException("attempt must be between 1 and maxAttempts - 1");
    }
    long delay = baseDelayMillis;
    for (int index = 1; index < attempt; index++) {
      if (delay > maxDelayMillis / 2L) {
        delay = maxDelayMillis;
        break;
      }
      delay *= 2L;
    }
    if (delay > maxDelayMillis) {
      delay = maxDelayMillis;
    }
    if (jitter != null) {
      long adjusted = jitter.apply(delay, attempt);
      if (adjusted < 0L) {
        adjusted = 0L;
      } else if (adjusted > maxDelayMillis) {
        adjusted = maxDelayMillis;
      }
      delay = adjusted;
    }
    return delay;
  }
}
