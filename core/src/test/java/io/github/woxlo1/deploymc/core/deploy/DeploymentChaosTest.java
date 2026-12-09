package io.github.woxlo1.deploymc.core.deploy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * WP-5.9 chaos coverage: every state-machine persistence step is injected with a failure or a
 * simulated kill and must end in a consistent, recoverable record. The hooks are package-private
 * test seams; no production entry point can enable them.
 */
class DeploymentChaosTest {

  private static final Instant NOW = Instant.parse("2026-12-09T00:00:00Z");
  private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
  private static final String FINGERPRINT =
      "dddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddd";
  private static final String MANIFEST_PATH = "plugins/example.jar";

  @TempDir Path tempDir;

  private int caseId;

  @Test
  void everyCommitStageOfEveryTransitionIsRecoverable() throws Exception {
    for (Transition transition : TransitionTable.all()) {
      for (DeploymentRecordStore.CommitStage stage : DeploymentRecordStore.CommitStage.values()) {
        runTransition(
            transition,
            FaultInjection.script()
                .atRecord(
                    stage,
                    stage == DeploymentRecordStore.CommitStage.AFTER_MOVE,
                    FaultInjection.Mode.IO));
      }
    }
  }

  @Test
  void killsAtEveryTransitionLeaveAConsistentRecoverableRecord() throws Exception {
    for (Transition transition : TransitionTable.all()) {
      runTransition(
          transition,
          FaultInjection.script()
              .atRecord(DeploymentRecordStore.CommitStage.WRITE, false, FaultInjection.Mode.KILL));
      runTransition(
          transition,
          FaultInjection.script()
              .atRecord(
                  DeploymentRecordStore.CommitStage.AFTER_MOVE, true, FaultInjection.Mode.KILL));
    }
  }

  @Test
  void idempotencyCommitFailuresAreRecoverable() throws Exception {
    for (IdempotencyStore.EntryStage stage : IdempotencyStore.EntryStage.values()) {
      if (stage == IdempotencyStore.EntryStage.DELETE) {
        continue;
      }
      for (FaultInjection.Mode mode :
          new FaultInjection.Mode[] {FaultInjection.Mode.IO, FaultInjection.Mode.KILL}) {
        Path root = caseRoot();
        Path sandbox = root.resolve("sandbox");
        Files.createDirectories(sandbox);
        Path data = root.resolve("data");
        String key = "key-" + stage.name() + "-" + mode.name();
        DeploymentBeginRequest request = beginRequest(sandbox, key);

        FaultInjection script =
            FaultInjection.script()
                .atEntry(stage, stage == IdempotencyStore.EntryStage.AFTER_MOVE, mode)
                .arm(1);
        DeploymentCoordinator first =
            DeploymentCoordinator.openForTest(data, CLOCK, 2, DeploymentRecordStore.NOOP, script);
        try {
          assertNotNull(expectInjected(() -> first.begin(request)));
        } finally {
          first.close();
        }

        DeploymentCoordinator recovered = DeploymentCoordinator.open(data);
        try {
          if (stage == IdempotencyStore.EntryStage.AFTER_MOVE) {
            // The reservation is durable but no record exists: fail closed, never fake success.
            DeploymentException stuck =
                org.junit.jupiter.api.Assertions.assertThrows(
                    DeploymentException.class, () -> recovered.begin(request));
            assertEquals("deployments.record-corrupt", stuck.code());
          } else {
            DeploymentBeginResult result = recovered.begin(request);
            assertFalse(result.reused());
            assertEquals(DeploymentState.CREATED, result.record().state());
          }
        } finally {
          recovered.close();
        }

        if (stage == IdempotencyStore.EntryStage.AFTER_MOVE) {
          // Documented manual recovery: drop the orphan reservation, then begin again.
          IdempotencyStore entries = new IdempotencyStore(data);
          IdempotencyStore.Entry orphan = entries.find(key);
          assertNotNull(orphan);
          entries.release(key, orphan.deploymentId());
          DeploymentCoordinator after = DeploymentCoordinator.open(data);
          try {
            assertEquals(DeploymentState.CREATED, after.begin(request).record().state());
          } finally {
            after.close();
          }
        }
      }
    }
  }

  @Test
  void releaseFailureKeepsTheEntryForRetry() throws Exception {
    Path root = caseRoot();
    Path data = root.resolve("data");
    String key = "key-release";
    String id = DeploymentIds.generate();
    FaultInjection script =
        FaultInjection.script()
            .atEntry(IdempotencyStore.EntryStage.DELETE, false, FaultInjection.Mode.IO);
    IdempotencyStore store = new IdempotencyStore(data, script);
    store.reserve(key, FINGERPRINT, id, NOW);

    script.arm(1);
    assertNotNull(expectInjected(() -> store.release(key, id)));
    assertNotNull(new IdempotencyStore(data).find(key));

    store.release(key, id);
    assertNull(new IdempotencyStore(data).find(key));
  }

