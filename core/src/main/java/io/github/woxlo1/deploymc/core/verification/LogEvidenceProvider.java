package io.github.woxlo1.deploymc.core.verification;

/** Bounded host log provider. Missing/incomplete evidence is not success. */
@FunctionalInterface
public interface LogEvidenceProvider {
  LogEvidence logEvidence(LogQuery query) throws Exception;
}
