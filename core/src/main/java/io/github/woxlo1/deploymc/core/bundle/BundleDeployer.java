package io.github.woxlo1.deploymc.core.bundle;

import io.github.woxlo1.deploymc.core.deploy.DeploymentBeginRequest;
import io.github.woxlo1.deploymc.core.deploy.DeploymentBeginResult;
import io.github.woxlo1.deploymc.core.deploy.DeploymentCoordinator;
import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentHash;
import io.github.woxlo1.deploymc.core.deploy.DeploymentOperation;
import io.github.woxlo1.deploymc.core.deploy.DeploymentRecord;
import io.github.woxlo1.deploymc.core.files.FileContent;
import io.github.woxlo1.deploymc.core.files.FileInfo;
import io.github.woxlo1.deploymc.core.files.FileOperationException;
import io.github.woxlo1.deploymc.core.files.FileOperationsService;
import io.github.woxlo1.deploymc.core.files.ReadRange;
import io.github.woxlo1.deploymc.core.files.SnapshotEntry;
import io.github.woxlo1.deploymc.core.files.SnapshotRequest;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import io.github.woxlo1.deploymc.core.snapshot.CaptureResult;
import io.github.woxlo1.deploymc.core.snapshot.SnapshotRecord;
import io.github.woxlo1.deploymc.core.snapshot.SnapshotStore;
import io.github.woxlo1.deploymc.core.snapshot.SnapshotStoreException;
import io.github.woxlo1.deploymc.core.staging.ApplicationDecisionResolver;
import io.github.woxlo1.deploymc.core.staging.ApplicationObservation;
import io.github.woxlo1.deploymc.core.staging.ApplicationStrategy;
import io.github.woxlo1.deploymc.core.staging.CapabilityState;
import io.github.woxlo1.deploymc.core.staging.StagingManager;
import io.github.woxlo1.deploymc.core.staging.StagingRequest;
import io.github.woxlo1.deploymc.core.staging.TargetLoadState;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Host-controlled all-or-nothing bundle apply boundary.
 *
 * <p>The deployer plans every target, stages every artifact, captures one snapshot per operation,
 * persists the snapshot ids, only then enters {@code APPLYING}, and rolls the whole bundle back in
 * reverse operation order when a later phase fails. A declared health check is never reported as
 * passed: it is persisted as {@code NOT_RUN} and a non-restart bundle that declares one fails
 * closed and rolls back.
 *
 * <p>The supplied {@link FileOperationsService} must be wired with a {@code SnapshotHook}; the
 * authoritative bundle snapshots are captured here before apply, so the hook may be inert, but it
 * is still the file-service boundary that refuses destructive writes without a snapshot.
 */
public final class BundleDeployer {

  private static final String SYSTEM_ACTOR = "system";
  private static final long ROLLBACK_ATTEMPTS = 1L;
  private static final ApplicationObservation NON_PLUGIN_OBSERVATION = nonPluginObservation();

  private final DeploymentCoordinator coordinator;
  private final StagingManager staging;
  private final SnapshotStore snapshots;
  private final SandboxResolver targetResolver;
  private final FileOperationsService files;

  public BundleDeployer(
      DeploymentCoordinator coordinator,
      StagingManager staging,
      SnapshotStore snapshots,
      SandboxResolver targetResolver,
      FileOperationsService files) {
    if (coordinator == null
        || staging == null
        || snapshots == null
        || targetResolver == null
        || files == null) {
      throw new IllegalArgumentException("bundle deployer input");
    }
    this.coordinator = coordinator;
    this.staging = staging;
    this.snapshots = snapshots;
    this.targetResolver = targetResolver;
    this.files = files;
  }

