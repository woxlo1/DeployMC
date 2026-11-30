package io.github.woxlo1.deploymc.core.jar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.files.FileRevision;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import org.junit.jupiter.api.Test;

class JarValidatorTest {

  private static final String PLUGIN_YML =
      "name: DemoPlugin\n"
          + "version: 1.2.3\n"
          + "main: com.example.demo.DemoPlugin\n"
          + "api-version: 1.21\n"
          + "load: POSTWORLD\n"
          + "depend:\n"
          + "  - Vault\n"
          + "softdepend:\n"
          + "  - PlaceholderAPI\n";

  private final JarValidator validator = new JarValidator();

  @Test
  void validPaperDescriptorProducesAllowReport() {
    byte[] bytes = JarTestZips.zip(JarTestZips.entry("plugin.yml", PLUGIN_YML));
    JarValidationContext context =
        JarValidationContext.builder(JarPlatform.PAPER)
            .serverApiVersion("1.21")
            .installed(
                new JarInstalledPlugin("DemoPlugin", "1.2.2", FileRevision.of(new byte[] {1})))
            .installedPlugins(Arrays.asList("Vault", "PlaceholderAPI"))
            .build();

    JarValidationReport report = validator.validate(bytes, context);

    assertEquals(JarVerdict.ALLOW, report.verdict());
    assertTrue(report.staticOnly());
    assertTrue(report.hasCode("jar.version-newer"));
    assertFalse(report.hasCode("jar.dependency-missing"));
    assertNotNull(report.descriptor());
    assertEquals(JarDescriptorFamily.BUKKIT, report.descriptor().family());
    assertEquals("DemoPlugin", report.descriptor().name());
    assertEquals(Collections.singletonList("Vault"), report.descriptor().dependencies());
    assertTrue(report.checks().zip());
    assertTrue(report.checks().descriptor());
    assertTrue(report.checks().platform());
    assertTrue(report.checks().apiVersion());
    assertTrue(report.checks().version());
    assertTrue(report.checks().dependencies());
    assertTrue(report.checks().hash());
    assertFalse(report.checks().signature());
  }

  @Test
  void allClosedDescriptorProfilesAreAccepted() {
    assertAllowed(JarPlatform.PAPER, "paper-plugin.yml", paperDescriptor(), null);
    assertAllowed(JarPlatform.SPIGOT, "plugin.yml", PLUGIN_YML, null);
    assertAllowed(
        JarPlatform.BUNGEE,
        "bungee.yml",
        "name: DemoPlugin\nversion: 1.0.0\nmain: com.example.BungeeMain\ndepends: []\n",
        null);
    assertAllowed(
        JarPlatform.VELOCITY,
        "velocity-plugin.json",
        "{\"id\":\"demo\",\"version\":\"1.0.0\",\"main\":\"com.example.VelocityMain\",\"dependencies\":[]}",
        null);
  }

  @Test
  void paperDescriptorIsPreferredOverPluginYml() {
    byte[] bytes =
        JarTestZips.zip(
            JarTestZips.entry("plugin.yml", PLUGIN_YML),
            JarTestZips.entry("paper-plugin.yml", paperDescriptor()));
    JarValidationReport report = validator.validate(bytes, paperContext().build());

    assertEquals(JarVerdict.ALLOW, report.verdict());
    assertEquals(JarDescriptorFamily.PAPER, report.descriptor().family());
  }

  @Test
  void unsafeZipStructuresAreRejected() {
    assertCode(JarTestZips.zip(JarTestZips.entry("../outside.txt", "x")), "jar.zip-slip");
    assertCode(
        JarTestZips.zip(
            JarTestZips.entry("duplicate.txt", "a"), JarTestZips.entry("duplicate.txt", "b")),
        "jar.duplicate-entry");
    assertCode(
        JarTestZips.zip(
            new JarTestZips.EntrySpec(
                "link.txt",
                "target".getBytes(java.nio.charset.StandardCharsets.UTF_8),
                0,
                0,
                0xa1ff0000L,
                null)),
        "jar.symlink-entry");
    assertCode(
        JarTestZips.zip(
            new JarTestZips.EntrySpec(
                "secret.txt",
                "x".getBytes(java.nio.charset.StandardCharsets.UTF_8),
                0,
                1,
                0x81a40000L,
                null)),
        "jar.encrypted-entry");
    assertCode(
        JarTestZips.zip(JarTestZips.deflated("plugin.yml", PLUGIN_YML).crc(0L)),
        "jar.crc-mismatch");
  }

