package io.github.woxlo1.deploymc.core.staging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentHash;
import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxPath;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Collections;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Server-free staging manager behavior with real sandboxes and deterministic fault injection. */
class StagingManagerTest {

  private static final byte[] ARTIFACT = "demo-plugin-2.0.0".getBytes(StandardCharsets.UTF_8);
  private static final String DIGEST = DeploymentHash.sha256Hex(ARTIFACT);
  private static final Instant CREATED_AT = Instant.parse("2026-11-30T00:00:00Z");

  @TempDir Path tempDir;

  @Test
  void stagesArtifactCommitsCanonicalManifestAndVerifiesAppliedDigest() throws Exception {
    Fixture fixture = Fixture.create(tempDir, "demo-1.0.jar");
    StagingResult result = fixture.stageSafeUpdate();

    assertEquals(ApplicationStrategy.UPDATE_FOLDER, result.strategy());
    assertTrue(Files.isRegularFile(fixture.artifactPath()));
    assertTrue(Files.isRegularFile(fixture.manifestPath()));
    assertNoPartFiles(fixture);

    StagingManifest stored = fixture.manager.readManifest("dep-1");
    assertEquals(result.manifest().toJson(), stored.toJson());
    StagingArtifact artifact = stored.artifact(0);
    assertNotNull(artifact);
    assertEquals("demo-1.0.jar", artifact.target());
    assertEquals(DIGEST, artifact.declaredSha256());
    assertEquals(DIGEST, artifact.stagedSha256());
    assertEquals(ARTIFACT.length, artifact.byteCount());

    assertEquals(
        artifact,
        fixture.manager.verifyApplied(
            "dep-1",
            0,
            fixture.target,
            fixture.targetResolver.rootIdentity(),
            Collections.singletonList(fixture.dataFolder),
            DIGEST,
            fixture.targetResolver));
    assertEquals(
        DeploymentException.Reason.HASH_MISMATCH.code(),
        assertThrows(
                DeploymentException.class,
                () ->
                    fixture.manager.verifyApplied(
                        "dep-1",
                        0,
                        fixture.target,
                        fixture.targetResolver.rootIdentity(),
                        Collections.singletonList(fixture.dataFolder),
                        StagingArtifactTestHash.OTHER,
                        fixture.targetResolver))
            .code());
  }

  @Test
  void refusesDataFolderTargetsBeforeSelectingAnyStrategy() throws Exception {
    Fixture fixture = Fixture.create(tempDir, "demo/demo-1.0.jar");
    assertEquals(
        DeploymentException.Reason.DATA_FOLDER_PROTECTED.code(),
        assertThrows(
                DeploymentException.class,
                () ->
                    fixture.manager.stage(
                        fixture.request(
                            fixture.target,
                            Collections.singletonList(fixture.dataFolder),
                            fixture.safeObservation()),
                        fixture.targetResolver,
                        CREATED_AT))
            .code());
    assertFalse(Files.exists(fixture.manifestPath()));
  }

  @Test
  void refusesApplicationWhenNoSafeStrategyExists() throws Exception {
    Fixture fixture = Fixture.create(tempDir, "demo-1.0.jar");
    StagingRequest request =
        fixture.request(
            fixture.target,
            Collections.singletonList(fixture.dataFolder),
            ApplicationObservation.of(
                TargetLoadState.LOADED,
                CapabilityState.UNAVAILABLE,
                CapabilityState.UNAVAILABLE,
                CapabilityState.AVAILABLE));
    assertEquals(
        DeploymentException.Reason.APPLICATION_UNSUPPORTED.code(),
        assertThrows(
                DeploymentException.class,
                () -> fixture.manager.stage(request, fixture.targetResolver, CREATED_AT))
            .code());
    assertFalse(Files.exists(fixture.manifestPath()));
  }

  @Test
  void rejectsUploadDigestMismatchBeforeAnyWrite() throws Exception {
    Fixture fixture = Fixture.create(tempDir, "demo-1.0.jar");
    assertEquals(
        DeploymentException.Reason.HASH_MISMATCH.code(),
        assertThrows(
                DeploymentException.class,
                () ->
                    StagingRequest.of(
                        "dep-1",
                        0,
                        fixture.target,
                        fixture.targetResolver.rootIdentity(),
                        Collections.singletonList(fixture.dataFolder),
                        ARTIFACT,
                        StagingArtifactTestHash.OTHER,
                        fixture.safeObservation()))
            .code());
    assertFalse(Files.exists(fixture.manifestPath()));
  }

