package io.github.woxlo1.deploymc.tests.staging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.deploy.DeploymentHash;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Server-free checks for the loaded-JAR staging probe used by the compatibility harness. */
class StagingProbeTest {

  private static final String TARGET = "plugins/deploymc-test-a-1.0.0.jar";

  @Test
  void stagesThroughTheUpdateFolderCapabilityWithoutTouchingTheTarget(@TempDir Path root)
      throws Exception {
    Fixture fixture = Fixture.create(root);

    Map<String, Object> result = StagingProbe.execute(fixture.options(fixture.uploadSha256()));

    assertEquals(Boolean.TRUE, result.get("passed"), result.toString());
    assertEquals("UPDATE_FOLDER", result.get("strategy"));
    assertEquals(Boolean.TRUE, result.get("directReplaceRefused"));
    assertEquals("deployments.application-unsupported", result.get("refusalCode"));
    assertEquals(Boolean.TRUE, result.get("stagedDigestMatches"));
    assertEquals(Boolean.TRUE, result.get("activeUnchanged"));
    assertEquals(fixture.uploadSha256(), result.get("uploadSha256"));
    assertEquals(fixture.uploadSha256(), result.get("stagedSha256"));
    assertEquals(java.util.Collections.emptyList(), result.get("partFiles"));
    assertTrue(Files.exists(fixture.target));
    assertFalse(hasPartFiles(fixture.stagingRoot));
  }

  @Test
  void rejectsAnUploadThatDoesNotMatchTheDeclaredDigest(@TempDir Path root) throws Exception {
    Fixture fixture = Fixture.create(root);
    String wrongDigest =
        DeploymentHash.sha256Hex("not-the-upload".getBytes(StandardCharsets.UTF_8));

    Map<String, Object> result = StagingProbe.execute(fixture.options(wrongDigest));

    assertEquals(Boolean.FALSE, result.get("passed"));
    assertEquals("deployments.hash-mismatch", result.get("probeErrorCode"));
    assertEquals(fixture.activeSha256(), sha256(fixture.target));
    assertFalse(Files.exists(fixture.stagingRoot.resolve("deployments")));
  }

  @Test
  void returnsAFailingStatusAndWritesTheResultFile(@TempDir Path root) throws Exception {
    Fixture fixture = Fixture.create(root);
    String wrongDigest =
        DeploymentHash.sha256Hex("not-the-upload".getBytes(StandardCharsets.UTF_8));
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ByteArrayOutputStream err = new ByteArrayOutputStream();

    int status =
        StagingProbe.run(
            fixture.arguments(fixture.result, wrongDigest, true),
            new PrintStream(out, true, "UTF-8"),
            new PrintStream(err, true, "UTF-8"));

    assertEquals(1, status);
    assertTrue(new String(out.toByteArray(), StandardCharsets.UTF_8).contains("fail"));
    assertTrue(
        new String(err.toByteArray(), StandardCharsets.UTF_8)
            .contains("deployments.hash-mismatch"));
    String written = new String(Files.readAllBytes(fixture.result), StandardCharsets.UTF_8);
    assertTrue(written.contains("\"schema\":\"deploymc-staging-probe-v1\""));
    assertTrue(written.contains("\"passed\":false"));
  }

  @Test
  void recordsTheMissingPathWhenTheUploadCannotBeRead(@TempDir Path root) throws Exception {
    Fixture fixture = Fixture.create(root);
    String[] arguments = fixture.arguments(fixture.result, fixture.uploadSha256(), true);
    Path missing = fixture.upload.resolveSibling("missing-upload.jar");
    for (int index = 0; index < arguments.length - 1; index++) {
      if ("--upload".equals(arguments[index])) {
        arguments[index + 1] = missing.toString();
      }
    }

    Map<String, Object> result = StagingProbe.execute(ProbeOptions.parse(arguments));

    assertEquals(Boolean.FALSE, result.get("passed"));
    assertEquals("java.nio.file.NoSuchFileException", result.get("probeErrorClass"));
    assertEquals("io", result.get("probeErrorCode"));
    assertEquals(missing.toString(), result.get("probeErrorFile"));
    assertTrue(result.get("probeErrorMessage") != null);
    assertEquals(Boolean.FALSE, result.get("uploadExists"));
  }