  @Test
  void invalidAndZip64ArchivesFailClosed() {
    JarValidationReport invalid =
        validator.validate(
            "not a zip".getBytes(java.nio.charset.StandardCharsets.UTF_8), paperContext().build());
    assertTrue(invalid.hasCode("jar.invalid-input"));
    assertEquals(JarVerdict.REJECT, invalid.verdict());

    byte[] bytes = JarTestZips.zip(JarTestZips.entry("plugin.yml", PLUGIN_YML));
    int eocd = bytes.length - 22;
    writeU32(bytes, eocd + 12, 0xffffffffL);
    JarValidationReport zip64 = validator.validate(bytes, paperContext().build());
    assertTrue(zip64.hasCode("jar.zip64-unsupported"));
  }

  @Test
  void platformApiVersionAndDependenciesAreChecked() {
    String newerApi = PLUGIN_YML.replace("api-version: 1.21", "api-version: 2.0");
    assertCode(JarTestZips.zip(JarTestZips.entry("plugin.yml", newerApi)), "jar.api-version-newer");

    byte[] bytes =
        JarTestZips.zip(
            JarTestZips.entry("bungee.yml", "name: Demo\nversion: 1\nmain: com.example.Bungee\n"));
    JarValidationReport mismatch =
        validator.validate(bytes, paperContext().requireDescriptor(false).build());
    assertTrue(mismatch.hasCode("jar.platform-mismatch"));

    JarValidationReport unknown =
        validator.validate(
            JarTestZips.zip(JarTestZips.entry("plugin.yml", newerApi)),
            JarValidationContext.builder(JarPlatform.UNKNOWN).serverApiVersion("1.21").build());
    assertTrue(unknown.hasCode("jar.platform-unknown"));
    JarFinding apiFinding = finding(unknown, "jar.api-version-newer");
    assertEquals(JarSeverity.INFO, apiFinding.severity());
    assertEquals(JarVerdict.ALLOW, unknown.verdict());

    JarValidationReport dependencies =
        validator.validate(
            JarTestZips.zip(JarTestZips.entry("plugin.yml", PLUGIN_YML)),
            JarValidationContext.builder(JarPlatform.PAPER)
                .serverApiVersion("1.21")
                .installedPlugins(Collections.<String>emptySet())
                .build());
    assertTrue(dependencies.hasCode("jar.dependency-missing"));
    assertTrue(dependencies.hasCode("jar.soft-dependency-missing"));
  }

  @Test
  void installedVersionComparisonIsReportedNotRejected() {
    JarValidationReport report =
        validator.validate(
            JarTestZips.zip(JarTestZips.entry("plugin.yml", PLUGIN_YML)),
            paperContext()
                .installed(
                    new JarInstalledPlugin("DemoPlugin", "2.0.0", FileRevision.of(new byte[] {1})))
                .build());
    assertEquals(JarVerdict.ALLOW, report.verdict());
    assertTrue(report.hasCode("jar.version-older"));
  }

  @Test
  void hashPolicyIsDenyWinsAndFailsClosed() {
    byte[] bytes = JarTestZips.zip(JarTestZips.entry("plugin.yml", PLUGIN_YML));
    String digest = FileRevision.of(bytes).substring("sha256:".length());
    String other = FileRevision.of(new byte[] {9}).substring("sha256:".length());

    assertTrue(
        validator
            .validate(
                bytes,
                paperContext()
                    .allowlistedDigests(Collections.singleton(digest))
                    .denylistedDigests(Collections.singleton(digest))
                    .build())
            .hasCode("jar.hash-denied"));
    assertTrue(
        validator
            .validate(
                bytes, paperContext().allowlistedDigests(Collections.singleton(other)).build())
            .hasCode("jar.hash-not-allowed"));
    assertTrue(
        validator
            .validate(bytes, paperContext().hashPolicyInvalid(true).build())
            .hasCode("jar.hash-policy-invalid"));
  }