  @Test
  void detectsCommittedArtifactTamperingAndRestoresNoManifest() throws Exception {
    Fixture fixture = Fixture.create(tempDir, "demo-1.0.jar");
    StagingCrashPoint tamper =
        new StagingCrashPoint() {
          @Override
          public void beforeCommit(StagingCommit commit) {}

          @Override
          public void afterCommit(StagingCommit commit) {
            if (commit == StagingCommit.ARTIFACT) {
              try {
                Files.write(fixture.artifactPath(), "tampered".getBytes(StandardCharsets.UTF_8));
              } catch (Exception failure) {
                throw new IllegalStateException(failure);
              }
            }
          }
        };
    StagingManager manager = fixture.managerWith(tamper);

    assertEquals(
        DeploymentException.Reason.HASH_MISMATCH.code(),
        assertThrows(
                DeploymentException.class,
                () -> manager.stage(fixture.safeRequest(), fixture.targetResolver, CREATED_AT))
            .code());
    assertFalse(Files.exists(fixture.manifestPath()));
    assertFalse(Files.exists(fixture.artifactPath()));
    assertNoPartFiles(fixture);
  }

  @Test
  void crashBeforeArtifactCommitLeavesNoFinalArtifact() throws Exception {
    Fixture fixture = Fixture.create(tempDir, "demo-1.0.jar");
    StagingManager manager = fixture.managerWith(Crash.before(StagingCommit.ARTIFACT));

    assertEquals(
        DeploymentException.Reason.STAGING_INVALID.code(),
        assertThrows(
                DeploymentException.class,
                () -> manager.stage(fixture.safeRequest(), fixture.targetResolver, CREATED_AT))
            .code());
    assertFalse(Files.exists(fixture.artifactPath()));
    assertFalse(Files.exists(fixture.manifestPath()));
    assertNoPartFiles(fixture);
  }

  @Test
  void crashAfterArtifactCommitRollsBackTheArtifact() throws Exception {
    Fixture fixture = Fixture.create(tempDir, "demo-1.0.jar");
    StagingManager manager = fixture.managerWith(Crash.after(StagingCommit.ARTIFACT));

    assertEquals(
        DeploymentException.Reason.STAGING_INVALID.code(),
        assertThrows(
                DeploymentException.class,
                () -> manager.stage(fixture.safeRequest(), fixture.targetResolver, CREATED_AT))
            .code());
    assertFalse(Files.exists(fixture.artifactPath()));
    assertFalse(Files.exists(fixture.manifestPath()));
    assertNoPartFiles(fixture);
  }

  @Test
  void crashBeforeManifestCommitRemovesTheStagedArtifact() throws Exception {
    Fixture fixture = Fixture.create(tempDir, "demo-1.0.jar");
    StagingManager manager = fixture.managerWith(Crash.before(StagingCommit.MANIFEST));

    assertEquals(
        DeploymentException.Reason.STAGING_INVALID.code(),
        assertThrows(
                DeploymentException.class,
                () -> manager.stage(fixture.safeRequest(), fixture.targetResolver, CREATED_AT))
            .code());
    assertFalse(Files.exists(fixture.artifactPath()));
    assertFalse(Files.exists(fixture.manifestPath()));
    assertNoPartFiles(fixture);
  }

  @Test
  void crashAfterManifestCommitKeepsAConsistentTransaction() throws Exception {
    Fixture fixture = Fixture.create(tempDir, "demo-1.0.jar");
    StagingManager manager = fixture.managerWith(Crash.after(StagingCommit.MANIFEST));

    assertEquals(
        DeploymentException.Reason.STAGING_INVALID.code(),
        assertThrows(
                DeploymentException.class,
                () -> manager.stage(fixture.safeRequest(), fixture.targetResolver, CREATED_AT))
            .code());
    assertTrue(Files.isRegularFile(fixture.artifactPath()));
    assertTrue(Files.isRegularFile(fixture.manifestPath()));
    assertEquals(DIGEST, manager.readManifest("dep-1").artifact(0).stagedSha256());
    assertNoPartFiles(fixture);
  }

