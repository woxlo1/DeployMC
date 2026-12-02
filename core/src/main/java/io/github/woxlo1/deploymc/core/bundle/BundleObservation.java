package io.github.woxlo1.deploymc.core.bundle;

/** Host-observed result for one bundle operation. */
public final class BundleObservation {

  /** Closed observation status values. */
  public enum Status {
    APPLIED("applied"),
    DELETED("deleted"),
    STAGED("staged");

    private final String wire;

    Status(String wire) {
      this.wire = wire;
    }

    public String wire() {
      return wire;
    }
  }

  private final int index;
  private final String path;
  private final BundleOperationKind kind;
  private final Status status;
  private final String sha256;

  private BundleObservation(
      int index, String path, BundleOperationKind kind, Status status, String sha256) {
    this.index = index;
    this.path = path;
    this.kind = kind;
    this.status = status;
    this.sha256 = sha256;
  }

  public static BundleObservation applied(
      int index, String path, BundleOperationKind kind, String sha256) {
    return new BundleObservation(index, path, kind, Status.APPLIED, sha256);
  }

  public static BundleObservation deleted(int index, String path, BundleOperationKind kind) {
    return new BundleObservation(index, path, kind, Status.DELETED, null);
  }

  public static BundleObservation staged(
      int index, String path, BundleOperationKind kind, String sha256) {
    return new BundleObservation(index, path, kind, Status.STAGED, sha256);
  }

  public int index() {
    return index;
  }

  public String path() {
    return path;
  }

  public BundleOperationKind kind() {
    return kind;
  }

  public Status status() {
    return status;
  }

  public String sha256() {
    return sha256;
  }
}
