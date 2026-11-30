package io.github.woxlo1.deploymc.core.deploy;

/** Bounded, immutable observations supplied to the pure recovery planner. */
public final class RecoveryContext {

  private final boolean sameProcess;
  private final boolean restartHappened;
  private final boolean snapshotStoreOpen;
  private final boolean advisoryLockAvailable;
  private final boolean snapshotsComplete;
  private final boolean operationsVerified;
  private final boolean remainingOperationsIdempotent;
  private final boolean observedHashesMatch;
  private final boolean rollbackProgressRecorded;
  private final int verificationRemainingSeconds;

  private RecoveryContext(Builder builder) throws DeploymentException {
    if (builder.verificationRemainingSeconds < 0 || builder.verificationRemainingSeconds > 1800) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_REQUEST);
    }
    this.sameProcess = builder.sameProcess;
    this.restartHappened = builder.restartHappened;
    this.snapshotStoreOpen = builder.snapshotStoreOpen;
    this.advisoryLockAvailable = builder.advisoryLockAvailable;
    this.snapshotsComplete = builder.snapshotsComplete;
    this.operationsVerified = builder.operationsVerified;
    this.remainingOperationsIdempotent = builder.remainingOperationsIdempotent;
    this.observedHashesMatch = builder.observedHashesMatch;
    this.rollbackProgressRecorded = builder.rollbackProgressRecorded;
    this.verificationRemainingSeconds = builder.verificationRemainingSeconds;
  }

  public static Builder builder() {
    return new Builder();
  }

  public boolean sameProcess() {
    return sameProcess;
  }

  public boolean restartHappened() {
    return restartHappened;
  }

  public boolean snapshotStoreOpen() {
    return snapshotStoreOpen;
  }

  public boolean advisoryLockAvailable() {
    return advisoryLockAvailable;
  }

  public boolean snapshotsComplete() {
    return snapshotsComplete;
  }

  public boolean operationsVerified() {
    return operationsVerified;
  }

  public boolean remainingOperationsIdempotent() {
    return remainingOperationsIdempotent;
  }

  public boolean observedHashesMatch() {
    return observedHashesMatch;
  }

  public boolean rollbackProgressRecorded() {
    return rollbackProgressRecorded;
  }

  public int verificationRemainingSeconds() {
    return verificationRemainingSeconds;
  }

  /** Builder for bounded planner observations. */
  public static final class Builder {
    private boolean sameProcess;
    private boolean restartHappened;
    private boolean snapshotStoreOpen;
    private boolean advisoryLockAvailable;
    private boolean snapshotsComplete;
    private boolean operationsVerified;
    private boolean remainingOperationsIdempotent;
    private boolean observedHashesMatch;
    private boolean rollbackProgressRecorded;
    private int verificationRemainingSeconds = 180;

    private Builder() {}

    public Builder sameProcess(boolean value) {
      this.sameProcess = value;
      return this;
    }

    public Builder restartHappened(boolean value) {
      this.restartHappened = value;
      return this;
    }

    public Builder snapshotStoreOpen(boolean value) {
      this.snapshotStoreOpen = value;
      return this;
    }

    public Builder advisoryLockAvailable(boolean value) {
      this.advisoryLockAvailable = value;
      return this;
    }

    public Builder snapshotsComplete(boolean value) {
      this.snapshotsComplete = value;
      return this;
    }

    public Builder operationsVerified(boolean value) {
      this.operationsVerified = value;
      return this;
    }

    public Builder remainingOperationsIdempotent(boolean value) {
      this.remainingOperationsIdempotent = value;
      return this;
    }

    public Builder observedHashesMatch(boolean value) {
      this.observedHashesMatch = value;
      return this;
    }

    public Builder rollbackProgressRecorded(boolean value) {
      this.rollbackProgressRecorded = value;
      return this;
    }

    public Builder verificationRemainingSeconds(int value) {
      this.verificationRemainingSeconds = value;
      return this;
    }

    public RecoveryContext build() throws DeploymentException {
      return new RecoveryContext(this);
    }
  }
}
