package io.github.woxlo1.deploymc.core.verification;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** Immutable bounded local HTTP response evidence. */
public final class HttpProbeResult {
  private final int status;
  private final String body;
  private final boolean truncated;
  private final boolean responseComplete;

  public HttpProbeResult(int status, String body, boolean truncated, boolean responseComplete) {
    this.status = status;
    this.body = Objects.requireNonNull(body, "body");
    if (this.body.getBytes(StandardCharsets.UTF_8).length
        > VerificationLimits.MAX_HTTP_RESPONSE_LENGTH) {
      throw new VerificationException("verification.output-truncated");
    }
    this.truncated = truncated;
    this.responseComplete = responseComplete;
  }

  public int status() {
    return status;
  }

  public String body() {
    return body;
  }

  public boolean truncated() {
    return truncated;
  }

  public boolean responseComplete() {
    return responseComplete;
  }
}
