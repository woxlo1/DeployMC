package io.github.woxlo1.deploymc.core.contract;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.staging.ApplicationStrategy;
import io.github.woxlo1.deploymc.core.staging.StagingLimits;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks that the server-free product constants match the merged WP-5.3 normative contract. */
class StagingContractTest {

  @Test
  void productBoundsAndStrategiesMatchTheNormativeBlock() throws Exception {
    String spec = rootFile("specification/deployment/staging.md");
    assertTrue(spec.contains("<!-- staging-data:begin -->"));
    assertTrue(spec.contains("<!-- staging-data:end -->"));

    assertLimit(spec, "maxArtifactBytes", StagingLimits.MAX_ARTIFACT_BYTES);
    assertLimit(spec, "maxArtifacts", StagingLimits.MAX_ARTIFACTS);
    assertLimit(spec, "maxManifestBytes", StagingLimits.MAX_MANIFEST_BYTES);
    assertLimit(spec, "maxRelativePathBytes", 4096);
    assertLimit(spec, "maxDeploymentIdBytes", StagingLimits.MAX_DEPLOYMENT_ID_BYTES);
    assertLimit(spec, "maxTargetNameBytes", StagingLimits.MAX_TARGET_NAME_BYTES);

    for (ApplicationStrategy strategy : ApplicationStrategy.values()) {
      assertTrue(spec.contains("- id: " + strategy.wire()), strategy.wire());
    }
    assertEquals(4, ApplicationStrategy.values().length);
    int notRun = 0;
    for (String line : spec.split("\\R")) {
      if ("runtime-evidence: NOT_RUN".equals(line.trim())) {
        notRun++;
      }
    }
    assertEquals(7, notRun);
    int paperStart = spec.indexOf("- id: PAPER");
    int foliaStart = spec.indexOf("- id: FOLIA");
    assertTrue(paperStart >= 0 && foliaStart > paperStart);
    String paper = spec.substring(paperStart, foliaStart);
    assertTrue(paper.contains("runtime-evidence:"));
    assertTrue(paper.contains("status: PASS"));
    assertTrue(paper.contains("ci-run: \"46593641442\""));
    assertTrue(paper.contains("merged-commit: \"124e37273e1b4f18f8ba05c38abc648fed0f66c7\""));
    assertTrue(paper.contains("- ubuntu-latest"));
    assertTrue(paper.contains("- windows-latest"));
    assertFalse(paper.contains("NOT_RUN"));
  }

  @Test
  void stableCodesAndImplementedBoundaryAreDocumented() throws Exception {
    List<String> codes =
        Arrays.asList(
            "deployments.staging-invalid",
            "deployments.hash-mismatch",
            "deployments.application-unsupported",
            "deployments.data-folder-protected");
    String staging = rootFile("specification/deployment/staging.md");
    String errors = rootFile("specification/api/errors.md");
    String index = rootFile("specification/README.md");
    for (String code : codes) {
      assertTrue(staging.contains(code), code);
      assertTrue(errors.contains("| `" + code + "` |"), code);
      assertFalse(errors.contains("**Reserved for WP-5.3.** " + code), code);
    }
    assertTrue(staging.contains("server-free Java 8 `core.staging` boundary"));
    assertTrue(index.contains("server-free `core.staging` implementation"));
    assertEquals(1, countOccurrences(staging, "| `" + codes.get(0) + "` |"));
  }

  @Test
  void everyStableCodeHasALocalizedDeploymentMessage() throws Exception {
    for (DeploymentException.Reason reason : DeploymentException.Reason.values()) {
      String key = reason.messageKey();
      if (!key.startsWith("deployments.error.")
          || reason == DeploymentException.Reason.INVALID_REQUEST) {
        continue;
      }
      assertTrue(
          reason.code().startsWith("deployments."),
          reason.name() + " must use a deployments.* code");
    }
    assertDeploymentCode(DeploymentException.Reason.STAGING_INVALID, "deployments.staging-invalid");
    assertDeploymentCode(DeploymentException.Reason.HASH_MISMATCH, "deployments.hash-mismatch");
    assertDeploymentCode(
        DeploymentException.Reason.APPLICATION_UNSUPPORTED, "deployments.application-unsupported");
    assertDeploymentCode(
        DeploymentException.Reason.DATA_FOLDER_PROTECTED, "deployments.data-folder-protected");
  }

  private static void assertLimit(String spec, String name, long expected) {
    assertTrue(
        spec.contains(name + ": " + expected),
        name + " must match the normative block: " + expected);
  }

  private static void assertDeploymentCode(DeploymentException.Reason reason, String code) {
    assertEquals(code, reason.code());
    assertTrue(reason.messageKey().startsWith("deployments.error."));
  }

  private static int countOccurrences(String source, String needle) {
    int count = 0;
    int from = 0;
    while (true) {
      int found = source.indexOf(needle, from);
      if (found < 0) {
        return count;
      }
      count++;
      from = found + needle.length();
    }
  }

  private static String rootFile(String relative) throws IOException {
    Path root = repositoryRoot();
    Path path = root.resolve(relative);
    assertTrue(Files.isRegularFile(path), "Missing repository artifact: " + relative);
    byte[] bytes = Files.readAllBytes(path);
    assertTrue(bytes.length > 0 && bytes.length <= 8 * 1024 * 1024, relative + " size");
    return new String(bytes, StandardCharsets.UTF_8);
  }

  private static Path repositoryRoot() {
    Path current = Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize();
    for (int attempt = 0; attempt < 6; attempt++) {
      if (Files.isRegularFile(
              current.resolve(
                  "docs/development/DeployMC_Complete_Master_Development_Specification.md"))
          && Files.isRegularFile(current.resolve("specification/deployment/staging.md"))) {
        return current;
      }
      Path parent = current.getParent();
      if (parent == null) {
        break;
      }
      current = parent;
    }
    throw new AssertionError("Repository root not found from " + current);
  }
}
