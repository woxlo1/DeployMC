package io.github.woxlo1.deploymc.core.auth;

/** Stable, public failure reasons for authentication. No reason reveals an identity. */
public enum AuthenticationFailure {
  REQUIRED("auth.required"),
  INVALID("auth.invalid"),
  REVOKED("auth.revoked"),
  EXPIRED("auth.expired"),
  NOT_YET_VALID("auth.not-yet-valid"),
  JWKS_UNAVAILABLE("auth.jwks-unavailable"),
  ONE_TIME_CONSUMED("auth.one-time-consumed"),
  ONE_TIME_EXPIRED("auth.one-time-expired"),
  INTERNAL_ERROR("server.internal");

  private final String code;

  AuthenticationFailure(String code) {
    this.code = code;
  }

  /** RFC 9457 error code from the API error catalog. */
  public String code() {
    return code;
  }
}
