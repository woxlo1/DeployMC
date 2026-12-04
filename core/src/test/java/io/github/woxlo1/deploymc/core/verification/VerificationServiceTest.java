package io.github.woxlo1.deploymc.core.verification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.deploy.DeploymentBeginRequest;
import io.github.woxlo1.deploymc.core.deploy.DeploymentCoordinator;
import io.github.woxlo1.deploymc.core.deploy.DeploymentOperation;
import io.github.woxlo1.deploymc.core.deploy.DeploymentRecord;
import io.github.woxlo1.deploymc.core.deploy.DeploymentSource;
import io.github.woxlo1.deploymc.core.deploy.DeploymentState;
import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VerificationServiceTest {

  @TempDir Path temp;

  @Test
  void allPassedRequiredChecksPersistMessageKeysAndSucceedWithoutRollback() throws Exception {
    MutableClock clock = new MutableClock(Instant.parse("2026-12-04T00:00:00Z"));
    try (DeploymentCoordinator coordinator = verifyingCoordinator(clock)) {
      VerificationProbes probes =
          VerificationProbes.empty().withServerReadiness(() -> Readiness.READY);
      VerificationService service =
          new VerificationService(coordinator, new VerificationEngine(probes), clock);
      VerificationCheck check = VerificationCheck.serverReady("ready", 1L, 0L);

      VerificationOutcome outcome =
          service.verify(
              coordinator.list().get(0).id(),
              VerificationRequest.of(Collections.singletonList(check), 1L));

      assertTrue(outcome.summary().checksPassed());
      assertEquals(DeploymentState.SUCCEEDED, outcome.completed().state());
      assertEquals(
          VerificationStatus.PASSED,
          VerificationStatus.parse(
              String.valueOf(verificationChecks(outcome).get(0).get("result"))));
      assertEquals(
          "verification.checks-passed", verificationChecks(outcome).get(0).get("messageKey"));
      assertEquals("verification.passed", verificationChecks(outcome).get(0).get("code"));
      assertEquals(1L, outcome.completed().verification().get("timeoutSeconds"));
      assertFalse(outcome.completed().state() == DeploymentState.ROLLING_BACK);
      assertFalse(outcome.completed().history().toString().contains("check-failed"));
      assertEquals(
          outcome.completed().toJson(), coordinator.read(outcome.completed().id()).toJson());
    }
  }

  @Test
  void notRunAndExpiredAbsoluteTimeoutCannotSucceedOrRollbackAutomatically() throws Exception {
    MutableClock clock = new MutableClock(Instant.parse("2026-12-04T00:00:00Z"));
    try (DeploymentCoordinator coordinator = verifyingCoordinator(clock)) {
      VerificationService missing =
          new VerificationService(
              coordinator, new VerificationEngine(VerificationProbes.empty()), clock);
      VerificationCheck check = VerificationCheck.serverReady("ready", 1L, 0L);
      VerificationOutcome notRun =
          missing.verify(
              coordinator.list().get(0).id(),
              VerificationRequest.of(Collections.singletonList(check), 1L));
      assertEquals(VerificationStatus.NOT_RUN, notRun.summary().results().get(0).status());
      assertEquals(DeploymentState.FAILED, notRun.completed().state());
      assertEquals("verification.not-run", verificationChecks(notRun).get(0).get("messageKey"));
      assertFalse(notRun.completed().state() == DeploymentState.ROLLING_BACK);
    }

    MutableClock expiredClock = new MutableClock(Instant.parse("2026-12-04T00:00:00Z"));
    try (DeploymentCoordinator coordinator = verifyingCoordinator(expiredClock)) {
      AtomicInteger calls = new AtomicInteger();
      VerificationProbes probes =
          VerificationProbes.empty()
              .withServerReadiness(
                  () -> {
                    calls.incrementAndGet();
                    return Readiness.READY;
                  });
      VerificationService service =
          new VerificationService(coordinator, new VerificationEngine(probes), expiredClock);
      String id = coordinator.list().get(0).id();
      expiredClock.advance(Duration.ofSeconds(2));
      VerificationOutcome expired =
          service.verify(
              id,
              VerificationRequest.of(
                  Collections.singletonList(VerificationCheck.serverReady("ready", 1L, 0L)), 1L));
      assertEquals(VerificationStatus.TIMEOUT, expired.summary().results().get(0).status());
      assertEquals(DeploymentState.FAILED, expired.completed().state());
      assertEquals(0, calls.get());
      assertEquals("verification.timeout", verificationChecks(expired).get(0).get("messageKey"));
    }
  }

  @SuppressWarnings("unchecked")
  private static java.util.List<Map<String, Object>> verificationChecks(
      VerificationOutcome outcome) {
    return (java.util.List<Map<String, Object>>) outcome.completed().verification().get("checks");
  }

  private DeploymentCoordinator verifyingCoordinator(MutableClock clock) throws Exception {
    Path sandbox = temp.resolve("sandbox-" + System.nanoTime());
    Files.createDirectories(sandbox);
    Path target = sandbox.resolve("target");
    Files.write(target, new byte[] {1});
    SandboxResolver resolver = new SandboxResolver(sandbox);
    DeploymentOperation operation =
        DeploymentOperation.of(
            resolver.resolve("target", SandboxAccessMode.WRITE),
            resolver.rootIdentity(),
            "replace-file",
            "artifact",
            "0000000000000000000000000000000000000000000000000000000000000000",
            true);
    DeploymentCoordinator coordinator =
        DeploymentCoordinator.open(temp.resolve("data-" + System.nanoTime()), clock, 2);
    DeploymentRecord record =
        coordinator
            .begin(
                DeploymentBeginRequest.builder()
                    .idempotencyKey("key-" + System.nanoTime())
                    .idempotencyFingerprint(
                        "0000000000000000000000000000000000000000000000000000000000000000")
                    .requester("system")
                    .source(DeploymentSource.SYSTEM)
                    .manifest(Collections.singletonList(operation))
                    .build())
            .record();
    coordinator.transition(record.id(), "start-upload", "system", 0L, null);
    coordinator.transition(record.id(), "artifacts-committed", "system", 0L, null);
    coordinator.withValidationReport(record.id(), "validation-report");
    coordinator.transition(record.id(), "validation-passed", "system", 0L, null);
    coordinator.transition(record.id(), "approval-not-required", "system", 0L, null);
    coordinator.withSnapshots(
        record.id(),
        Collections.singletonMap(
            "target", "0000000000000000000000000000000000000000000000000000000000000000"));
    coordinator.transition(record.id(), "snapshots-committed", "system", 0L, null);
    coordinator.transition(record.id(), "manifest-applied-no-restart", "system", 0L, null);
    return coordinator;
  }

  private static final class MutableClock extends Clock {
    private Instant now;

    MutableClock(Instant now) {
      this.now = now;
    }

    @Override
    public Instant instant() {
      return now;
    }

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return this;
    }

    void advance(Duration duration) {
      now = now.plus(duration);
    }
  }
}