  @Test
  void signaturePolicyFailsClosedWithoutVerifier() {
    byte[] bytes = JarTestZips.zip(JarTestZips.entry("plugin.yml", PLUGIN_YML));

    assertTrue(
        validator
            .validate(bytes, paperContext().requireSignature(true).build())
            .hasCode("jar.signature-unavailable"));
    assertTrue(
        validator
            .validate(
                bytes,
                paperContext()
                    .requireSignature(true)
                    .signatureVerifier(
                        "rejecting",
                        new JarSignatureVerifier() {
                          @Override
                          public boolean verify(byte[] candidate, String id) {
                            return false;
                          }
                        })
                    .build())
            .hasCode("jar.signature-invalid"));
    JarValidationReport accepted =
        validator.validate(
            bytes,
            paperContext()
                .requireSignature(true)
                .signatureVerifier(
                    "accepting",
                    new JarSignatureVerifier() {
                      @Override
                      public boolean verify(byte[] candidate, String id) {
                        return true;
                      }
                    })
                .build());
    assertEquals(JarVerdict.ALLOW, accepted.verdict());
    assertTrue(accepted.hasCode("jar.signature-verified"));
    assertTrue(accepted.checks().signature());
  }

  @Test
  void boundsAreInclusiveAndTruncationKeepsVerdict() {
    byte[] bytes = JarTestZips.zip(JarTestZips.entry("plugin.yml", PLUGIN_YML));
    JarValidationLimits exact =
        new JarValidationLimits(
            bytes.length, 1, 1_000_000, 200, 1_024, 262_144, 1_048_576, 64, 200);
    assertFalse(
        validator.validate(bytes, paperContext().limits(exact).build()).hasCode("jar.byte-limit"));
    JarValidationLimits tooSmall =
        new JarValidationLimits(
            bytes.length - 1, 1, 1_000_000, 200, 1_024, 262_144, 1_048_576, 64, 200);
    assertTrue(
        validator
            .validate(bytes, paperContext().limits(tooSmall).build())
            .hasCode("jar.byte-limit"));

    JarValidationLimits exactFindings =
        new JarValidationLimits(67_108_864L, 100, 1_000_000, 200, 1_024, 262_144, 1_048_576, 64, 3);
    JarValidationReport atBound =
        validator.validate(bytes, paperContext().limits(exactFindings).build());
    assertEquals(3, atBound.findings().size());
    assertFalse(atBound.hasCode("jar.findings-truncated"));

    List<JarTestZips.EntrySpec> slips = new ArrayList<JarTestZips.EntrySpec>();
    for (int i = 0; i < 8; i++) {
      slips.add(JarTestZips.entry("../slip-" + i + ".txt", "x"));
    }
    JarValidationLimits truncating =
        new JarValidationLimits(
            67_108_864L, 100, 536_870_912L, 200, 1_024, 262_144, 1_048_576, 64, 3);
    JarValidationReport report =
        validator.validate(JarTestZips.zip(slips), paperContext().limits(truncating).build());
    assertEquals(3, report.findings().size());
    assertEquals("jar.findings-truncated", report.findings().get(2).code());
    assertEquals(JarVerdict.REJECT, report.verdict());
  }

  @Test
  void stableCodesAreLocalizedInBothCatalogs() throws IOException {
    Properties english = loadProperties("validation-messages.properties");
    Properties japanese = loadProperties("validation-messages_ja.properties");
    List<String> codes = Arrays.asList(STABLE_CODES);
    assertEquals(45, codes.size());
    for (String code : codes) {
      String key = "code." + code;
      assertTrue(english.containsKey(key), key + " missing from English catalog");
      assertTrue(japanese.containsKey(key), key + " missing from Japanese catalog");
      JarFinding finding =
          new JarFinding(JarSeverity.INFO, code, "", Collections.<String>emptyList());
      assertFalse(finding.detail(Locale.ENGLISH).isEmpty());
      assertFalse(finding.detail(Locale.JAPANESE).isEmpty());
    }
  }

