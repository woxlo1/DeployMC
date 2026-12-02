package io.github.woxlo1.deploymc.core.bundle;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;

/** One bounded health check declaration. No check is executed by this package. */
public final class BundleHealthCheck {

  private final BundleHealthCheckKind kind;
  private final long timeoutSeconds;

  private BundleHealthCheck(BundleHealthCheckKind kind, long timeoutSeconds) {
    this.kind = kind;
    this.timeoutSeconds = timeoutSeconds;
  }

  public static BundleHealthCheck of(BundleHealthCheckKind kind, long timeoutSeconds)
      throws DeploymentException {
    if (kind == null
        || timeoutSeconds < 0L
        || timeoutSeconds > BundleLimits.MAX_HEALTH_CHECK_TIMEOUT_SECONDS) {
      throw BundleLimits.invalid("health check");
    }
    return new BundleHealthCheck(kind, timeoutSeconds);
  }

  public BundleHealthCheckKind kind() {
    return kind;
  }

  public long timeoutSeconds() {
    return timeoutSeconds;
  }
}
