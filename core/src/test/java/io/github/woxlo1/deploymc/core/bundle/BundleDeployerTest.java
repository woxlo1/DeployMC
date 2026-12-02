package io.github.woxlo1.deploymc.core.bundle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.audit.AuditJson;
import io.github.woxlo1.deploymc.core.deploy.DeploymentCoordinator;
import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentHash;
import io.github.woxlo1.deploymc.core.deploy.DeploymentSource;
import io.github.woxlo1.deploymc.core.deploy.DeploymentState;
import io.github.woxlo1.deploymc.core.files.FileOperationLimits;
import io.github.woxlo1.deploymc.core.files.FileOperationsService;
import io.github.woxlo1.deploymc.core.files.SnapshotHook;
import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxPath;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import io.github.woxlo1.deploymc.core.snapshot.SnapshotStore;
import io.github.woxlo1.deploymc.core.staging.ApplicationObservation;
import io.github.woxlo1.deploymc.core.staging.CapabilityState;
import io.github.woxlo1.deploymc.core.staging.StagingManager;
import io.github.woxlo1.deploymc.core.staging.TargetLoadState;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BundleDeployerTest {

  @TempDir Path tempDir;

  @Test
  void appliesEveryOperationAndRecordsSnapshotLinkedObservations() throws Exception {
    try (Fixture fixture = new Fixture()) {
      Files.write(fixture.server.resolve("replace.txt"), "old".getBytes(StandardCharsets.UTF_8));
      Files.write(fixture.server.resolve("delete.txt"), "gone".getBytes(StandardCharsets.UTF_8));

      byte[] created = "created-bytes".getBytes(StandardCharsets.UTF_8);
      byte[] replacement = "replacement-bytes".getBytes(StandardCharsets.UTF_8);

      List<Map<String, Object>> operations = new ArrayList<Map<String, Object>>();
      operations.add(operation(0, "CREATE_FILE", "created.txt", created, null));
      operations.add(operation(1, "REPLACE_FILE", "replace.txt", replacement, null));
      operations.add(deleteOperation(2, "delete.txt"));

      BundleManifest manifest =
          manifest("bundle-1", operations, Collections.<Map<String, Object>>emptyList());
      List<BundleArtifact> artifacts = new ArrayList<BundleArtifact>();
      artifacts.add(BundleArtifact.of(0, created));
      artifacts.add(BundleArtifact.of(1, replacement));

      BundleResult result = fixture.deployer().deploy(fixture.request(manifest, artifacts, null));

      assertEquals(DeploymentState.SUCCEEDED, result.record().state());
      assertEquals(BundleResult.Outcome.SUCCEEDED, result.outcome());
      assertNull(result.failure());
      assertEquals(3, result.observations().size());
      assertEquals(
          "created-bytes",
          new String(
              Files.readAllBytes(fixture.server.resolve("created.txt")), StandardCharsets.UTF_8));
      assertEquals(
          "replacement-bytes",
          new String(
              Files.readAllBytes(fixture.server.resolve("replace.txt")), StandardCharsets.UTF_8));
      assertFalse(Files.exists(fixture.server.resolve("delete.txt")));

      assertEquals(3, result.record().snapshots().size());
      assertEquals(3, result.record().manifest().size());
      assertNotNull(result.record().verification());
      List<?> checks = (List<?>) result.record().verification().get("checks");
      assertEquals(3, checks.size());

      assertFalse(fixture.snapshots.hasActiveDeployment());
    }
  }

  @Test
  void applyFailureRollsBackEveryOperationInReverseOrder() throws Exception {
    try (Fixture fixture = new Fixture(new FailOnNthHook(2))) {
      Files.write(fixture.server.resolve("a.txt"), "a0".getBytes(StandardCharsets.UTF_8));
      Files.write(fixture.server.resolve("b.txt"), "b0".getBytes(StandardCharsets.UTF_8));

      byte[] a1 = "a1".getBytes(StandardCharsets.UTF_8);
      byte[] b1 = "b1".getBytes(StandardCharsets.UTF_8);
      List<Map<String, Object>> operations = new ArrayList<Map<String, Object>>();
      operations.add(operation(0, "REPLACE_FILE", "a.txt", a1, null));
      operations.add(operation(1, "REPLACE_FILE", "b.txt", b1, null));
      BundleManifest manifest =
          manifest("bundle-2", operations, Collections.<Map<String, Object>>emptyList());
      List<BundleArtifact> artifacts = new ArrayList<BundleArtifact>();
      artifacts.add(BundleArtifact.of(0, a1));
      artifacts.add(BundleArtifact.of(1, b1));

      BundleResult result = fixture.deployer().deploy(fixture.request(manifest, artifacts, null));

      assertEquals(DeploymentState.ROLLED_BACK, result.record().state());
      assertEquals(BundleResult.Outcome.ROLLED_BACK, result.outcome());
      assertNotNull(result.failure());
      assertEquals(
          "a0",
          new String(Files.readAllBytes(fixture.server.resolve("a.txt")), StandardCharsets.UTF_8));
      assertEquals(
          "b0",
          new String(Files.readAllBytes(fixture.server.resolve("b.txt")), StandardCharsets.UTF_8));
      assertFalse(fixture.snapshots.hasActiveDeployment());
    }
  }

  @Test
  void rollbackFailureEntersSafeState() throws Exception {
    try (Fixture fixture = new Fixture(new CorruptSnapshotOnNthHook(2))) {
      Files.write(fixture.server.resolve("a.txt"), "a0".getBytes(StandardCharsets.UTF_8));
      Files.write(fixture.server.resolve("b.txt"), "b0".getBytes(StandardCharsets.UTF_8));

      byte[] a1 = "a1".getBytes(StandardCharsets.UTF_8);
      byte[] b1 = "b1".getBytes(StandardCharsets.UTF_8);
      List<Map<String, Object>> operations = new ArrayList<Map<String, Object>>();
      operations.add(operation(0, "REPLACE_FILE", "a.txt", a1, null));
      operations.add(operation(1, "REPLACE_FILE", "b.txt", b1, null));
      BundleManifest manifest =
          manifest("bundle-rb", operations, Collections.<Map<String, Object>>emptyList());
      List<BundleArtifact> artifacts = new ArrayList<BundleArtifact>();
      artifacts.add(BundleArtifact.of(0, a1));
      artifacts.add(BundleArtifact.of(1, b1));

      BundleResult result = fixture.deployer().deploy(fixture.request(manifest, artifacts, null));

      assertEquals(DeploymentState.SAFE_STATE, result.record().state());
      assertEquals(BundleResult.Outcome.SAFE_STATE, result.outcome());
      assertNotNull(result.failure());
      assertEquals(DeploymentException.Reason.ROLLBACK_INCOMPLETE.code(), result.failure().code());
      assertTrue(fixture.snapshots.hasActiveDeployment());
    }
  }

  @Test
  void protectedTargetsAreRejected() throws Exception {
    try (Fixture fixture = new Fixture()) {
      byte[] content = "x".getBytes(StandardCharsets.UTF_8);
      List<Map<String, Object>> operations = new ArrayList<Map<String, Object>>();
      operations.add(operation(0, "CREATE_FILE", ".deploymc/x.txt", content, null));
      BundleManifest manifest =
          manifest("bundle-protected", operations, Collections.<Map<String, Object>>emptyList());
      List<BundleArtifact> artifacts = new ArrayList<BundleArtifact>();
      artifacts.add(BundleArtifact.of(0, content));

      DeploymentException failure =
          assertThrows(
              DeploymentException.class,
              () -> fixture.deployer().deploy(fixture.request(manifest, artifacts, null)));
      assertEquals(DeploymentException.Reason.BUNDLE_CONFLICT.code(), failure.code());
    }
  }

  @Test
  void dataFolderTargetsAreRejected() throws Exception {
    try (Fixture fixture = new Fixture()) {
      Files.createDirectories(fixture.server.resolve("plugins"));
      byte[] jar = "jar".getBytes(StandardCharsets.UTF_8);
      List<Map<String, Object>> operations = new ArrayList<Map<String, Object>>();
      operations.add(operation(0, "UPDATE_FOLDER_PLUGIN", "plugins/Demo.jar", jar, null));
      BundleManifest manifest =
          manifest("bundle-data", operations, Collections.<Map<String, Object>>emptyList());
      List<BundleArtifact> artifacts = new ArrayList<BundleArtifact>();
      artifacts.add(BundleArtifact.of(0, jar));

      SandboxPath dataFolder = fixture.targetResolver.resolve("plugins", SandboxAccessMode.READ);
      ApplicationObservation application =
          ApplicationObservation.of(
              TargetLoadState.UNLOADED,
              CapabilityState.AVAILABLE,
              CapabilityState.UNAVAILABLE,
              CapabilityState.UNAVAILABLE);

      BundleRequest request =
          BundleRequest.builder()
              .manifest(manifest)
              .artifacts(artifacts)
              .dataFolders(Collections.singletonList(dataFolder))
              .application(application)
              .idempotencyKey("idem-data")
              .idempotencyFingerprint(DeploymentHash.sha256Hex("idem-data"))
              .requester("tester")
              .source(DeploymentSource.CLI)
              .build();

      DeploymentException failure =
          assertThrows(DeploymentException.class, () -> fixture.deployer().deploy(request));
      assertEquals(DeploymentException.Reason.BUNDLE_CONFLICT.code(), failure.code());
    }
  }

  @Test
  void declaredHealthChecksFailClosedAndRollBack() throws Exception {
    try (Fixture fixture = new Fixture()) {
      byte[] content = "x".getBytes(StandardCharsets.UTF_8);
      List<Map<String, Object>> operations = new ArrayList<Map<String, Object>>();
      operations.add(operation(0, "CREATE_FILE", "x.txt", content, null));
      List<Map<String, Object>> checks = new ArrayList<Map<String, Object>>();
      Map<String, Object> check = new LinkedHashMap<String, Object>();
      check.put("kind", "SERVER_READY");
      check.put("timeoutSeconds", 30L);
      checks.add(check);
      BundleManifest manifest = manifest("bundle-3", operations, checks);
      List<BundleArtifact> artifacts = new ArrayList<BundleArtifact>();
      artifacts.add(BundleArtifact.of(0, content));

      BundleResult result = fixture.deployer().deploy(fixture.request(manifest, artifacts, null));

      assertEquals(DeploymentState.ROLLED_BACK, result.record().state());
      assertEquals(1, result.healthChecks().size());
      assertEquals(BundleHealthCheckResult.NOT_RUN, result.healthChecks().get(0).result());
      assertFalse(Files.exists(fixture.server.resolve("x.txt")));
      List<?> persisted = (List<?>) result.record().verification().get("checks");
      assertTrue(hasCheck(persisted, "health.SERVER_READY", "NOT_RUN"));
    }
  }

  @Test
  void updateFolderPluginReturnsRestartPendingAndKeepsRegistration() throws Exception {
    try (Fixture fixture = new Fixture()) {
      Files.createDirectories(fixture.server.resolve("plugins"));
      byte[] jar = "not-a-real-jar".getBytes(StandardCharsets.UTF_8);
      List<Map<String, Object>> operations = new ArrayList<Map<String, Object>>();
      operations.add(operation(0, "UPDATE_FOLDER_PLUGIN", "plugins/Demo.jar", jar, null));
      BundleManifest manifest =
          manifest("bundle-4", operations, Collections.<Map<String, Object>>emptyList());
      List<BundleArtifact> artifacts = new ArrayList<BundleArtifact>();
      artifacts.add(BundleArtifact.of(0, jar));

      ApplicationObservation application =
          ApplicationObservation.of(
              TargetLoadState.UNLOADED,
              CapabilityState.AVAILABLE,
              CapabilityState.UNAVAILABLE,
              CapabilityState.UNAVAILABLE);
      BundleResult result =
          fixture.deployer().deploy(fixture.request(manifest, artifacts, application));

      assertEquals(DeploymentState.RESTART_PENDING, result.record().state());
      assertEquals(BundleResult.Outcome.RESTART_PENDING, result.outcome());
      assertNull(result.failure());
      assertEquals(BundleObservation.Status.STAGED, result.observations().get(0).status());
      assertTrue(fixture.snapshots.hasActiveDeployment());
      assertFalse(Files.exists(fixture.server.resolve("plugins").resolve("Demo.jar")));
    }
  }

  @Test
  void duplicateTargetsAreRejectedBeforeAnyTransaction() throws Exception {
    byte[] content = "x".getBytes(StandardCharsets.UTF_8);
    List<Map<String, Object>> operations = new ArrayList<Map<String, Object>>();
    operations.add(operation(0, "CREATE_FILE", "same.txt", content, null));
    operations.add(operation(1, "REPLACE_FILE", "same.txt", content, null));
    DeploymentException failure =
        assertThrows(DeploymentException.class, () -> parseManifest(operations));
    assertEquals(DeploymentException.Reason.BUNDLE_CONFLICT.code(), failure.code());
  }

  @Test
  void artifactDigestAndByteCountAreVerified() throws Exception {
    byte[] content = "hello".getBytes(StandardCharsets.UTF_8);
    BundleOperation operation =
        BundleOperation.of(0, BundleOperationKind.CREATE_FILE, "a.txt", sha256(content), 5L, null);
    BundleManifest manifest =
        manifest(
            "bundle-6",
            singletonOperation(operation),
            Collections.<Map<String, Object>>emptyList());

    Map<Integer, byte[]> good = new LinkedHashMap<Integer, byte[]>();
    good.put(0, content);
    assertEquals(1, BundleVerifier.verifyArtifacts(manifest, good).size());

    Map<Integer, byte[]> wrongBytes = new LinkedHashMap<Integer, byte[]>();
    wrongBytes.put(0, "hellx".getBytes(StandardCharsets.UTF_8));
    assertThrows(
        DeploymentException.class, () -> BundleVerifier.verifyArtifacts(manifest, wrongBytes));
  }

  private static List<Map<String, Object>> singletonOperation(BundleOperation operation) {
    List<Map<String, Object>> operations = new ArrayList<Map<String, Object>>();
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    values.put("index", Long.valueOf(operation.index()));
    values.put("kind", operation.kind().wire());
    values.put("target", operation.target());
    values.put("declaredSha256", operation.declaredSha256());
    values.put("byteCount", operation.byteCount());
    operations.add(values);
    return operations;
  }

  private static boolean hasCheck(List<?> checks, String name, String result) {
    for (Object entry : checks) {
      @SuppressWarnings("unchecked")
      Map<String, Object> check = (Map<String, Object>) entry;
      if (name.equals(check.get("name")) && result.equals(check.get("result"))) {
        return true;
      }
    }
    return false;
  }

  private static String sha256(byte[] bytes) {
    return DeploymentHash.sha256Hex(bytes);
  }

  private static Map<String, Object> operation(
      int index, String kind, String target, byte[] artifact, String expectedRevision) {
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    values.put("index", Long.valueOf(index));
    values.put("kind", kind);
    values.put("target", target);
    if (artifact != null) {
      values.put("declaredSha256", sha256(artifact));
      values.put("byteCount", Long.valueOf(artifact.length));
    }
    if (expectedRevision != null) {
      values.put("expectedRevision", expectedRevision);
    }
    return values;
  }

  private static Map<String, Object> deleteOperation(int index, String target) {
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    values.put("index", Long.valueOf(index));
    values.put("kind", "DELETE_FILE");
    values.put("target", target);
    return values;
  }

  private static BundleManifest manifest(
      String deploymentId, List<Map<String, Object>> operations, List<Map<String, Object>> checks) {
    Map<String, Object> root = new LinkedHashMap<String, Object>();
    root.put("version", 1L);
    root.put("deploymentId", deploymentId);
    root.put("createdAt", "2026-01-01T00:00:00Z");
    root.put("operations", operations);
    root.put("healthChecks", checks);
    byte[] bytes = AuditJson.canonical(root).getBytes(StandardCharsets.UTF_8);
    try {
      return BundleManifest.parse(bytes);
    } catch (DeploymentException failure) {
      throw new AssertionError(failure);
    }
  }

  private static BundleManifest parseManifest(List<Map<String, Object>> operations)
      throws DeploymentException {
    Map<String, Object> root = new LinkedHashMap<String, Object>();
    root.put("version", 1L);
    root.put("deploymentId", "bundle-5");
    root.put("createdAt", "2026-01-01T00:00:00Z");
    root.put("operations", operations);
    root.put("healthChecks", Collections.<Map<String, Object>>emptyList());
    byte[] bytes = AuditJson.canonical(root).getBytes(StandardCharsets.UTF_8);
    return BundleManifest.parse(bytes);
  }

  private static final class CorruptSnapshotOnNthHook implements SnapshotHook {
    private final int nth;
    private int calls;

    private CorruptSnapshotOnNthHook(int nth) {
      this.nth = nth;
    }

    @Override
    public String capture(io.github.woxlo1.deploymc.core.files.SnapshotRequest request)
        throws IOException {
      calls++;
      if (calls == nth) {
        Path snapshotsDir =
            java.nio.file.Paths.get(request.rootPath())
                .resolve(".deploymc")
                .resolve("history")
                .resolve("index")
                .resolve("snapshots");
        if (Files.isDirectory(snapshotsDir)) {
          try (java.util.stream.Stream<Path> stream = Files.list(snapshotsDir)) {
            for (Path file : (Iterable<Path>) stream::iterator) {
              if (file.getFileName().toString().endsWith(".json")) {
                Files.deleteIfExists(file);
              }
            }
          }
        }
        throw new IOException("injected hook failure");
      }
      return "bundle-precaptured";
    }
  }

  private static final class FailOnNthHook implements SnapshotHook {
    private final int nth;
    private int calls;

    private FailOnNthHook(int nth) {
      this.nth = nth;
    }

    @Override
    public String capture(io.github.woxlo1.deploymc.core.files.SnapshotRequest request)
        throws IOException {
      calls++;
      if (calls == nth) {
        throw new IOException("injected hook failure");
      }
      return "bundle-precaptured";
    }
  }

  private final class Fixture implements AutoCloseable {
    private final Path server;
    private final Path dataRoot;
    private final SandboxResolver targetResolver;
    private final SnapshotStore snapshots;
    private final DeploymentCoordinator coordinator;
    private final StagingManager staging;
    private final FileOperationsService files;
    private final SnapshotHook hook;

    private Fixture() throws Exception {
      this(SnapshotHookNoop.INSTANCE);
    }

    private Fixture(SnapshotHook hook) throws Exception {
      this.server = Files.createDirectories(tempDir.resolve("server" + System.nanoTime()));
      this.dataRoot = Files.createDirectories(server.resolve(".deploymc"));
      this.targetResolver = new SandboxResolver(server);
      this.snapshots = SnapshotStore.open(server, targetResolver);
      this.coordinator = DeploymentCoordinator.open(dataRoot, Clock.systemUTC(), 2);
      Path stagingRoot = Files.createDirectories(dataRoot.resolve("staging"));
      this.staging = new StagingManager(new SandboxResolver(stagingRoot));
      this.files = new FileOperationsService(targetResolver, FileOperationLimits.defaults(), hook);
      this.hook = hook;
    }

    private BundleDeployer deployer() {
      return new BundleDeployer(coordinator, staging, snapshots, targetResolver, files);
    }

    private BundleRequest request(
        BundleManifest manifest, List<BundleArtifact> artifacts, ApplicationObservation application)
        throws DeploymentException {
      return BundleRequest.builder()
          .manifest(manifest)
          .artifacts(artifacts)
          .dataFolders(Collections.<SandboxPath>emptyList())
          .application(application)
          .idempotencyKey("idem-" + manifest.deploymentId())
          .idempotencyFingerprint(DeploymentHash.sha256Hex(manifest.deploymentId()))
          .requester("tester")
          .source(DeploymentSource.CLI)
          .build();
    }

    private SandboxPath folder(String relative) throws Exception {
      return targetResolver.resolve(relative, SandboxAccessMode.READ);
    }

    @Override
    public void close() throws IOException {
      snapshots.close();
      coordinator.close();
    }
  }

  private static final class SnapshotHookNoop implements SnapshotHook {
    private static final SnapshotHookNoop INSTANCE = new SnapshotHookNoop();

    @Override
    public String capture(io.github.woxlo1.deploymc.core.files.SnapshotRequest request) {
      return "bundle-precaptured";
    }
  }
}