  @Test
  void descriptorStructureAndContentFailuresAreReported() {
    assertCode(
        JarTestZips.zip(
            JarTestZips.entry("plugin.yml", "name: Demo\nmain: com.example.DemoPlugin\n")),
        "jar.descriptor-invalid");
    assertCode(
        JarTestZips.zip(
            JarTestZips.entry(
                "plugin.yml", "name: bad name\nversion: 1.0.0\nmain: com.example.DemoPlugin\n")),
        "jar.descriptor-invalid");
    assertCode(
        JarTestZips.zip(
            JarTestZips.entry(
                "plugin.yml",
                "base: &base\n  value: 1\ncopy: *base\nname: Demo\nversion: 1.0.0\n"
                    + "main: com.example.DemoPlugin\n")),
        "jar.descriptor-invalid");
    assertCode(
        JarTestZips.zip(
            new JarTestZips.EntrySpec(
                "compressed.txt",
                "x".getBytes(java.nio.charset.StandardCharsets.UTF_8),
                99,
                0,
                0x81a40000L,
                null)),
        "jar.unsupported-compression");
  }

  @Test
  void zip64SizeMarkersAndCrcSentinelFailClosed() {
    byte[] bytes = JarTestZips.zip(JarTestZips.entry("plugin.yml", PLUGIN_YML));
    assertCode(
        JarTestZips.withCentralU32(bytes, "plugin.yml", 24, 0xffffffffL), "jar.zip64-unsupported");
    assertCode(
        JarTestZips.zip(JarTestZips.entry("plugin.yml", PLUGIN_YML).crc(0xffffffffL)),
        "jar.crc-mismatch");
  }

  @Test
  void numericDescriptorScalarsKeepTheirLexicalForm() {
    String descriptor =
        "name: 123\nversion: 1.10\nmain: com.example.Demo\n" + "api-version: 1.20\ndepend: [456]\n";
    JarValidationReport report =
        validator.validate(
            JarTestZips.zip(JarTestZips.entry("plugin.yml", descriptor)),
            JarValidationContext.builder(JarPlatform.PAPER)
                .serverApiVersion("1.20")
                .installed(new JarInstalledPlugin("123", "1.10", FileRevision.of(new byte[] {1})))
                .installedPlugins(Collections.singletonList("456"))
                .build());
    assertEquals(JarVerdict.ALLOW, report.verdict(), report.findings().toString());
    assertFalse(report.hasCode("jar.api-version-minor-newer"));
    assertTrue(report.hasCode("jar.version-same"));
    assertFalse(report.hasCode("jar.dependency-missing"));
    assertNotNull(report.descriptor());
    assertEquals("123", report.descriptor().name());
    assertEquals("1.10", report.descriptor().version());
    assertEquals(Collections.singletonList("456"), report.descriptor().dependencies());
  }