  /** Runs one bundle transaction. Input errors are thrown before any record is created. */
  public BundleResult deploy(BundleRequest request) throws DeploymentException {
    if (request == null) {
      throw BundleLimits.invalid("bundle deploy request");
    }
    BundlePlan plan = BundlePlanner.plan(request, targetResolver, files);
    validatePluginApplications(request, plan);

    List<DeploymentOperation> manifest = plan.deploymentManifest(targetResolver.rootIdentity());
    DeploymentBeginRequest beginRequest =
        DeploymentBeginRequest.builder()
            .idempotencyKey(request.idempotencyKey())
            .idempotencyFingerprint(request.idempotencyFingerprint())
            .requester(request.requester())
            .source(request.source())
            .manifest(manifest)
            .build();
    DeploymentBeginResult begun = coordinator.begin(beginRequest);
    if (begun.reused()) {
      return BundleResult.reused(begun.record(), plan);
    }

    DeploymentRecord record =
        coordinator.transition(begun.record().id(), "start-upload", request.requester(), 0L, null);

    try {
      stageArtifacts(request, plan, record);
    } catch (DeploymentException failure) {
      DeploymentRecord failed = failWithoutWrites(record, "upload-error");
      return BundleResult.failed(failed, plan, noObservations(), healthChecks(plan), failure);
    }

    record = coordinator.transition(record.id(), "artifacts-committed", SYSTEM_ACTOR, 0L, null);
    record = coordinator.withValidationReport(record.id(), planReference(plan));
    record = coordinator.transition(record.id(), "validation-passed", SYSTEM_ACTOR, 0L, null);
    record = coordinator.transition(record.id(), "approval-not-required", SYSTEM_ACTOR, 0L, null);

    SnapshotPhase snapshotPhase;
    try {
      snapshotPhase = captureSnapshots(plan, record);
      record = snapshotPhase.record;
      snapshots.registerDeployment(record.id());
    } catch (SnapshotStoreException failure) {
      DeploymentException wrapped = snapshotFailure(failure);
      DeploymentRecord failed = failWithoutWrites(record, "snapshot-error");
      return BundleResult.failed(failed, plan, noObservations(), healthChecks(plan), wrapped);
    } catch (DeploymentException failure) {
      DeploymentRecord failed = failWithoutWrites(record, "snapshot-error");
      return BundleResult.failed(failed, plan, noObservations(), healthChecks(plan), failure);
    }

    record = coordinator.transition(record.id(), "snapshots-committed", SYSTEM_ACTOR, 0L, null);
    if (plan.hasDirectWrites()) {
      record = coordinator.markTargetWrite(record.id());
    }

    BundleApplyResult applied =
        new BundleApplicationHandler(files).apply(plan, snapshotPhase.preApplyRevisions);
    List<BundleObservation> observations = applied.observations();
    List<BundleHealthCheckResult> checks = healthChecks(plan);

    if (applied.failure() != null) {
      record = persistVerification(record, plan, observations, checks);
      record = coordinator.transition(record.id(), "operation-error", SYSTEM_ACTOR, 0L, null);
      return finishFailure(record, plan, observations, checks, applied.failure());
    }

    try {
      BundleVerifier.verifyApplied(plan, observations);
    } catch (DeploymentException failure) {
      record = persistVerification(record, plan, observations, checks);
      record = coordinator.transition(record.id(), "operation-error", SYSTEM_ACTOR, 0L, null);
      return finishFailure(record, plan, observations, checks, failure);
    }

    record = persistVerification(record, plan, observations, checks);

    if (plan.requiresRestart()) {
      record =
          coordinator.transition(
              record.id(), "manifest-applied-restart-needed", SYSTEM_ACTOR, 0L, null);
      return BundleResult.restartPending(record, plan, observations, checks);
    }

    record =
        coordinator.transition(record.id(), "manifest-applied-no-restart", SYSTEM_ACTOR, 0L, null);
    if (!plan.manifest().healthChecks().isEmpty()) {
      record = coordinator.transition(record.id(), "check-failed", SYSTEM_ACTOR, 0L, null);
      DeploymentException failure = BundleLimits.notAtomic("declared health checks are NOT_RUN");
      return finishFailure(record, plan, observations, checks, failure);
    }

    record = coordinator.transition(record.id(), "checks-passed", SYSTEM_ACTOR, 0L, null);
    completeRegistration(record);
    return BundleResult.succeeded(record, plan, observations, checks);
  }

  private void validatePluginApplications(BundleRequest request, BundlePlan plan)
      throws DeploymentException {
    for (BundlePlannedOperation planned : plan.operations()) {
      BundleOperationKind kind = planned.operation().kind();
      if (!kind.requiresRestart()) {
        continue;
      }
      if (request.application() == null) {
        throw new DeploymentException(
            DeploymentException.Reason.APPLICATION_UNSUPPORTED, planned.targetPath());
      }
      ApplicationStrategy strategy = ApplicationDecisionResolver.decide(request.application());
      if (!strategy.requiresRestart()) {
        throw new DeploymentException(
            DeploymentException.Reason.APPLICATION_UNSUPPORTED, planned.targetPath());
      }
    }
  }

