package io.github.woxlo1.deploymc.core.webhook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class WebhookRetryPolicyTest {

  @Test
  void defaultPolicyIsBoundedToFiveAttemptsAndOneHour() {
    WebhookRetryPolicy policy = new WebhookRetryPolicy();
    assertEquals(5, policy.maxAttempts());
    assertEquals(WebhookRetryPolicy.MAX_DELAY_MILLIS, policy.maxDelayMillis());
    assertEquals(30_000L, policy.nextDelayMillis(1));
    assertEquals(60_000L, policy.nextDelayMillis(2));
    assertEquals(120_000L, policy.nextDelayMillis(3));
    assertEquals(240_000L, policy.nextDelayMillis(4));
  }

  @Test
  void delaysGrowExponentiallyAndCapAtTheMaximum() {
    WebhookRetryPolicy policy =
        new WebhookRetryPolicy(5, 20L * 60L * 1000L, WebhookRetryPolicy.MAX_DELAY_MILLIS);
    assertEquals(20L * 60L * 1000L, policy.nextDelayMillis(1));
    assertEquals(40L * 60L * 1000L, policy.nextDelayMillis(2));
    assertEquals(WebhookRetryPolicy.MAX_DELAY_MILLIS, policy.nextDelayMillis(3));
    assertEquals(WebhookRetryPolicy.MAX_DELAY_MILLIS, policy.nextDelayMillis(4));
  }

  @Test
  void saturatesInsteadOfOverflowing() {
    WebhookRetryPolicy policy = new WebhookRetryPolicy(5, Long.MAX_VALUE, 3_600_000L);
    assertEquals(3_600_000L, policy.nextDelayMillis(1));
    assertEquals(3_600_000L, policy.nextDelayMillis(2));
    assertEquals(3_600_000L, policy.nextDelayMillis(4));
  }

  @Test
  void deterministicJitterIsAppliedAndClamped() {
    WebhookRetryPolicy policy =
        new WebhookRetryPolicy(
            5,
            1_000L,
            3_600_000L,
            new WebhookRetryPolicy.Jitter() {
              @Override
              public long apply(long delayMillis, int attempt) {
                return delayMillis + attempt;
              }
            });
    assertEquals(1_001L, policy.nextDelayMillis(1));
    assertEquals(2_002L, policy.nextDelayMillis(2));

    WebhookRetryPolicy clamped =
        new WebhookRetryPolicy(
            5,
            1_000L,
            3_600_000L,
            new WebhookRetryPolicy.Jitter() {
              @Override
              public long apply(long delayMillis, int attempt) {
                return attempt == 1 ? Long.MAX_VALUE : -1L;
              }
            });
    assertEquals(3_600_000L, clamped.nextDelayMillis(1));
    assertEquals(0L, clamped.nextDelayMillis(2));
  }

  @Test
  void rejectsAttemptsOutsideTheRetryableRange() {
    WebhookRetryPolicy policy = new WebhookRetryPolicy(5, 1_000L, 3_600_000L);
    assertThrows(IllegalArgumentException.class, () -> policy.nextDelayMillis(0));
    assertThrows(IllegalArgumentException.class, () -> policy.nextDelayMillis(5));
    assertThrows(IllegalArgumentException.class, () -> policy.nextDelayMillis(6));

    WebhookRetryPolicy singleAttempt = new WebhookRetryPolicy(1, 1_000L, 3_600_000L);
    assertThrows(IllegalArgumentException.class, () -> singleAttempt.nextDelayMillis(1));
  }

  @Test
  void rejectsOutOfBoundsConfiguration() {
    assertThrows(
        IllegalArgumentException.class, () -> new WebhookRetryPolicy(0, 1_000L, 3_600_000L));
    assertThrows(
        IllegalArgumentException.class, () -> new WebhookRetryPolicy(6, 1_000L, 3_600_000L));
    assertThrows(IllegalArgumentException.class, () -> new WebhookRetryPolicy(5, 0L, 3_600_000L));
    assertThrows(IllegalArgumentException.class, () -> new WebhookRetryPolicy(5, 1_000L, 0L));
    assertThrows(
        IllegalArgumentException.class,
        () -> new WebhookRetryPolicy(5, 1_000L, WebhookRetryPolicy.MAX_DELAY_MILLIS + 1L));
  }
}
