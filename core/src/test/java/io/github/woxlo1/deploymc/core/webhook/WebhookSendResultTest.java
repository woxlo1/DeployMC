package io.github.woxlo1.deploymc.core.webhook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WebhookSendResultTest {

  @Test
  void keepsTheOutcomeAndStatusInBounds() {
    assertEquals(SendResult.Outcome.DELIVERED, SendResult.delivered(204).outcome());
    assertEquals(204, SendResult.delivered(204).statusCode());
    assertEquals(SendResult.Outcome.REJECTED, SendResult.rejected(403).outcome());
    assertEquals(SendResult.Outcome.FAILED, SendResult.failed(503).outcome());
    assertEquals(SendResult.Outcome.TIMEOUT, SendResult.timeout().outcome());
    assertEquals(0, SendResult.timeout().statusCode());
  }

  @Test
  void onlyFailedAndTimeoutAreRetryable() {
    assertFalse(SendResult.delivered(200).retryable());
    assertFalse(SendResult.rejected(400).retryable());
    assertTrue(SendResult.failed(500).retryable());
    assertTrue(SendResult.timeout().retryable());
  }

  @Test
  void rejectsStatusCodesOutsideZeroTo599() {
    assertThrows(IllegalArgumentException.class, () -> SendResult.delivered(-1));
    assertThrows(IllegalArgumentException.class, () -> SendResult.rejected(600));
    assertThrows(IllegalArgumentException.class, () -> SendResult.failed(Integer.MAX_VALUE));
    assertEquals(0, SendResult.failed(0).statusCode());
    assertEquals(599, SendResult.rejected(599).statusCode());
  }
}