  private void stageArtifacts(BundleRequest request, BundlePlan plan, DeploymentRecord record)
      throws DeploymentException {
    for (BundlePlannedOperation planned : plan.operations()) {
      BundleOperationKind kind = planned.operation().kind();
      if (!kind.requiresStaging()) {
        continue;
      }
      ApplicationObservation observation =
          kind.requiresRestart() ? request.application() : NON_PLUGIN_OBSERVATION;
      StagingRequest stagingRequest =
          StagingRequest.of(
              record.id(),
              planned.operation().index(),
              planned.target(),
              targetResolver.rootIdentity(),
              request.dataFolders(),
              planned.artifact(),
              planned.operation().declaredSha256(),
              observation);
      staging.stage(stagingRequest, targetResolver, record.createdAt());
    }
  }

  private SnapshotPhase captureSnapshots(BundlePlan plan, DeploymentRecord record)
      throws DeploymentException, SnapshotStoreException {
    List<SnapshotEntry> entries = new ArrayList<SnapshotEntry>();
    for (BundlePlannedOperation planned : plan.operations()) {
      entries.add(snapshotEntry(planned.targetPath()));
    }
    SnapshotRequest request =
        new SnapshotRequest(
            targetResolver.root().toString(),
            "before-deploy",
            entries,
            record.requester(),
            record.id(),
            null);
    CaptureResult captured = snapshots.captureDetailed(request);
    List<String> ids = captured.snapshotIds();
    if (ids.size() != plan.operations().size()) {
      throw BundleLimits.notAtomic("bundle snapshot count");
    }

    Map<String, Object> snapshotMap = new LinkedHashMap<String, Object>();
    Map<String, String> revisions = new LinkedHashMap<String, String>();
    for (int index = 0; index < ids.size(); index++) {
      BundlePlannedOperation planned = plan.operations().get(index);
      String snapshotId = ids.get(index);
      SnapshotRecord snapshot = snapshots.read(snapshotId);
      if (!record.id().equals(snapshot.deploymentId())) {
        throw BundleLimits.notAtomic("bundle snapshot owner " + planned.targetPath());
      }
      snapshotMap.put(planned.targetPath(), snapshotId);
      if (snapshot.kind().hasContent()) {
        revisions.put(planned.targetPath(), snapshot.hash());
      }
    }
    DeploymentRecord updated = coordinator.withSnapshots(record.id(), snapshotMap);
    return new SnapshotPhase(updated, revisions);
  }

  private SnapshotEntry snapshotEntry(String path) throws DeploymentException {
    try {
      FileContent content = files.read(path, ReadRange.full());
      return SnapshotEntry.file(path, content.content(), content.revision());
    } catch (FileOperationException failure) {
      if (failure.reason() != FileOperationException.Reason.NOT_FOUND) {
        throw new DeploymentException(DeploymentException.Reason.BUNDLE_CONFLICT, failure, path);
      }
      return SnapshotEntry.deleted(path);
    }
  }

  private DeploymentRecord persistVerification(
      DeploymentRecord record,
      BundlePlan plan,
      List<BundleObservation> observations,
      List<BundleHealthCheckResult> healthChecks)
      throws DeploymentException {
    List<Map<String, Object>> checks = new ArrayList<Map<String, Object>>();
    for (BundleObservation observation : observations) {
      checks.add(checkEntry("operation." + observation.index(), observation.status().wire()));
    }
    for (BundleHealthCheckResult result : healthChecks) {
      checks.add(checkEntry("health." + result.kind().wire(), result.result()));
    }
    long timeoutSeconds = 0L;
    for (BundleHealthCheck check : plan.manifest().healthChecks()) {
      timeoutSeconds = Math.max(timeoutSeconds, check.timeoutSeconds());
    }
    return coordinator.withVerification(record.id(), timeoutSeconds, checks);
  }

