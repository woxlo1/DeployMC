package io.github.woxlo1.deploymc.core.verification;

/** Authoritative readiness evidence; unknown is never ready. */
public enum Readiness {
  READY,
  NOT_READY,
  UNKNOWN
}