  @Test
  void faultHooksAreNotPartOfThePublicApi() throws Exception {
    assertFalse(
        java.lang.reflect.Modifier.isPublic(DeploymentRecordStore.CommitHook.class.getModifiers()));
    assertFalse(
        java.lang.reflect.Modifier.isPublic(IdempotencyStore.EntryHook.class.getModifiers()));
    for (java.lang.reflect.Method method : DeploymentCoordinator.class.getMethods()) {
      for (Class<?> parameter : method.getParameterTypes()) {
        assertFalse(parameter == DeploymentRecordStore.CommitHook.class, method.getName());
        assertFalse(parameter == IdempotencyStore.EntryHook.class, method.getName());
      }
    }
    assertTrue(
        java.lang.reflect.Modifier.isPublic(
            DeploymentCoordinator.class
                .getMethod("open", Path.class, Clock.class, int.class)
                .getModifiers()));
  }

  /** Runs one transition with an armed fault and proves the persisted record is recoverable. */
  private void runTransition(Transition transition, FaultInjection script) throws Exception {
    Path root = caseRoot();
    Path sandbox = root.resolve("sandbox");
    Files.createDirectories(sandbox);
    SandboxResolver resolver = new SandboxResolver(sandbox);
    DeploymentRecord record = recordIn(transition.from(), resolver);
    Path data = root.resolve("data");
    new DeploymentRecordStore(data).create(record);

    DeploymentCoordinator coordinator =
        DeploymentCoordinator.openForTest(data, CLOCK, 2, script, IdempotencyStore.NOOP);
    script.arm(1);
    try {
      assertNotNull(
          expectInjected(
              () ->
                  coordinator.transition(
                      record.id(),
                      transition.trigger(),
                      actor(transition, record),
                      attempts(transition),
                      role(transition))),
          "no failure was injected for " + transition.trigger());
    } finally {
      coordinator.close();
    }
    script.disarm();

    DeploymentCoordinator recovered = DeploymentCoordinator.open(data);
    try {
      DeploymentRecord persisted = recovered.read(record.id());
      assertTrue(
          persisted.state() == transition.from() || persisted.state() == transition.to(),
          "unexpected intermediate state " + persisted.state());
      RecoveryPlan plan =
          RecoveryPlanner.plan(
              persisted,
              RecoveryContext.builder()
                  .snapshotStoreOpen(true)
                  .advisoryLockAvailable(true)
                  .build());
      assertNotNull(plan);
      if (persisted.state() == transition.from()) {
        recovered.transition(
            record.id(),
            transition.trigger(),
            actor(transition, record),
            attempts(transition),
            role(transition));
        assertEquals(transition.to(), recovered.read(record.id()).state());
      }
    } finally {
      recovered.close();
    }
  }

  private Path caseRoot() throws Exception {
    Path root = tempDir.resolve("case-" + (caseId++));
    Files.createDirectories(root);
    return root;
  }

  private static DeploymentRecord recordIn(DeploymentState state, SandboxResolver resolver)
      throws Exception {
    DeploymentOperation operation =
        DeploymentOperation.of(
            resolver.resolve(MANIFEST_PATH, SandboxAccessMode.WRITE),
            resolver.rootIdentity(),
            "plugin-jar",
            "artifact-1",
            FINGERPRINT,
            true);
    DeploymentRecord base =
        DeploymentRecord.create(
            DeploymentIds.generate(),
            "key-" + DeploymentIds.generate(),
            FINGERPRINT,
            "owner",
            DeploymentSource.API,
            NOW,
            Collections.singletonList(operation));
    Map<String, Object> values = new LinkedHashMap<String, Object>(base.values());
    values.put("state", state.name());
    values.put("validationReportRef", "validation-1");
    Map<String, Object> snapshots = new LinkedHashMap<String, Object>();
    snapshots.put(MANIFEST_PATH, "absent");
    values.put("snapshots", snapshots);
    if (state == DeploymentState.FAILED
        || state == DeploymentState.ROLLING_BACK
        || state == DeploymentState.ROLLBACK_FAILED
        || state == DeploymentState.SAFE_STATE) {
      values.put("targetWritesOccurred", Boolean.TRUE);
    }
    return DeploymentRecord.fromValidatedRecord(values);
  }

  private static DeploymentBeginRequest beginRequest(Path sandbox, String key) throws Exception {
    SandboxResolver resolver = new SandboxResolver(sandbox);
    DeploymentOperation operation =
        DeploymentOperation.of(
            resolver.resolve(MANIFEST_PATH, SandboxAccessMode.WRITE),
            resolver.rootIdentity(),
            "plugin-jar",
            "artifact-1",
            FINGERPRINT,
            true);
    return DeploymentBeginRequest.builder()
        .idempotencyKey(key)
        .idempotencyFingerprint(FINGERPRINT)
        .requester("owner")
        .source(DeploymentSource.UI)
        .manifest(Collections.singletonList(operation))
        .build();
  }

  private static String actor(Transition transition, DeploymentRecord record) {
    switch (transition.actor()) {
      case CLIENT:
        return record.requester();
      case APPROVER:
        return "approver";
      case SYSTEM:
      default:
        return "system";
    }
  }

  private static String role(Transition transition) {
    return transition.actor() == Transition.ActorKind.APPROVER ? "approver" : null;
  }

  private static long attempts(Transition transition) {
    return transition.to() == DeploymentState.ROLLING_BACK ? 1L : 0L;
  }

  private interface Action {
    void run() throws Exception;
  }

  private static Throwable expectInjected(Action action) throws Exception {
    try {
      action.run();
      fail("expected an injected failure");
      return null;
    } catch (DeploymentException failure) {
      return failure;
    } catch (FaultInjection.SimulatedKill kill) {
      return kill;
    }
  }
}
