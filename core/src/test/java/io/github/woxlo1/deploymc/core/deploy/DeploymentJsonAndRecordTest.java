package io.github.woxlo1.deploymc.core.deploy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxRejectionException;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DeploymentJsonAndRecordTest {

  private static final Instant NOW = Instant.parse("2026-11-30T10:00:00Z");
  private static final String ID = "dep-00000000000000000000000000000000";
  private static final String FINGERPRINT =
      "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";

  @TempDir Path tempDir;

  @Test
  void initialRecordIsCanonicalAndRoundTrips() throws Exception {
    DeploymentRecord record = newRecord();
    String canonical = record.toJson();
    assertTrue(canonical.startsWith("{\"approval\":null,\"createdAt\":"));
    assertFalse(canonical.contains("\n"));
    assertFalse(canonical.contains(": "));
    assertEquals(DeploymentState.CREATED, record.state());
    assertEquals(1, record.history().size());
    assertEquals("deploy.created", record.history().get(0).get("reasonCode"));

    DeploymentRecord parsed = DeploymentRecord.parse(record.toJsonBytes());
    assertEquals(canonical, parsed.toJson());
    assertEquals(record.id(), parsed.id());
    assertEquals(record.manifest().get(0).path(), parsed.manifest().get(0).path());
  }

  @Test
  void nonCanonicalAndOversizedBytesAreRejected() throws Exception {
    byte[] canonical = newRecord().toJsonBytes();
    byte[] bom = new byte[canonical.length + 3];
    bom[0] = (byte) 0xef;
    bom[1] = (byte) 0xbb;
    bom[2] = (byte) 0xbf;
    System.arraycopy(canonical, 0, bom, 3, canonical.length);
    assertCorrupt(bom);

    byte[] trailing = Arrays.copyOf(canonical, canonical.length + 1);
    trailing[canonical.length] = (byte) '\n';
    assertCorrupt(trailing);

    String floatJson =
        new String(canonical, StandardCharsets.UTF_8)
            .replace("\"schemaVersion\":1", "\"schemaVersion\":1.0");
    assertCorrupt(floatJson.getBytes(StandardCharsets.UTF_8));

    String badId = new String(canonical, StandardCharsets.UTF_8).replace(ID, "not-a-deployment-id");
    assertCorrupt(badId.getBytes(StandardCharsets.UTF_8));

    assertCorrupt(new byte[DeploymentJson.MAX_RECORD_BYTES + 1]);
  }

  @Test
  void approvalCannotBeGivenByRequester() throws Exception {
    DeploymentRecord staged = staged();
    Transition approve = TransitionTable.require(DeploymentState.STAGED, "approval-required");
    DeploymentRecord waiting = staged.transition(approve, "alice", NOW, 0L, null);
    assertEquals(DeploymentState.AWAITING_APPROVAL, waiting.state());

    Transition approveTransition =
        TransitionTable.require(DeploymentState.AWAITING_APPROVAL, "approve");
    assertThrows(
        DeploymentException.class,
        () -> waiting.transition(approveTransition, "alice", NOW, 0L, "admin"));
    DeploymentRecord approved = waiting.transition(approveTransition, "bob", NOW, 0L, "admin");
    assertEquals(DeploymentState.APPROVED, approved.state());
    assertEquals("bob", approved.approval().get("actor"));
  }

  @Test
  void targetWritesMakeCancellationUnavailable() throws Exception {
    DeploymentRecord applying = applying();
    assertEquals(DeploymentState.APPLYING, applying.state());
    assertFalse(TransitionTable.cancellable(DeploymentState.APPLYING));
    assertThrows(
        DeploymentException.class,
        () -> TransitionTable.require(DeploymentState.APPLYING, "requester-cancel"));

    DeploymentRecord written = applying.markTargetWrites(NOW);
    assertTrue(written.targetWritesOccurred());
    Transition failed = TransitionTable.require(DeploymentState.APPLYING, "operation-error");
    DeploymentRecord failedRecord = written.transition(failed, "system", NOW, 0L, null);
    assertEquals(DeploymentState.FAILED, failedRecord.state());

    Transition rollback = TransitionTable.require(DeploymentState.FAILED, "target-modified");
    assertEquals(
        DeploymentState.ROLLING_BACK,
        failedRecord.transition(rollback, "system", NOW, 1L, null).state());
  }

  @Test
  void optionalApprovalValidationRejectsRequester() throws Exception {
    Map<String, Object> values = new LinkedHashMap<String, Object>(newRecord().values());
    Map<String, Object> approval = new LinkedHashMap<String, Object>();
    approval.put("actor", "alice");
    approval.put("role", "admin");
    approval.put("at", NOW.toString());
    values.put("approval", approval);
    assertThrows(IllegalArgumentException.class, () -> DeploymentJson.validate(values));
  }

  @Test
  void manifestPathsMustComeFromTheSandboxResolver() throws Exception {
    SandboxResolver resolver = new SandboxResolver(tempDir);
    assertThrows(
        SandboxRejectionException.class,
        () -> resolver.resolve("../escape.jar", SandboxAccessMode.WRITE));
  }

  private DeploymentRecord newRecord() throws Exception {
    List<DeploymentOperation> manifest = new ArrayList<DeploymentOperation>();
    manifest.add(operation("plugins/example.jar"));
    return DeploymentRecord.create(
        ID, "key-1", FINGERPRINT, "alice", DeploymentSource.API, NOW, manifest);
  }

  private DeploymentOperation operation(String path) throws Exception {
    SandboxResolver resolver = new SandboxResolver(tempDir);
    return DeploymentOperation.of(
        resolver.resolve(path, SandboxAccessMode.WRITE),
        resolver.rootIdentity(),
        "plugin-jar",
        "artifact-1",
        FINGERPRINT,
        true);
  }

  private DeploymentRecord staged() throws Exception {
    DeploymentRecord created = newRecord();
    DeploymentRecord uploading =
        created.transition(
            TransitionTable.require(DeploymentState.CREATED, "start-upload"),
            "alice",
            NOW,
            0L,
            null);
    DeploymentRecord validating =
        uploading.transition(
            TransitionTable.require(DeploymentState.UPLOADING, "artifacts-committed"),
            "system",
            NOW,
            0L,
            null);
    DeploymentRecord withReport = validating.withValidationReport("validation-report-1", NOW);
    return withReport.transition(
        TransitionTable.require(DeploymentState.VALIDATING, "validation-passed"),
        "system",
        NOW,
        0L,
        null);
  }

  private DeploymentRecord applying() throws Exception {
    DeploymentRecord staged = staged();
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
    assertNotNull(withSnapshots.snapshots().get("plugins/example.jar"));
    return withSnapshots.transition(
        TransitionTable.require(DeploymentState.SNAPSHOTTING, "snapshots-committed"),
        "system",
        NOW,
        0L,
        null);
  }

  private static void assertCorrupt(byte[] bytes) {
    DeploymentException failure =
        assertThrows(DeploymentException.class, () -> DeploymentRecord.parse(bytes));
    assertEquals("deployments.record-corrupt", failure.code());
  }
}