  @Test
  void parsesRequiredOptionsAndRejectsUnknownOnes() {
    String[] base = {
      "--sandbox-root", "root",
      "--staging-root", "staging",
      "--target", TARGET,
      "--upload", "upload.jar",
      "--declared-sha256", "0000000000000000000000000000000000000000000000000000000000000000",
      "--deployment-id", "probe-1",
      "--result", "result.json",
    };
    ProbeOptions options = ProbeOptions.parse(base);
    assertEquals("probe-1", options.deploymentId());
    assertTrue(options.inPlaceProbe());
    assertTrue(options.dataFolders().isEmpty());

    assertThrows(
        IllegalArgumentException.class,
        () -> ProbeOptions.parse(new String[] {"--unknown", "value"}));
    assertThrows(IllegalArgumentException.class, () -> ProbeOptions.parse(new String[] {}));
  }

  private static boolean hasPartFiles(Path root) throws Exception {
    if (!Files.isDirectory(root)) {
      return false;
    }
    try (Stream<Path> paths = Files.walk(root)) {
      return paths.anyMatch(path -> path.getFileName().toString().endsWith(".part"));
    }
  }

  private static String sha256(Path path) throws Exception {
    return DeploymentHash.sha256Hex(Files.readAllBytes(path));
  }

  private static final class Fixture {
    private final Path sandboxRoot;
    private final Path stagingRoot;
    private final Path target;
    private final Path upload;
    private final Path result;

    private Fixture(Path sandboxRoot, Path stagingRoot, Path target, Path upload, Path result) {
      this.sandboxRoot = sandboxRoot;
      this.stagingRoot = stagingRoot;
      this.target = target;
      this.upload = upload;
      this.result = result;
    }

    private static Fixture create(Path root) throws Exception {
      Path sandboxRoot = root.resolve("server");
      Path plugins = sandboxRoot.resolve("plugins");
      Files.createDirectories(plugins);
      Path target = plugins.resolve("deploymc-test-a-1.0.0.jar");
      Files.write(target, "active-1.0.0".getBytes(StandardCharsets.UTF_8));
      Path upload = root.resolve("upload-1.1.0.jar");
      Files.write(upload, "staged-1.1.0".getBytes(StandardCharsets.UTF_8));
      return new Fixture(
          sandboxRoot,
          plugins.resolve(".deploymc").resolve("staging"),
          target,
          upload,
          root.resolve("result.json"));
    }

    private String uploadSha256() throws Exception {
      return sha256(upload);
    }

    private String activeSha256() throws Exception {
      return sha256(target);
    }

    private ProbeOptions options(String declaredSha256) {
      return ProbeOptions.parse(arguments(result, declaredSha256, true));
    }

    private String[] arguments(Path resultPath, String declaredSha256, boolean inPlace) {
      java.util.ArrayList<String> args = new java.util.ArrayList<String>();
      args.add("--sandbox-root");
      args.add(sandboxRoot.toString());
      args.add("--staging-root");
      args.add(stagingRoot.toString());
      args.add("--target");
      args.add(TARGET);
      args.add("--data-folder");
      args.add("plugins/DeployMCTestA");
      args.add("--upload");
      args.add(upload.toString());
      args.add("--declared-sha256");
      args.add(declaredSha256);
      args.add("--deployment-id");
      args.add("probe-1");
      args.add("--result");
      args.add(resultPath.toString());
      if (!inPlace) {
        args.add("--skip-in-place-probe");
      }
      return args.toArray(new String[0]);
    }
  }
}
