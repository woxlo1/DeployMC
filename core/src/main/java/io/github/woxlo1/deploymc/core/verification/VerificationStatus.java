package io.github.woxlo1.deploymc.core.verification;

/** Closed result vocabulary. Only {@link #PASSED} can satisfy a required check. */
public enum VerificationStatus {
  PASSED("PASSED"),
  FAILED("FAILED"),
  TIMEOUT("TIMEOUT"),
  NOT_RUN("NOT_RUN"),
  NOT_IMPLEMENTED("NOT_IMPLEMENTED"),
  UNKNOWN("UNKNOWN");

  private final String wire;

  VerificationStatus(String wire) {
    this.wire = wire;
  }

  public String wire() {
    return wire;
  }

  public boolean success() {
    return this == PASSED;
  }

  public static VerificationStatus parse(String value) {
    for (VerificationStatus status : values()) {
      if (status.wire.equals(value)) {
        return status;
      }
    }
    return null;
  }
}
