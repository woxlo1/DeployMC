package io.github.woxlo1.deploymc.core.deploy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DeploymentPersistenceTest {

  private static final Instant NOW = Instant.parse("2026-11-30T11:00:00Z");
  private static final String FINGERPRINT =
      "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";

  @TempDir Path tempDir;

  @Test
  void recordStoreCommitsAndReadsCanonicalRecords() throws Exception {
    DeploymentRecordStore store = new DeploymentRecordStore(data("store"));
    DeploymentRecord record = newRecord("key-store");
    store.create(record);

    assertEquals(record.id(), store.read(record.id()).id());
    assertEquals(1, store.list().size());
    assertTrue(store.hasActiveDeployment());

    DeploymentRecord uploading =
        record.transition(
            TransitionTable.require(DeploymentState.CREATED, "start-upload"),
            "alice",
            NOW,
            0L,
            null);
    store.save(uploading);
    assertEquals(DeploymentState.UPLOADING, store.read(record.id()).state());

    DeploymentRecord terminal = succeeded(uploading);
    store.save(terminal);
    assertEquals(DeploymentState.SUCCEEDED, store.read(record.id()).state());
    assertFalse(store.hasActiveDeployment());
    assertThrows(
        DeploymentException.class,
        () ->
            store.save(
                terminal.transition(
                    TransitionTable.require(DeploymentState.SUCCEEDED, "approve"),
                    "system",
                    NOW,
                    0L,
                    null)));
  }

  @Test
  void everyAtomicCommitFailureLeavesAReadableRecord() throws Exception {
    for (DeploymentRecordStore.CommitStage stage : DeploymentRecordStore.CommitStage.values()) {
      Path root = data("fault-" + stage.name());
      DeploymentRecord record = newRecord("key-fault-" + stage.name());
      DeploymentRecordStore store =
          new DeploymentRecordStore(
              root,
              new DeploymentRecordStore.CommitHook() {
                @Override
                public void before(DeploymentRecordStore.CommitStage actual) throws IOException {
                  if (actual == stage && stage != DeploymentRecordStore.CommitStage.AFTER_MOVE) {
                    throw new IOException("injected");
                  }
                }

                @Override
                public void after(DeploymentRecordStore.CommitStage actual) throws IOException {
                  if (actual == stage) {
                    throw new IOException("injected");
                  }
                }
              });
      DeploymentException failure =
          assertThrows(DeploymentException.class, () -> store.create(record));
      assertEquals("deployments.recovery-blocked", failure.code());
      assertEquals(0, countFiles(store.transactionsDir(), "*.tmp"));
      if (stage == DeploymentRecordStore.CommitStage.AFTER_MOVE) {
        // The atomic replace already happened, so recovery must read the committed record.
        assertEquals(record.id(), store.read(record.id()).id());
        assertEquals(1, countFiles(store.transactionsDir(), "dep-*.json"));
      } else {
        assertEquals(0, countFiles(store.transactionsDir(), "dep-*.json"));
      }
    }
  }

  @Test
  void idempotencyKeyReservesExactlyOneDeployment() throws Exception {
    IdempotencyStore store = new IdempotencyStore(data("idem"));
    String id = DeploymentIds.generate();
    IdempotencyStore.Entry first = store.reserve("deploy-1", FINGERPRINT, id, NOW);
    IdempotencyStore.Entry repeat = store.reserve("deploy-1", FINGERPRINT, id, NOW);
    assertEquals(id, repeat.deploymentId());
    assertEquals(first.keyHash(), repeat.keyHash());
    assertNotNull(store.find("deploy-1"));

    String hashedFile = DeploymentHash.sha256Hex("deploy-1") + ".json";
    Path entry = storeFileName(data("idem"), hashedFile);
    assertTrue(Files.isRegularFile(entry));
    assertFalse(entry.getFileName().toString().contains("deploy-1"));

    String other = "cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc";
    assertThrows(
        DeploymentException.class,
        () -> store.reserve("deploy-1", other, DeploymentIds.generate(), NOW));
    assertThrows(DeploymentException.class, () -> store.reserve("../bad", FINGERPRINT, id, NOW));
  }

  @Test
  void advisoryLockRejectsSecondOwnerUntilClosed() throws Exception {
    DeploymentLock first = DeploymentLock.acquire(data("lock"));
    assertTrue(first.isHeld());
    assertTrue(DeploymentHash.isLowerHex64(first.ownerToken()));
    assertEquals("deployment.lock", first.lockPath().getFileName().toString());

    DeploymentException busy =
        assertThrows(DeploymentException.class, () -> DeploymentLock.acquire(data("lock")));
    assertEquals("deployments.busy", busy.code());

    first.close();
    assertEquals(
        first.ownerToken(),
        new String(Files.readAllBytes(first.lockPath()), StandardCharsets.UTF_8));
    DeploymentLock second = DeploymentLock.acquire(data("lock"));
    assertTrue(second.isHeld());
    second.close();
  }

  private DeploymentRecord newRecord(String key) throws Exception {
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
        key,
        FINGERPRINT,
        "alice",
        DeploymentSource.API,
        NOW,
        Arrays.asList(operation));
  }

  private DeploymentRecord succeeded(DeploymentRecord uploading) throws Exception {
    DeploymentRecord validating =
        uploading.transition(
            TransitionTable.require(DeploymentState.UPLOADING, "artifacts-committed"),
            "system",
            NOW,
            0L,
            null);
    DeploymentRecord withReport = validating.withValidationReport("validation-1", NOW);
    DeploymentRecord staged =
        withReport.transition(
            TransitionTable.require(DeploymentState.VALIDATING, "validation-passed"),
            "system",
            NOW,
            0L,
            null);
    DeploymentRecord snapshotting =
        staged.transition(
            TransitionTable.require(DeploymentState.STAGED, "approval-not-required"),
            "system",
            NOW,
            0L,
            null);
    Map<String, Object> snapshots = new LinkedHashMap<String, Object>();
    snapshots.put("plugins/example.jar", "absent");
    DeploymentRecord withSnapshots = snapshotting.withSnapshots(snapshots, NOW);
    DeploymentRecord applying =
        withSnapshots.transition(
            TransitionTable.require(DeploymentState.SNAPSHOTTING, "snapshots-committed"),
            "system",
            NOW,
            0L,
            null);
    DeploymentRecord verifying =
        applying.transition(
            TransitionTable.require(DeploymentState.APPLYING, "manifest-applied-no-restart"),
            "system",
            NOW,
            0L,
            null);
    return verifying.transition(
        TransitionTable.require(DeploymentState.VERIFYING, "checks-passed"),
        "system",
        NOW,
        0L,
        null);
  }

  private Path data(String name) {
    return tempDir.resolve(name);
  }

  private static Path storeFileName(Path dataRoot, String name) {
    return dataRoot.resolve("transactions").resolve("idempotency").resolve(name);
  }

  private static int countFiles(Path directory, String glob) throws IOException {
    int count = 0;
    try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory, glob)) {
      for (Path ignored : stream) {
        count++;
      }
    }
    return count;
  }
}
