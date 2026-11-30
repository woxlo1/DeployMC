package io.github.woxlo1.deploymc.core.deploy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DeploymentCoordinatorTest {

  private static final Instant NOW = Instant.parse("2026-11-30T13:00:00Z");
  private static final String FINGERPRINT =
      "1111111111111111111111111111111111111111111111111111111111111111";
  private static final String OTHER_FINGERPRINT =
      "2222222222222222222222222222222222222222222222222222222222222222";
  private static final String TARGET_PATH = "plugins/example.jar";

  @TempDir Path tempDir;

  @Test
  void beginCreatesOneHostGeneratedRecordAndReusesTheKey() throws Exception {
    try (DeploymentCoordinator coordinator = open("begin", 2)) {
      DeploymentBeginRequest request = request("key-begin", FINGERPRINT, "alice");
      DeploymentBeginResult first = coordinator.begin(request);
      assertFalse(first.reused());
      assertTrue(first.record().id().matches("dep-[0-9a-f]{32}"));
      assertEquals(DeploymentState.CREATED, first.record().state());
      assertEquals(TARGET_PATH, first.record().manifest().get(0).path());

      DeploymentBeginResult repeat = coordinator.begin(request);
      assertTrue(repeat.reused());
      assertEquals(first.record().id(), repeat.record().id());
      assertEquals(first.record().toJson(), repeat.record().toJson());
      assertEquals(1, coordinator.list().size());

      DeploymentBeginRequest conflict = request("key-begin", OTHER_FINGERPRINT, "mallory");
      assertCode("deployments.idempotency-conflict", () -> coordinator.begin(conflict));
      assertCode(
          "deployments.idempotency-conflict",
          () -> coordinator.begin(request("../bad", FINGERPRINT, "alice")));
      assertEquals(1, coordinator.list().size());
    }
  }

  @Test
  void secondCoordinatorIsBusyAndIsNotQueued() throws Exception {
    Path root = data("busy");
    try (DeploymentCoordinator first = open(root, 2)) {
      first.begin(request("key-busy", FINGERPRINT, "alice"));
      assertCode("deployments.busy", () -> open(root, 2));
      assertTrue(first.isOwnerTokenValid());
    }
    try (DeploymentCoordinator reopened = open(root, 2)) {
      DeploymentBeginResult reused = reopened.begin(request("key-busy", FINGERPRINT, "alice"));
      assertTrue(reused.reused());
      assertCode(
          "deployments.busy", () -> reopened.begin(request("key-busy-2", FINGERPRINT, "bob")));
      reopened.cancel(reused.record().id(), "alice", null);
      DeploymentBeginResult next = reopened.begin(request("key-busy-2", FINGERPRINT, "bob"));
      assertFalse(next.reused());
    }
  }

  @Test
  void cancellationCommitsAtEveryAllowedStateAndTerminalRecordIsImmutable() throws Exception {
    List<DeploymentState> cancellable =
        Arrays.asList(
            DeploymentState.CREATED,
            DeploymentState.UPLOADING,
            DeploymentState.VALIDATING,
            DeploymentState.STAGED,
            DeploymentState.AWAITING_APPROVAL);
    for (DeploymentState target : cancellable) {
      String suffix = target.name().toLowerCase(Locale.ROOT);
      try (DeploymentCoordinator coordinator = open("cancel-" + suffix, 2)) {
        String id =
            coordinator.begin(request("key-cancel-" + suffix, FINGERPRINT, "alice")).record().id();
        advanceTo(coordinator, id, target, "alice");

        DeploymentRecord cancelled = coordinator.cancel(id, "alice", null);
        assertEquals(DeploymentState.CANCELLED, cancelled.state());
        Map<String, Object> entry = lastHistory(cancelled);
        assertEquals("CANCELLED", entry.get("state"));
        assertTrue(
            "deploy.requester-cancel".equals(entry.get("reasonCode"))
                || "deploy.requester-or-approver-cancel".equals(entry.get("reasonCode")));

        DeploymentRecord repeated = coordinator.cancel(id, "admin", "admin");
        assertEquals(cancelled.toJson(), repeated.toJson());
        assertThrows(
            DeploymentException.class, () -> coordinator.withValidationReport(id, "late-report"));
      }
    }
  }

  @Test
  void cancellationAfterTargetWriteIsRejected() throws Exception {
    try (DeploymentCoordinator coordinator = open("cancel-after-write", 2)) {
      String id =
          coordinator.begin(request("key-cancel-write", FINGERPRINT, "alice")).record().id();
      advanceToApplying(coordinator, id, "alice");
      coordinator.markTargetWrite(id);

      assertCode("deployments.invalid-state", () -> coordinator.cancel(id, "alice", null));
      assertEquals(DeploymentState.APPLYING, coordinator.read(id).state());
      assertTrue(coordinator.read(id).targetWritesOccurred());
    }
  }

  @Test
  void approvalRequiresAnotherActorAndPersistsTheDecision() throws Exception {
    try (DeploymentCoordinator coordinator = open("approval", 2)) {
      String id = coordinator.begin(request("key-approval", FINGERPRINT, "alice")).record().id();
      advanceTo(coordinator, id, DeploymentState.AWAITING_APPROVAL, "alice");

      assertCode("deployments.invalid-state", () -> coordinator.approve(id, "alice", "admin"));
      DeploymentRecord approved = coordinator.approve(id, "bob", "admin");
      assertEquals(DeploymentState.APPROVED, approved.state());
      assertEquals("bob", approved.approval().get("actor"));
      assertEquals("admin", approved.approval().get("role"));
      assertEquals("deploy.approve", lastHistory(approved).get("reasonCode"));
    }
  }

  @Test
  void approverMayCancelWhileAwaitingApproval() throws Exception {
    try (DeploymentCoordinator coordinator = open("approver-cancel", 2)) {
      String id =
          coordinator.begin(request("key-approver-cancel", FINGERPRINT, "alice")).record().id();
      advanceTo(coordinator, id, DeploymentState.AWAITING_APPROVAL, "alice");
      DeploymentRecord cancelled = coordinator.cancel(id, "bob", "approver");
      assertEquals(DeploymentState.CANCELLED, cancelled.state());
      assertEquals("deploy.requester-or-approver-cancel", lastHistory(cancelled).get("reasonCode"));
    }
  }

  @Test
  void recoveryPlanIsPersistedWithoutExecutingAForwardResume() throws Exception {
    try (DeploymentCoordinator coordinator = open("recovery-plan", 2)) {
      String id =
          coordinator.begin(request("key-recovery-plan", FINGERPRINT, "alice")).record().id();
      advanceToApplying(coordinator, id, "alice");
      String before = coordinator.read(id).toJson();

      DeploymentRecord planned = coordinator.recordRecoveryPlan(id, healthyContext());
      assertEquals(DeploymentState.APPLYING, planned.state());
      assertEquals("RESUME_FORWARD", planned.recovery().get("plan"));
      assertEquals("system", lastHistory(planned).get("actor"));
      assertEquals("deploy.recovery-plan", lastHistory(planned).get("reasonCode"));
      assertEquals(planned.history().size() - 1, historyCount(before));
      assertFalse(planned.targetWritesOccurred());
      assertFalse(planned.recovery().containsKey("executed"));
    }
  }

  @Test
  void rollbackAttemptLimitFailsClosedBeforeTheTransitionCommits() throws Exception {
    try (DeploymentCoordinator coordinator = open("attempts", 2)) {
      String id = coordinator.begin(request("key-attempts", FINGERPRINT, "alice")).record().id();
      advanceToApplying(coordinator, id, "alice");
      coordinator.markTargetWrite(id);
      coordinator.transition(id, "operation-error", "system", 0L, null);
      String before = coordinator.read(id).toJson();

      assertCode(
          "deployments.recovery-blocked",
          () -> coordinator.transition(id, "target-modified", "system", 3L, null));
      assertEquals(before, coordinator.read(id).toJson());

      DeploymentRecord rollingBack =
          coordinator.transition(id, "target-modified", "system", 2L, null);
      assertEquals(DeploymentState.ROLLING_BACK, rollingBack.state());
    }
  }

  @Test
  void safeStateIsReachableOnlyThroughTheNormativeRecoveryTransition() throws Exception {
    try (DeploymentCoordinator coordinator = open("safe-state", 2)) {
      String id = coordinator.begin(request("key-safe-state", FINGERPRINT, "alice")).record().id();
      assertCode("deployments.invalid-state", () -> coordinator.enterSafeState(id, "system"));

      advanceToApplying(coordinator, id, "alice");
      coordinator.markTargetWrite(id);
      coordinator.transition(id, "operation-error", "system", 0L, null);
      coordinator.transition(id, "target-modified", "system", 1L, null);
      coordinator.transition(id, "restore-error", "system", 1L, null);

      DeploymentRecord safe = coordinator.enterSafeState(id, "system");
      assertEquals(DeploymentState.SAFE_STATE, safe.state());
      assertTrue(safe.state().terminal());
      assertEquals(safe.toJson(), coordinator.enterSafeState(id, "system").toJson());
      assertThrows(
          DeploymentException.class,
          () -> coordinator.transition(id, "start-upload", "alice", 0L, null));
    }
  }

  @Test
  void corruptRecordIsReportedAndPlannerChoosesSafe() throws Exception {
    Path root = data("corrupt");
    String id;
    try (DeploymentCoordinator coordinator = open(root, 2)) {
      id = coordinator.begin(request("key-corrupt", FINGERPRINT, "alice")).record().id();
    }
    Path record = root.resolve("transactions").resolve(id + ".json");
    Files.write(record, "not-json".getBytes(StandardCharsets.UTF_8));

    try (DeploymentCoordinator coordinator = open(root, 2)) {
      assertCode("deployments.record-corrupt", () -> coordinator.read(id));
      assertEquals(RecoveryPlan.SAFE, RecoveryPlanner.plan(null, healthyContext()));
    }
  }

  @Test
  void coordinatorConfigurationIsBounded() throws Exception {
    assertCode(
        "request.invalid",
        () -> DeploymentCoordinator.open(data("bad-config"), Clock.fixed(NOW, ZoneOffset.UTC), -1));
    assertCode(
        "request.invalid",
        () -> DeploymentCoordinator.open(data("bad-config"), Clock.fixed(NOW, ZoneOffset.UTC), 11));
  }

  private DeploymentCoordinator open(String name, int maxAttempts) throws DeploymentException {
    return open(data(name), maxAttempts);
  }

  private DeploymentCoordinator open(Path root, int maxAttempts) throws DeploymentException {
    return DeploymentCoordinator.open(root, Clock.fixed(NOW, ZoneOffset.UTC), maxAttempts);
  }

  private Path data(String name) {
    return tempDir.resolve(name);
  }

  private DeploymentBeginRequest request(String key, String fingerprint, String requester)
      throws Exception {
    SandboxResolver resolver = new SandboxResolver(tempDir);
    DeploymentOperation operation =
        DeploymentOperation.of(
            resolver.resolve(TARGET_PATH, SandboxAccessMode.WRITE),
            resolver.rootIdentity(),
            "plugin-jar",
            "artifact-1",
            FINGERPRINT,
            true);
    return DeploymentBeginRequest.builder()
        .idempotencyKey(key)
        .idempotencyFingerprint(fingerprint)
        .requester(requester)
        .source(DeploymentSource.API)
        .manifest(Arrays.asList(operation))
        .build();
  }

  private void advanceTo(
      DeploymentCoordinator coordinator, String id, DeploymentState target, String requester)
      throws Exception {
    if (target == DeploymentState.CREATED) {
      return;
    }
    coordinator.transition(id, "start-upload", requester, 0L, null);
    if (target == DeploymentState.UPLOADING) {
      return;
    }
    coordinator.transition(id, "artifacts-committed", "system", 0L, null);
    if (target == DeploymentState.VALIDATING) {
      return;
    }
    coordinator.withValidationReport(id, "validation-" + id);
    coordinator.transition(id, "validation-passed", "system", 0L, null);
    if (target == DeploymentState.STAGED) {
      return;
    }
    coordinator.transition(id, "approval-required", "system", 0L, null);
  }

  private void advanceToApplying(DeploymentCoordinator coordinator, String id, String requester)
      throws Exception {
    advanceTo(coordinator, id, DeploymentState.STAGED, requester);
    coordinator.transition(id, "approval-not-required", "system", 0L, null);
    Map<String, Object> snapshots = new LinkedHashMap<String, Object>();
    snapshots.put(TARGET_PATH, "absent");
    coordinator.withSnapshots(id, snapshots);
    coordinator.transition(id, "snapshots-committed", "system", 0L, null);
  }

  private static RecoveryContext healthyContext() throws DeploymentException {
    return RecoveryContext.builder()
        .snapshotStoreOpen(true)
        .advisoryLockAvailable(true)
        .snapshotsComplete(true)
        .operationsVerified(true)
        .remainingOperationsIdempotent(true)
        .observedHashesMatch(true)
        .verificationRemainingSeconds(180)
        .build();
  }

  private static Map<String, Object> lastHistory(DeploymentRecord record) {
    List<Map<String, Object>> history = record.history();
    return history.get(history.size() - 1);
  }

  private static int historyCount(String canonicalJson) {
    int count = 0;
    int index = 0;
    while ((index = canonicalJson.indexOf("\"reasonCode\"", index)) >= 0) {
      count++;
      index += 1;
    }
    return count;
  }

  private static void assertCode(String expected, ThrowingAction action) throws Exception {
    DeploymentException failure = assertThrows(DeploymentException.class, action::run);
    assertEquals(expected, failure.code());
  }

  private interface ThrowingAction {
    void run() throws Exception;
  }
}
