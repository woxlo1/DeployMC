package io.github.woxlo1.deploymc.core.staging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Strict canonical manifest, bounded input, and localized catalog tests. */
class StagingManifestTest {

  private static final String DIGEST =
      "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

  @Test
  void canonicalManifestRoundTripsWithoutNormalizingNonCanonicalBytes() throws Exception {
    StagingArtifact artifact = StagingArtifact.of(0, "demo-1.0.jar", DIGEST, DIGEST, 9L);
    StagingManifest manifest =
        StagingManifest.create(
            "dep-1", Instant.parse("2026-11-30T00:00:00Z"), Collections.singletonList(artifact));
    byte[] bytes = manifest.toJsonBytes();
    String source = new String(bytes, StandardCharsets.UTF_8);

    assertTrue(source.startsWith("{\"artifacts\":["));
    assertFalse(source.contains(": "));
    assertEquals(manifest.toJson(), source);
    StagingManifest parsed = StagingManifest.parse(bytes);
    assertEquals(manifest.deploymentId(), parsed.deploymentId());
    assertEquals(manifest.createdAt(), parsed.createdAt());
    assertEquals(manifest.toJson(), parsed.toJson());

    String nonCanonical = source.replaceFirst(":", ": ");
    assertFalse(nonCanonical.equals(source));
    assertEquals(
        DeploymentException.Reason.STAGING_INVALID.code(),
        assertThrows(
                DeploymentException.class,
                () -> StagingManifest.parse(nonCanonical.getBytes(StandardCharsets.UTF_8)))
            .code());
  }

  @Test
  void manifestRejectsUnknownKeysDuplicateIndexesAndWrongVersion() throws Exception {
    StagingArtifact artifact = StagingArtifact.of(0, "demo-1.0.jar", DIGEST, DIGEST, 9L);
    StagingManifest manifest =
        StagingManifest.create(
            "dep-1", Instant.parse("2026-11-30T00:00:00Z"), Arrays.asList(artifact));

    String unknownKey = manifest.toJson().replace("{\"artifacts\":", "{\"extra\":0,\"artifacts\":");
    assertThrows(
        DeploymentException.class,
        () -> StagingManifest.parse(unknownKey.getBytes(StandardCharsets.UTF_8)));

    StagingArtifact duplicate = StagingArtifact.of(0, "other.jar", DIGEST, DIGEST, 9L);
    assertThrows(DeploymentException.class, () -> manifest.withArtifact(duplicate));

    String wrongVersion = manifest.toJson().replace("\"version\":1", "\"version\":2");
    assertThrows(
        DeploymentException.class,
        () -> StagingManifest.parse(wrongVersion.getBytes(StandardCharsets.UTF_8)));

    assertThrows(
        DeploymentException.class,
        () -> StagingManifest.parse(new byte[] {(byte) 0xff, (byte) 0xfe}));
    assertThrows(
        DeploymentException.class,
        () -> StagingManifest.parse(new byte[StagingLimits.MAX_MANIFEST_BYTES + 1]));
  }

  @Test
  void boundedInputRejectsTraversalAbsolutePathsOversizeNamesAndBadDigests() {
    assertThrows(DeploymentException.class, () -> StagingLimits.validateDeploymentId("../x"));
    assertThrows(
        DeploymentException.class,
        () ->
            StagingLimits.validateDeploymentId(
                repeat('a', StagingLimits.MAX_DEPLOYMENT_ID_BYTES + 1)));
    assertThrows(DeploymentException.class, () -> StagingLimits.normalizeTargetName(".."));
    assertThrows(
        DeploymentException.class,
        () ->
            StagingLimits.normalizeTargetName(
                repeat('a', StagingLimits.MAX_TARGET_NAME_BYTES + 1)));
    assertThrows(DeploymentException.class, () -> StagingLimits.validateRelativePath("a/../b"));
    assertThrows(DeploymentException.class, () -> StagingLimits.validateRelativePath("a\\b"));
    assertThrows(DeploymentException.class, () -> StagingLimits.validateRelativePath("/a"));
    assertThrows(
        DeploymentException.class, () -> StagingLimits.validateArtifactSize(Long.MAX_VALUE));
    assertThrows(
        DeploymentException.class,
        () -> StagingLimits.validateArtifactCount(StagingLimits.MAX_ARTIFACTS + 1));
    assertFalse(StagingLimits.isLowerHex64(DIGEST.toUpperCase(Locale.ROOT)));
    assertFalse(StagingLimits.isLowerHex64("xyz"));
    assertThrows(
        DeploymentException.class, () -> StagingArtifact.of(0, "demo.jar", "short", DIGEST, 1L));
  }

  @Test
  void stagingPathsAreBuiltOnlyFromBoundedRelativeComponents() throws Exception {
    assertEquals("deployments/dep-1", StagingPaths.transaction("dep-1"));
    assertEquals("deployments/dep-1/manifest.json", StagingPaths.manifest("dep-1"));
    assertEquals("deployments/dep-1/manifest.json.part", StagingPaths.manifestPart("dep-1"));
    assertEquals(
        "deployments/dep-1/artifacts/0-demo.jar", StagingPaths.artifact("dep-1", 0, "demo.jar"));
    assertEquals(
        "deployments/dep-1/artifacts/0-demo.jar.part",
        StagingPaths.artifactPart("dep-1", 0, "demo.jar"));
    assertThrows(DeploymentException.class, () -> StagingPaths.artifact("dep-1", -1, "demo.jar"));
    assertThrows(DeploymentException.class, () -> StagingPaths.artifact("dep-1", 0, "../demo.jar"));
  }

  @Test
  void englishAndJapaneseDeploymentCatalogsHaveIdenticalKeys() throws Exception {
    Properties english = catalog("deployment-messages.properties");
    Properties japanese = catalog("deployment-messages_ja.properties");
    Set<String> englishKeys = english.stringPropertyNames();
    assertEquals(englishKeys, japanese.stringPropertyNames());
    for (DeploymentException.Reason reason : DeploymentException.Reason.values()) {
      assertNotNull(english.getProperty(reason.messageKey()), reason.name());
      assertNotNull(japanese.getProperty(reason.messageKey()), reason.name());
      DeploymentException failure = new DeploymentException(reason, "demo.jar");
      assertFalse(failure.localizedMessage(Locale.ENGLISH).contains("{0"));
      assertFalse(failure.localizedMessage(Locale.JAPANESE).contains("{0"));
    }
  }

  private static Properties catalog(String name) throws Exception {
    Properties properties = new Properties();
    String resource = "/io/github/woxlo1/deploymc/core/deploy/" + name;
    try (InputStream stream = StagingManifestTest.class.getResourceAsStream(resource)) {
      assertNotNull(stream, resource);
      properties.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
    }
    return properties;
  }

  private static String repeat(char value, int count) {
    char[] result = new char[count];
    Arrays.fill(result, value);
    return new String(result);
  }
}