  private BundleResult finishFailure(
      DeploymentRecord record,
      BundlePlan plan,
      List<BundleObservation> observations,
      List<BundleHealthCheckResult> healthChecks,
      DeploymentException failure)
      throws DeploymentException {
    if (!record.targetWritesOccurred()) {
      return BundleResult.failed(record, plan, observations, healthChecks, failure);
    }
    return rollback(record, plan, observations, healthChecks, failure);
  }

  private BundleResult rollback(
      DeploymentRecord record,
      BundlePlan plan,
      List<BundleObservation> observations,
      List<BundleHealthCheckResult> healthChecks,
      DeploymentException failure)
      throws DeploymentException {
    DeploymentRecord current =
        coordinator.transition(
            record.id(), "target-modified", SYSTEM_ACTOR, ROLLBACK_ATTEMPTS, null);
    List<String> order = reversedSnapshotIds(current, plan);
    current = coordinator.withRollback(current.id(), order, ROLLBACK_ATTEMPTS, null);

    DeploymentRecord restored;
    try {
      for (int index = plan.operations().size() - 1; index >= 0; index--) {
        BundlePlannedOperation planned = plan.operations().get(index);
        String path = planned.targetPath();
        Object rawId = current.snapshots().get(path);
        if (!(rawId instanceof String)) {
          throw BundleLimits.notAtomic("bundle rollback snapshot " + path);
        }
        String snapshotId = (String) rawId;
        SnapshotRecord snapshot = snapshots.read(snapshotId);
        String expectedRevision = liveRevision(path);
        snapshots.restoreForDeployment(
            current.id(), snapshotId, path, expectedRevision, current.requester());
        verifyRestored(path, snapshot);
      }
      restored = coordinator.withRollback(current.id(), order, ROLLBACK_ATTEMPTS, "restored");
      restored =
          coordinator.transition(
              restored.id(), "restore-verified", SYSTEM_ACTOR, ROLLBACK_ATTEMPTS, null);
    } catch (SnapshotStoreException restoreFailure) {
      return incompleteRollback(current, order, plan, observations, healthChecks, restoreFailure);
    } catch (DeploymentException restoreFailure) {
      return incompleteRollback(current, order, plan, observations, healthChecks, restoreFailure);
    }
    completeRegistration(restored);
    return BundleResult.rolledBack(restored, plan, observations, healthChecks, failure);
  }

  private BundleResult incompleteRollback(
      DeploymentRecord record,
      List<String> order,
      BundlePlan plan,
      List<BundleObservation> observations,
      List<BundleHealthCheckResult> healthChecks,
      Throwable cause)
      throws DeploymentException {
    DeploymentException incomplete =
        new DeploymentException(
            DeploymentException.Reason.ROLLBACK_INCOMPLETE, cause, "bundle rollback");
    DeploymentRecord current =
        coordinator.withRollback(
            record.id(),
            order,
            ROLLBACK_ATTEMPTS,
            DeploymentException.Reason.ROLLBACK_INCOMPLETE.code());
    current =
        coordinator.transition(
            current.id(), "restore-error", SYSTEM_ACTOR, ROLLBACK_ATTEMPTS, null);
    current =
        coordinator.transition(
            current.id(), "safe-state-entered", SYSTEM_ACTOR, ROLLBACK_ATTEMPTS, null);
    return BundleResult.failed(current, plan, observations, healthChecks, incomplete);
  }

  private DeploymentRecord failWithoutWrites(DeploymentRecord record, String trigger)
      throws DeploymentException {
    return coordinator.transition(record.id(), trigger, SYSTEM_ACTOR, 0L, null);
  }

  private void completeRegistration(DeploymentRecord record) throws DeploymentException {
    try {
      snapshots.completeDeployment(record.id());
    } catch (SnapshotStoreException failure) {
      throw snapshotFailure(failure);
    }
  }

  private void verifyRestored(String path, SnapshotRecord snapshot) throws DeploymentException {
    switch (snapshot.kind()) {
      case DELETED:
        requireAbsent(path);
        return;
      case DIRECTORY:
        requireDirectory(path);
        return;
      default:
        FileContent content = read(path);
        String digest = DeploymentHash.sha256Hex(content.content());
        if (content.content().length != snapshot.size()
            || snapshot.hashHex() == null
            || !snapshot.hashHex().equals(digest)) {
          throw BundleLimits.notAtomic("restored digest " + path);
        }
    }
  }

