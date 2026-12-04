package io.github.woxlo1.deploymc.core.verification;

/** Host readiness source. Calls are run inside a bounded verification worker. */
@FunctionalInterface
public interface ServerReadinessProbe {
  Readiness readiness() throws Exception;
}