  private static void assertNoPartFiles(Fixture fixture) throws Exception {
    try (Stream<Path> paths = Files.walk(fixture.stagingRoot)) {
      assertFalse(
          paths.anyMatch(path -> path.getFileName().toString().endsWith(".part")),
          "no .part file may remain under a final name");
    }
  }

  private static final class Fixture {
    final Path stagingRoot;
    final SandboxResolver stagingResolver;
    final Path pluginsRoot;
    final SandboxResolver targetResolver;
    final SandboxPath target;
    final SandboxPath dataFolder;
    final StagingManager manager;

    private Fixture(
        Path stagingRoot,
        SandboxResolver stagingResolver,
        Path pluginsRoot,
        SandboxResolver targetResolver,
        SandboxPath target,
        SandboxPath dataFolder) {
      this.stagingRoot = stagingRoot;
      this.stagingResolver = stagingResolver;
      this.pluginsRoot = pluginsRoot;
      this.targetResolver = targetResolver;
      this.target = target;
      this.dataFolder = dataFolder;
      this.manager = new StagingManager(stagingResolver);
    }

    static Fixture create(Path tempDir, String targetRelative) throws Exception {
      Path stagingRoot = Files.createDirectories(tempDir.resolve(".deploymc/staging"));
      Path pluginsRoot = Files.createDirectories(tempDir.resolve("plugins"));
      Files.createDirectories(pluginsRoot.resolve("demo"));
      Path targetPath = pluginsRoot.resolve(targetRelative);
      Files.createDirectories(targetPath.getParent());
      Files.write(targetPath, ARTIFACT);
      SandboxResolver stagingResolver = new SandboxResolver(stagingRoot);
      SandboxResolver targetResolver = new SandboxResolver(pluginsRoot);
      SandboxPath target = targetResolver.resolve(targetRelative, SandboxAccessMode.WRITE);
      SandboxPath dataFolder = targetResolver.resolve("demo", SandboxAccessMode.READ);
      return new Fixture(
          stagingRoot, stagingResolver, pluginsRoot, targetResolver, target, dataFolder);
    }

    StagingManager managerWith(StagingCrashPoint crashPoint) {
      return new StagingManager(stagingResolver, crashPoint);
    }

    StagingRequest safeRequest() throws Exception {
      return request(target, Collections.singletonList(dataFolder), safeObservation());
    }

    StagingRequest request(
        SandboxPath destination,
        java.util.Collection<SandboxPath> folders,
        ApplicationObservation observation)
        throws Exception {
      return StagingRequest.of(
          "dep-1",
          0,
          destination,
          targetResolver.rootIdentity(),
          folders,
          ARTIFACT,
          DIGEST,
          observation);
    }

    ApplicationObservation safeObservation() throws Exception {
      return ApplicationObservation.of(
          TargetLoadState.LOADED,
          CapabilityState.AVAILABLE,
          CapabilityState.UNAVAILABLE,
          CapabilityState.AVAILABLE);
    }

    StagingResult stageSafeUpdate() throws Exception {
      return manager.stage(safeRequest(), targetResolver, CREATED_AT);
    }

    Path artifactPath() {
      return stagingRoot.resolve("deployments/dep-1/artifacts/0-demo-1.0.jar");
    }

    Path manifestPath() {
      return stagingRoot.resolve("deployments/dep-1/manifest.json");
    }
  }

  private static final class StagingArtifactTestHash {
    static final String OTHER = "ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff";
  }

  private static final class Crash implements StagingCrashPoint {
    private final StagingCommit before;
    private final StagingCommit after;

    private Crash(StagingCommit before, StagingCommit after) {
      this.before = before;
      this.after = after;
    }

    static Crash before(StagingCommit commit) {
      return new Crash(commit, null);
    }

    static Crash after(StagingCommit commit) {
      return new Crash(null, commit);
    }

    @Override
    public void beforeCommit(StagingCommit commit) {
      if (commit == before) {
        throw new IllegalStateException("injected before " + commit);
      }
    }

    @Override
    public void afterCommit(StagingCommit commit) {
      if (commit == after) {
        throw new IllegalStateException("injected after " + commit);
      }
    }
  }
}