  private void requireAbsent(String path) throws DeploymentException {
    try {
      FileInfo info = files.stat(path);
      if (info != null) {
        throw BundleLimits.notAtomic("restored target exists " + path);
      }
    } catch (FileOperationException failure) {
      if (failure.reason() != FileOperationException.Reason.NOT_FOUND) {
        throw new DeploymentException(DeploymentException.Reason.BUNDLE_NOT_ATOMIC, failure, path);
      }
    }
  }

  private void requireDirectory(String path) throws DeploymentException {
    try {
      FileInfo info = files.stat(path);
      if (info == null || !info.directory()) {
        throw BundleLimits.notAtomic("restored directory " + path);
      }
    } catch (FileOperationException failure) {
      throw new DeploymentException(DeploymentException.Reason.BUNDLE_NOT_ATOMIC, failure, path);
    }
  }

  private FileContent read(String path) throws DeploymentException {
    try {
      return files.read(path, ReadRange.full());
    } catch (FileOperationException failure) {
      throw new DeploymentException(DeploymentException.Reason.BUNDLE_NOT_ATOMIC, failure, path);
    }
  }

  private String liveRevision(String path) throws DeploymentException {
    try {
      FileInfo info = files.stat(path);
      return info == null || info.directory() ? null : info.revision();
    } catch (FileOperationException failure) {
      if (failure.reason() == FileOperationException.Reason.NOT_FOUND) {
        return null;
      }
      throw new DeploymentException(DeploymentException.Reason.BUNDLE_NOT_ATOMIC, failure, path);
    }
  }

  private List<String> reversedSnapshotIds(DeploymentRecord record, BundlePlan plan)
      throws DeploymentException {
    List<String> result = new ArrayList<String>();
    for (int index = plan.operations().size() - 1; index >= 0; index--) {
      String path = plan.operations().get(index).targetPath();
      Object rawId = record.snapshots().get(path);
      if (!(rawId instanceof String)) {
        throw BundleLimits.notAtomic("bundle rollback snapshot " + path);
      }
      result.add((String) rawId);
    }
    return Collections.unmodifiableList(result);
  }

  private static List<BundleObservation> noObservations() {
    return Collections.emptyList();
  }

  private static List<BundleHealthCheckResult> healthChecks(BundlePlan plan) {
    return BundleResult.healthChecks(plan);
  }

  private static Map<String, Object> checkEntry(String name, String result) {
    Map<String, Object> check = new LinkedHashMap<String, Object>();
    check.put("name", name);
    check.put("result", result);
    return check;
  }

  private static String planReference(BundlePlan plan) {
    StringBuilder source = new StringBuilder();
    for (BundlePlannedOperation planned : plan.operations()) {
      BundleOperation operation = planned.operation();
      source
          .append(operation.index())
          .append('|')
          .append(operation.kind().wire())
          .append('|')
          .append(planned.targetPath())
          .append('|')
          .append(operation.declaredSha256() == null ? "-" : operation.declaredSha256())
          .append('|')
          .append(operation.byteCount() == null ? "-" : operation.byteCount())
          .append('\n');
    }
    return "bundle-plan:sha256:"
        + DeploymentHash.sha256Hex(source.toString().getBytes(StandardCharsets.UTF_8));
  }

  private static DeploymentException snapshotFailure(SnapshotStoreException failure) {
    return new DeploymentException(
        DeploymentException.Reason.BUNDLE_NOT_ATOMIC, failure, "bundle snapshot");
  }

  private static ApplicationObservation nonPluginObservation() {
    try {
      return ApplicationObservation.of(
          TargetLoadState.UNLOADED,
          CapabilityState.UNAVAILABLE,
          CapabilityState.UNAVAILABLE,
          CapabilityState.AVAILABLE);
    } catch (DeploymentException impossible) {
      throw new IllegalStateException("non-plugin observation", impossible);
    }
  }

  private static final class SnapshotPhase {
    private final DeploymentRecord record;
    private final Map<String, String> preApplyRevisions;

    private SnapshotPhase(DeploymentRecord record, Map<String, String> preApplyRevisions) {
      this.record = record;
      this.preApplyRevisions =
          Collections.unmodifiableMap(new LinkedHashMap<String, String>(preApplyRevisions));
    }
  }
}
