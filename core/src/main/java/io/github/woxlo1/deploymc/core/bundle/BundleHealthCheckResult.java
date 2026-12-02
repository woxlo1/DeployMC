package io.github.woxlo1.deploymc.core.bundle;

/** Declared check result. No execution exists, so every result is {@code NOT_RUN}. */
public final class BundleHealthCheckResult {

  public static final String NOT_RUN = "NOT_RUN";

  private final BundleHealthCheckKind kind;

  private BundleHealthCheckResult(BundleHealthCheckKind kind) {
    this.kind = kind;
  }

  public static BundleHealthCheckResult notRun(BundleHealthCheckKind kind) {
    return new BundleHealthCheckResult(kind);
  }

  public BundleHealthCheckKind kind() {
    return kind;
  }

  public String result() {
    return NOT_RUN;
  }
}