  @Test
  void invalidHostVersionIsNotAnArtifactFinding() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            validator.validate(
                JarTestZips.zip(JarTestZips.entry("plugin.yml", PLUGIN_YML)),
                paperContext().serverApiVersion("preview").build()));
  }

  @Test
  void archiveChecksStayTrueWhenOnlyDescriptorPolicyFails() {
    JarValidationReport report =
        validator.validate(
            JarTestZips.zip(
                JarTestZips.entry(
                    "plugin.yml",
                    "name: 123\nversion: 1.10\nmain: com.example.Demo\ndepend: [456, 789]\n")),
            paperContext()
                .limits(limits(67_108_864L, 100, 1_000_000, 200, 1_024, 262_144, 1_048_576, 1, 200))
                .build());
    assertTrue(report.hasCode("jar.dependency-limit"));
    assertTrue(report.checks().zip());
  }

  @Test
  void duplicateDependenciesCollapseBeforeTheLimit() {
    StringBuilder descriptor =
        new StringBuilder("name: Demo\nversion: 1.0.0\nmain: com.example.Demo\ndepend:\n");
    for (int i = 0; i < 65; i++) {
      descriptor.append("  - Vault\n");
    }
    JarValidationReport report =
        validator.validate(
            JarTestZips.zip(JarTestZips.entry("plugin.yml", descriptor.toString())),
            paperContext()
                .limits(limits(67_108_864L, 100, 1_000_000, 200, 1_024, 262_144, 1_048_576, 1, 200))
                .build());
    assertFalse(report.hasCode("jar.dependency-limit"), report.findings().toString());
  }

  @Test
  void installedPolicyFindingsAreEmittedOnlyForMissingHostState() {
    byte[] noApiVersion =
        JarTestZips.zip(
            JarTestZips.entry(
                "plugin.yml", "name: Demo\nversion: 1.0.0\nmain: com.example.Demo\n"));
    JarValidationReport missingApi = validator.validate(noApiVersion, paperContext().build());
    assertTrue(missingApi.hasCode("jar.api-version-missing"));
    assertFalse(missingApi.checks().apiVersion());

    JarValidationReport missingInstalled =
        validator.validate(
            JarTestZips.zip(JarTestZips.entry("plugin.yml", PLUGIN_YML)), paperContext().build());
    assertTrue(missingInstalled.hasCode("jar.installed-unknown"));
    assertFalse(missingInstalled.checks().version());

    JarValidationReport mismatch =
        validator.validate(
            JarTestZips.zip(
                JarTestZips.entry(
                    "bungee.yml", "name: Demo\nversion: 1.0.0\nmain: com.example.Bungee\n")),
            paperContext()
                .installed(new JarInstalledPlugin("Demo", "1.0.0", FileRevision.of(new byte[] {1})))
                .build());
    assertTrue(mismatch.hasCode("jar.platform-mismatch"));
    assertFalse(mismatch.hasCode("jar.installed-unknown"));
    assertNull(mismatch.descriptor());
  }

  @Test
  void installedPluginNamesAreMatchedExactly() {
    JarValidationReport report =
        validator.validate(
            JarTestZips.zip(JarTestZips.entry("plugin.yml", PLUGIN_YML)),
            JarValidationContext.builder(JarPlatform.PAPER)
                .serverApiVersion("1.21")
                .installedPlugins(Arrays.asList("vault", "placeholderapi"))
                .build());
    assertTrue(report.hasCode("jar.dependency-missing"));
    assertTrue(report.hasCode("jar.soft-dependency-missing"));
  }

  @Test
  void descriptorMissingMismatchAndNameMismatchAreReported() {
    byte[] empty = JarTestZips.zip();
    assertTrue(validator.validate(empty, paperContext().build()).hasCode("jar.descriptor-missing"));
    JarValidationReport optionalDescriptor =
        validator.validate(empty, paperContext().requireDescriptor(false).build());
    assertTrue(optionalDescriptor.hasCode("jar.descriptor-missing"));
    assertEquals(
        JarSeverity.INFO, finding(optionalDescriptor, "jar.descriptor-missing").severity());

    byte[] mismatchedNames =
        JarTestZips.zip(
            JarTestZips.entry("plugin.yml", "name: One\nversion: 1.0.0\nmain: com.example.One\n"),
            JarTestZips.entry(
                "paper-plugin.yml", "name: Two\nversion: 1.0.0\nmain: com.example.Two\n"));
    assertTrue(
        validator
            .validate(mismatchedNames, paperContext().build())
            .hasCode("jar.descriptor-name-mismatch"));
  }

  @Test
  void informationalComparisonFindingsAreReported() {
    byte[] bytes = JarTestZips.zip(JarTestZips.entry("plugin.yml", PLUGIN_YML));
    String minorNewer = PLUGIN_YML.replace("api-version: 1.21", "api-version: 1.22");
    String unknownApi = PLUGIN_YML.replace("api-version: 1.21", "api-version: 1.2.3");
    String unknownVersion = PLUGIN_YML.replace("version: 1.2.3", "version: preview");
    String withBom = "\ufeff" + PLUGIN_YML;

    JarValidationReport minor =
        validator.validate(
            JarTestZips.zip(JarTestZips.entry("plugin.yml", minorNewer)), paperContext().build());
    assertTrue(minor.hasCode("jar.api-version-minor-newer"));
    assertEquals(JarSeverity.WARNING, finding(minor, "jar.api-version-minor-newer").severity());
    assertEquals(JarVerdict.ALLOW, minor.verdict());

    JarValidationReport unknown =
        validator.validate(
            JarTestZips.zip(JarTestZips.entry("plugin.yml", unknownApi)), paperContext().build());
    assertTrue(unknown.hasCode("jar.api-version-unknown"));
    assertFalse(unknown.checks().apiVersion());

    JarValidationReport renamed =
        validator.validate(
            bytes,
            paperContext()
                .installed(
                    new JarInstalledPlugin("Other", "1.2.3", FileRevision.of(new byte[] {1})))
                .build());
    assertTrue(renamed.hasCode("jar.name-differs-from-installed"));

    JarValidationReport unchecked =
        validator.validate(
            bytes,
            JarValidationContext.builder(JarPlatform.PAPER).serverApiVersion("1.21").build());
    assertTrue(unchecked.hasCode("jar.dependencies-unchecked"));
    assertFalse(unchecked.checks().dependencies());

    JarValidationReport otherPlatform =
        validator.validate(
            JarTestZips.zip(
                JarTestZips.entry("plugin.yml", PLUGIN_YML),
                JarTestZips.entry(
                    "bungee.yml", "name: DemoPlugin\nversion: 1.0.0\nmain: com.example.Bungee\n")),
            paperContext().build());
    assertTrue(otherPlatform.hasCode("jar.other-platform-descriptor"));
    assertEquals(JarVerdict.ALLOW, otherPlatform.verdict());

    JarValidationReport sameVersion =
        validator.validate(
            bytes,
            paperContext()
                .installed(
                    new JarInstalledPlugin("DemoPlugin", "1.2.3", FileRevision.of(new byte[] {1})))
                .build());
    assertTrue(sameVersion.hasCode("jar.version-same"));

    JarValidationReport unknownVersionReport =
        validator.validate(
            JarTestZips.zip(JarTestZips.entry("plugin.yml", unknownVersion)),
            paperContext()
                .installed(
                    new JarInstalledPlugin("DemoPlugin", "1.0.0", FileRevision.of(new byte[] {1})))
                .build());
    assertTrue(unknownVersionReport.hasCode("jar.version-unknown"));
    assertFalse(unknownVersionReport.checks().version());

    JarValidationReport bom =
        validator.validate(
            JarTestZips.zip(JarTestZips.entry("plugin.yml", withBom)), paperContext().build());
    assertTrue(bom.hasCode("jar.descriptor-bom"));
    assertEquals(JarVerdict.ALLOW, bom.verdict());

    JarValidationReport allowed = validator.validate(bytes, paperContext().build());
    assertTrue(allowed.hasCode("jar.hash-checked"));
    assertTrue(allowed.hasCode("jar.signature-not-required"));
  }

  @Test
  void allArchiveAndDescriptorBoundsAcceptTheBoundAndRejectOneBeyond() {
    byte[] bytes = JarTestZips.zip(JarTestZips.entry("plugin.yml", PLUGIN_YML));
    JarValidationLimits exactBytes =
        limits(bytes.length, 100, 1_000_000, 200, 1_024, 262_144, 1_048_576, 64, 200);
    JarValidationLimits overBytes =
        limits(bytes.length - 1, 100, 1_000_000, 200, 1_024, 262_144, 1_048_576, 64, 200);
    assertFalse(hasCode(bytes, exactBytes, "jar.byte-limit"));
    assertTrue(hasCode(bytes, overBytes, "jar.byte-limit"));

    byte[] twoEntries =
        JarTestZips.zip(JarTestZips.entry("a.txt", "a"), JarTestZips.entry("b.txt", "b"));
    assertFalse(
        hasCode(
            JarTestZips.zip(JarTestZips.entry("a.txt", "a")),
            limits(67_108_864L, 1, 1_000_000, 200, 1_024, 262_144, 1_048_576, 64, 200),
            "jar.entry-limit"));
    assertTrue(
        hasCode(
            twoEntries,
            limits(67_108_864L, 1, 1_000_000, 200, 1_024, 262_144, 1_048_576, 64, 200),
            "jar.entry-limit"));

    byte[] hundredBytes = JarTestZips.zip(JarTestZips.entry("body.txt", repeat('x', 100)));
    assertFalse(
        hasCode(
            hundredBytes,
            limits(67_108_864L, 100, 100, 200, 1_024, 262_144, 1_048_576, 64, 200),
            "jar.uncompressed-limit"));
    assertTrue(
        hasCode(
            hundredBytes,
            limits(67_108_864L, 100, 99, 200, 1_024, 262_144, 1_048_576, 64, 200),
            "jar.uncompressed-limit"));

    byte[] stored = JarTestZips.zip(JarTestZips.entry("body.txt", "x"));
    assertFalse(
        hasCode(
            stored,
            limits(67_108_864L, 100, 1_000_000, 1, 1_024, 262_144, 1_048_576, 64, 200),
            "jar.compression-ratio"));
    assertTrue(
        hasCode(
            JarTestZips.zip(JarTestZips.deflated("body.txt", repeat('a', 1024))),
            limits(67_108_864L, 100, 1_000_000, 1, 1_024, 262_144, 1_048_576, 64, 200),
            "jar.compression-ratio"));

    byte[] named = JarTestZips.zip(JarTestZips.entry("abcd", "x"));
    assertFalse(
        hasCode(
            named,
            limits(67_108_864L, 100, 1_000_000, 200, 4, 262_144, 1_048_576, 64, 200),
            "jar.name-limit"));
    assertTrue(
        hasCode(
            named,
            limits(67_108_864L, 100, 1_000_000, 200, 3, 262_144, 1_048_576, 64, 200),
            "jar.name-limit"));

    String minimal = "name: Demo\nversion: 1.0.0\nmain: com.example.DemoPlugin\n";
    byte[] descriptor = JarTestZips.zip(JarTestZips.entry("plugin.yml", minimal));
    int descriptorBytes = minimal.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
    assertFalse(
        hasCode(
            descriptor,
            limits(67_108_864L, 100, 1_000_000, 200, 1_024, descriptorBytes, 1_048_576, 64, 200),
            "jar.descriptor-limit"));
    assertTrue(
        hasCode(
            descriptor,
            limits(
                67_108_864L, 100, 1_000_000, 200, 1_024, descriptorBytes - 1, 1_048_576, 64, 200),
            "jar.descriptor-limit"));

    byte[] twoDescriptors =
        JarTestZips.zip(
            JarTestZips.entry("plugin.yml", minimal),
            JarTestZips.entry("paper-plugin.yml", minimal));
    assertFalse(
        hasCode(
            descriptor,
            limits(67_108_864L, 100, 1_000_000, 200, 1_024, 262_144, descriptorBytes, 64, 200),
            "jar.descriptor-limit"));
    assertTrue(
        hasCode(
            twoDescriptors,
            limits(67_108_864L, 100, 1_000_000, 200, 1_024, 262_144, descriptorBytes, 64, 200),
            "jar.descriptor-limit"));

    String oneDependency =
        "name: Demo\nversion: 1.0.0\nmain: com.example.DemoPlugin\ndepend:\n  - Vault\n";
    String twoDependencies =
        "name: Demo\nversion: 1.0.0\nmain: com.example.DemoPlugin\ndepend:\n  - Vault\n  - Essentials\n";
    assertFalse(
        hasCode(
            JarTestZips.zip(JarTestZips.entry("plugin.yml", oneDependency)),
            limits(67_108_864L, 100, 1_000_000, 200, 1_024, 262_144, 1_048_576, 1, 200),
            "jar.dependency-limit"));
    assertTrue(
        hasCode(
            JarTestZips.zip(JarTestZips.entry("plugin.yml", twoDependencies)),
            limits(67_108_864L, 100, 1_000_000, 200, 1_024, 262_144, 1_048_576, 1, 200),
            "jar.dependency-limit"));
  }

  @Test
  void findingsAreDeterministicallyOrdered() {
    List<JarTestZips.EntrySpec> entries = new ArrayList<JarTestZips.EntrySpec>();
    for (int i = 0; i < 4; i++) {
      entries.add(JarTestZips.entry("../slip-" + i + ".txt", "x"));
    }
    byte[] bytes = JarTestZips.zip(entries);
    JarValidationContext context = paperContext().requireDescriptor(false).build();

    List<JarFinding> first = validator.validate(bytes, context).findings();
    List<JarFinding> second = validator.validate(bytes, context).findings();
    assertEquals(first.size(), second.size());
    for (int i = 0; i < first.size(); i++) {
      assertEquals(first.get(i).code(), second.get(i).code());
      assertEquals(first.get(i).pointer(), second.get(i).pointer());
      assertEquals(first.get(i).parameters(), second.get(i).parameters());
      if (i > 0) {
        assertTrue(first.get(i - 1).compareTo(first.get(i)) <= 0);
      }
    }
    assertEquals(JarSeverity.ERROR, first.get(0).severity());
  }

  private void assertAllowed(
      JarPlatform platform, String entryName, String descriptor, String serverApiVersion) {
    JarValidationContext.Builder builder =
        JarValidationContext.builder(platform)
            .installedPlugins(Arrays.asList("Vault", "PlaceholderAPI"));
    if (serverApiVersion != null) {
      builder.serverApiVersion(serverApiVersion);
    }
    JarValidationReport report =
        validator.validate(
            JarTestZips.zip(JarTestZips.entry(entryName, descriptor)), builder.build());
    assertEquals(JarVerdict.ALLOW, report.verdict(), entryName + " " + report.findings());
  }

  private void assertCode(byte[] bytes, String code) {
    JarValidationReport report =
        validator.validate(bytes, paperContext().requireDescriptor(false).build());
    assertTrue(report.hasCode(code), code + " missing from " + report.findings());
    assertEquals(JarVerdict.REJECT, report.verdict());
  }

  private static JarFinding finding(JarValidationReport report, String code) {
    for (JarFinding finding : report.findings()) {
      if (finding.code().equals(code)) {
        return finding;
      }
    }
    throw new AssertionError("missing finding " + code);
  }

  private static JarValidationContext.Builder paperContext() {
    return JarValidationContext.builder(JarPlatform.PAPER)
        .serverApiVersion("1.21")
        .installedPlugins(Arrays.asList("Vault", "PlaceholderAPI"));
  }

  private boolean hasCode(byte[] bytes, JarValidationLimits limits, String code) {
    return validator.validate(bytes, paperContext().limits(limits).build()).hasCode(code);
  }

  private static JarValidationLimits limits(
      long maxBytes,
      int maxEntries,
      long maxUncompressedBytes,
      int maxCompressionRatio,
      int maxEntryNameBytes,
      int maxDescriptorBytes,
      int maxDescriptorTotalBytes,
      int maxDependencies,
      int maxFindings) {
    return new JarValidationLimits(
        maxBytes,
        maxEntries,
        maxUncompressedBytes,
        maxCompressionRatio,
        maxEntryNameBytes,
        maxDescriptorBytes,
        maxDescriptorTotalBytes,
        maxDependencies,
        maxFindings);
  }

  private static String repeat(char value, int count) {
    StringBuilder result = new StringBuilder(count);
    for (int i = 0; i < count; i++) {
      result.append(value);
    }
    return result.toString();
  }

  private static String paperDescriptor() {
    return PLUGIN_YML
        .replace("name: DemoPlugin", "name: DemoPlugin")
        .replace("version: 1.2.3", "version: 1.2.4");
  }

  private static Properties loadProperties(String name) throws IOException {
    String resource = "/io/github/woxlo1/deploymc/core/validation/" + name;
    InputStream stream = JarValidatorTest.class.getResourceAsStream(resource);
    assertNotNull(stream, resource);
    try {
      Properties properties = new Properties();
      properties.load(stream);
      return properties;
    } finally {
      stream.close();
    }
  }

  private static void writeU32(byte[] bytes, int offset, long value) {
    for (int i = 0; i < 4; i++) {
      bytes[offset + i] = (byte) ((value >>> (i * 8)) & 0xffL);
    }
  }

  private static final String[] STABLE_CODES = {
    "jar.invalid-input",
    "jar.zip64-unsupported",
    "jar.zip-slip",
    "jar.duplicate-entry",
    "jar.symlink-entry",
    "jar.encrypted-entry",
    "jar.unsupported-compression",
    "jar.crc-mismatch",
    "jar.descriptor-invalid",
    "jar.descriptor-duplicate",
    "jar.descriptor-name-mismatch",
    "jar.descriptor-missing",
    "jar.platform-mismatch",
    "jar.api-version-newer",
    "jar.dependency-missing",
    "jar.hash-policy-invalid",
    "jar.hash-denied",
    "jar.hash-not-allowed",
    "jar.signature-unavailable",
    "jar.signature-invalid",
    "jar.byte-limit",
    "jar.entry-limit",
    "jar.uncompressed-limit",
    "jar.compression-ratio",
    "jar.name-limit",
    "jar.descriptor-limit",
    "jar.dependency-limit",
    "jar.platform-unknown",
    "jar.api-version-minor-newer",
    "jar.version-older",
    "jar.name-differs-from-installed",
    "jar.dependencies-unchecked",
    "jar.soft-dependency-missing",
    "jar.other-platform-descriptor",
    "jar.api-version-missing",
    "jar.api-version-unknown",
    "jar.installed-unknown",
    "jar.version-newer",
    "jar.version-same",
    "jar.version-unknown",
    "jar.descriptor-bom",
    "jar.hash-checked",
    "jar.signature-not-required",
    "jar.signature-verified",
    "jar.findings-truncated"
  };
}
