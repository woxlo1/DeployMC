package io.github.woxlo1.deploymc.core.webhook;

/**
 * Host-supplied transport for one webhook delivery attempt.
 *
 * <p>This stage defines the boundary only; no network client lives in {@code core}. The dispatcher
 * calls the signed overload with the {@code X-DeployMC-Signature} header value, the bounded
 * 10-second timeout, and the exact payload bytes. The abstract method stays minimal so a lambda is
 * still a valid sender, but a sender that implements only it cannot transmit the signature and must
 * add its own authentication.
 */
@FunctionalInterface
public interface WebhookSender {

  /** Sends one bounded attempt and reports its closed outcome. */
  SendResult send(WebhookTarget target, byte[] body, int timeoutMillis);

  /**
   * Sends one signed attempt. The default delegates to {@link #send(WebhookTarget, byte[], int)}
   * and drops the signature header; override it to send {@link WebhookSignature#HEADER} as a
   * header.
   */
  default SendResult send(
      WebhookTarget target, byte[] body, String signatureHeader, int timeoutMillis) {
    return send(target, body, timeoutMillis);
  }
}
