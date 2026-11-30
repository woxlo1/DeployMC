package io.github.woxlo1.deploymc.core.deploy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RecoveryPlannerTest {

  private static final Instant NOW = Instant.parse("2026-11-30T12:00:00Z");
  private static final String FINGERPRINT =
      "dddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddd";

  @TempDir Path tempDir;

  @Test
  void terminalAndEarlyStatesAreMappedWithoutReplay() throws Exception {
    RecoveryContext context = healthy();
    assertEquals(RecoveryPlan.REPORT, RecoveryPlanner.plan(succeeded(), context));
    assertEquals(RecoveryPlan.KEEP, RecoveryPlanner.plan(created(), context));
    assertEquals(RecoveryPlan.KEEP, RecoveryPlanner.plan(uploading(), context));
    assertEquals(RecoveryPlan.KEEP, RecoveryPlanner.plan(validating(), context));
    assertEquals(RecoveryPlan.KEEP, RecoveryPlanner.plan(staged(), context));
    assertEquals(RecoveryPlan.KEEP, RecoveryPlanner.plan(awaitingApproval(), context));
  }

  @Test
  void snapshotStatesVerifyOrFailWithoutTargetWrites() throws Exception {
    assertEquals(RecoveryPlan.VERIFY_SNAPSHOTS, RecoveryPlanner.plan(approved(), healthy()));
    assertEquals(RecoveryPlan.VERIFY_SNAPSHOTS, RecoveryPlanner.plan(snapshotting(), healthy()));
    RecoveryContext incompleteSnapshots =
        RecoveryContext.builder()
            .snapshotStoreOpen(true)
            .advisoryLockAvailable(true)
            .snapshotsComplete(false)
            .build();
    assertEquals(RecoveryPlan.FAIL, RecoveryPlanner.plan(snapshotting(), incompleteSnapshots));
  }

  @Test
  void applyingResumesForwardOnlyWithMatchingIdempotentOperations() throws Exception {
    DeploymentRecord applying = applying();
    assertEquals(RecoveryPlan.RESUME_FORWARD, RecoveryPlanner.plan(applying, healthy()));
    assertEquals(
        RecoveryPlan.FAIL,
        RecoveryPlanner.plan(
            applying,
            RecoveryContext.builder()
                .snapshotStoreOpen(true)
                .advisoryLockAvailable(true)
                .observedHashesMatch(true)
                .remainingOperationsIdempotent(false)
                .operationsVerified(true)
                .build()));
    assertEquals(
        RecoveryPlan.FAIL,
        RecoveryPlanner.plan(
            applying,
            RecoveryContext.builder()
                .snapshotStoreOpen(true)
                .advisoryLockAvailable(true)
                .observedHashesMatch(false)
                .remainingOperationsIdempotent(true)
                .operationsVerified(true)
                .build()));
  }

  @Test
  void restartStatesUseProcessObservations() throws Exception {
    RecoveryContext alive =
        RecoveryContext.builder()
            .snapshotStoreOpen(true)
            .advisoryLockAvailable(true)
            .sameProcess(true)
            .verificationRemainingSeconds(180)
            .build();
    RecoveryContext newProcess =
        RecoveryContext.builder()
            .snapshotStoreOpen(true)
            .advisoryLockAvailable(true)
            .sameProcess(false)
            .restartHappened(true)
            .verificationRemainingSeconds(180)
            .build();
    assertEquals(RecoveryPlan.RESUME_COUNTDOWN, RecoveryPlanner.plan(restartPending(), alive));
    assertEquals(RecoveryPlan.VERIFY, RecoveryPlanner.plan(restartPending(), newProcess));
    assertEquals(RecoveryPlan.VERIFY, RecoveryPlanner.plan(restarting(), newProcess));
    assertEquals(RecoveryPlan.VERIFY, RecoveryPlanner.plan(verifying(), newProcess));

    RecoveryContext timedOut =
        RecoveryContext.builder()
            .snapshotStoreOpen(true)
            .advisoryLockAvailable(true)
            .verificationRemainingSeconds(0)
            .build();
    assertEquals(RecoveryPlan.FAIL, RecoveryPlanner.plan(verifying(), timedOut));
  }

  @Test
  void failureAndRollbackStatesUsePersistedProgress() throws Exception {
    assertEquals(RecoveryPlan.ROLLBACK, RecoveryPlanner.plan(failed(), healthy()));
    assertEquals(RecoveryPlan.REPORT, RecoveryPlanner.plan(failedWithoutWrites(), healthy()));
    assertEquals(
        RecoveryPlan.RESUME_ROLLBACK,
        RecoveryPlanner.plan(
            rollingBack(),
            RecoveryContext.builder()
                .snapshotStoreOpen(true)
                .advisoryLockAvailable(true)
                .rollbackProgressRecorded(true)
                .build()));
    assertEquals(RecoveryPlan.SAFE, RecoveryPlanner.plan(rollingBack(), healthy()));
    assertEquals(RecoveryPlan.SAFE, RecoveryPlanner.plan(rollbackFailed(), healthy()));
    assertEquals(RecoveryPlan.REPORT, RecoveryPlanner.plan(safeState(), healthy()));
  }

  @Test
  void corruptRecordAndMissingPrimitivesAreSafe() throws Exception {
    assertEquals(RecoveryPlan.SAFE, RecoveryPlanner.plan(null, healthy()));
    assertEquals(RecoveryPlan.SAFE, RecoveryPlanner.plan(applying(), null));
    assertEquals(
        RecoveryPlan.SAFE,
        RecoveryPlanner.plan(
            applying(),
            RecoveryContext.builder()
                .snapshotStoreOpen(false)
                .advisoryLockAvailable(true)
                .build()));
    assertEquals(
        RecoveryPlan.SAFE,
        RecoveryPlanner.plan(
            applying(),
            RecoveryContext.builder()
                .snapshotStoreOpen(true)
                .advisoryLockAvailable(false)
                .build()));
  }

  @Test
  void plannerDoesNotMutateTheRecordAndContextIsBounded() throws Exception {
    DeploymentRecord record = applying();
    String before = record.toJson();
    RecoveryPlanner.plan(record, healthy());
    assertEquals(before, record.toJson());
    assertThrows(
        DeploymentException.class,
        () -> RecoveryContext.builder().verificationRemainingSeconds(1801).build());
  }

  private RecoveryContext healthy() throws DeploymentException {
    return RecoveryContext.builder()
        .snapshotStoreOpen(true)
        .advisoryLockAvailable(true)
        .snapshotsComplete(true)
        .operationsVerified(true)
        .remainingOperationsIdempotent(true)
        .observedHashesMatch(true)
        .rollbackProgressRecorded(false)
        .verificationRemainingSeconds(180)
        .build();
  }

  private DeploymentRecord created() throws Exception {
    SandboxResolver resolver = new SandboxResolver(tempDir);
    DeploymentOperation operation =
        DeploymentOperation.of(
            resolver.resolve("plugins/example.jar", SandboxAccessMode.WRITE),
            resolver.rootIdentity(),
            "plugin-jar",
            "artifact-1",
            FINGERPRINT,
            true);
    return DeploymentRecord.create(
        DeploymentIds.generate(),
        "key-recovery",
        FINGERPRINT,
        "alice",
        DeploymentSource.API,
        NOW,
        Arrays.asList(operation));
  }

  private DeploymentRecord uploading() throws Exception {
    return created()
        .transition(
            TransitionTable.require(DeploymentState.CREATED, "start-upload"),
            "alice",
            NOW,
            0L,
            null);
  }

  private DeploymentRecord validating() throws Exception {
    return uploading()
        .transition(
            TransitionTable.require(DeploymentState.UPLOADING, "artifacts-committed"),
            "system",
            NOW,
            0L,
            null);
  }

  private DeploymentRecord staged() throws Exception {
    DeploymentRecord withReport = validating().withValidationReport("validation-1", NOW);
    return withReport.transition(
        TransitionTable.require(DeploymentState.VALIDATING, "validation-passed"),
        "system",
        NOW,
        0L,
        null);
  }

  private DeploymentRecord awaitingApproval() throws Exception {
    return staged()
        .transition(
            TransitionTable.require(DeploymentState.STAGED, "approval-required"),
            "system",
            NOW,
            0L,
            null);
  }

  private DeploymentRecord approved() throws Exception {
    return awaitingApproval()
        .transition(
            TransitionTable.require(DeploymentState.AWAITING_APPROVAL, "approve"),
            "bob",
            NOW,
            0L,
            "admin");
  }

  private DeploymentRecord snapshotting() throws Exception {
    return staged()
        .transition(
            TransitionTable.require(DeploymentState.STAGED, "approval-not-required"),
            "system",
            NOW,
            0L,
            null);
  }

  private DeploymentRecord applying() throws Exception {
    Map<String, Object> snapshots = new LinkedHashMap<String, Object>();
    snapshots.put("plugins/example.jar", "absent");
    DeploymentRecord withSnapshots = snapshotting().withSnapshots(snapshots, NOW);
    return withSnapshots.transition(
        TransitionTable.require(DeploymentState.SNAPSHOTTING, "snapshots-committed"),
        "system",
        NOW,
        0L,
        null);
  }

  private DeploymentRecord restartPending() throws Exception {
    return applying()
        .transition(
            TransitionTable.require(DeploymentState.APPLYING, "manifest-applied-restart-needed"),
            "system",
            NOW,
            0L,
            null);
  }

  private DeploymentRecord restarting() throws Exception {
    return restartPending()
        .transition(
            TransitionTable.require(DeploymentState.RESTART_PENDING, "shutdown-accepted"),
            "system",
            NOW,
            0L,
            null);
  }

  private DeploymentRecord verifying() throws Exception {
    return applying()
        .transition(
            TransitionTable.require(DeploymentState.APPLYING, "manifest-applied-no-restart"),
            "system",
            NOW,
            0L,
            null);
  }

  private DeploymentRecord succeeded() throws Exception {
    return verifying()
        .transition(
            TransitionTable.require(DeploymentState.VERIFYING, "checks-passed"),
            "system",
            NOW,
            0L,
            null);
  }

  private DeploymentRecord failed() throws Exception {
    DeploymentRecord written = applying().markTargetWrites(NOW);
    return written.transition(
        TransitionTable.require(DeploymentState.APPLYING, "operation-error"),
        "system",
        NOW,
        0L,
        null);
  }

  private DeploymentRecord failedWithoutWrites() throws Exception {
    return uploading()
        .transition(
            TransitionTable.require(DeploymentState.UPLOADING, "upload-error"),
            "system",
            NOW,
            0L,
            null);
  }

  private DeploymentRecord rollingBack() throws Exception {
    return failed()
        .transition(
            TransitionTable.require(DeploymentState.FAILED, "target-modified"),
            "system",
            NOW,
            1L,
            null);
  }

  private DeploymentRecord rollbackFailed() throws Exception {
    return rollingBack()
        .transition(
            TransitionTable.require(DeploymentState.ROLLING_BACK, "restore-error"),
            "system",
            NOW,
            1L,
            null);
  }

  private DeploymentRecord safeState() throws Exception {
    return rollbackFailed()
        .transition(
            TransitionTable.require(DeploymentState.ROLLBACK_FAILED, "safe-state-entered"),
            "system",
            NOW,
            1L,
            null);
  }
}
