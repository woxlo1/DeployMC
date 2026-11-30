package io.github.woxlo1.deploymc.core.jar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.files.FileRevision;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Feeds the committed PART 35 archive corpus through the real validator. */
class JarValidatorHostileFixturesTest {

  private static final String MANIFEST = "/hostile-inputs/hostile-inputs-manifest.properties";
  private static final List<String> REQUIRED_FIXTURES =
      Arrays.asList(
          "zip_slip",
          "zip_bomb",
          "duplicate_entries",
          "duplicate_descriptor",
          "encrypted_entry",
          "symlink_entry");
  private static final JarValidationLimits LIMITS = JarValidationLimits.small();

  @TempDir static Path generated;

  private static Properties manifest;
  private static Path repositoryRoot;

  @BeforeAll
  static void generateCorpus() throws Exception {
    manifest = new Properties();
    InputStream stream = JarValidatorHostileFixturesTest.class.getResourceAsStream(MANIFEST);
    assertNotNull(stream, MANIFEST);
    try {
      manifest.load(stream);
    } finally {
      stream.close();
    }
    repositoryRoot = locateRepositoryRoot(Paths.get("").toAbsolutePath());
    Path generator =
        repositoryRoot.resolve("tests/security/hostile-inputs/generate_hostile_inputs.py");
    assertTrue(Files.exists(generator), generator.toString());
    String python = System.getenv("DEPLOYMC_PYTHON");
    if (python == null || python.trim().isEmpty()) {
      python = "python";
    }
    ProcessBuilder builder =
        new ProcessBuilder(python, generator.toString(), generated.toString())
            .directory(repositoryRoot.toFile())
            .redirectErrorStream(true);
    Process process = builder.start();
    String output = readAll(process.getInputStream());
    int exitCode = process.waitFor();
    assertEquals(0, exitCode, output);
  }

  @Test
  void generatedFixturesMatchCommittedManifestWithoutRewritingReaderValues() throws IOException {
    assertEquals("1", manifest.getProperty("schema.version"));
    assertEquals("2026-11-22.1", manifest.getProperty("corpus.version"));
    assertEquals("10", manifest.getProperty("fixture.count"));
    for (String id : REQUIRED_FIXTURES) {
      byte[] bytes = fixture(id);
      String digest = FileRevision.of(bytes).substring("sha256:".length());
      assertEquals(manifest.getProperty("fixture." + id + ".sha256"), digest, id);
      assertEquals(
          Long.parseLong(manifest.getProperty("fixture." + id + ".bytes")), bytes.length, id);
    }
    assertEquals(
        "not-rejected-by-source-review", manifest.getProperty("fixture.zip_slip.current.reader"));
    assertEquals(
        "not-rejected-by-source-review",
        manifest.getProperty("fixture.duplicate_entries.current.reader"));
    assertEquals(
        "not-rejected-by-source-review",
        manifest.getProperty("fixture.symlink_entry.current.reader"));
    assertEquals(
        "rejected:diff.descriptor-duplicate",
        manifest.getProperty("fixture.duplicate_descriptor.current.reader"));
    assertEquals(
        "rejected:diff.zip-encrypted",
        manifest.getProperty("fixture.encrypted_entry.current.reader"));
  }

  @Test
  void zipSlipFixtureIsRejectedByProductCode() throws IOException {
    assertCode("zip_slip", "jar.zip-slip");
  }

  @Test
  void zipBombFixtureIsRejectedByProductCode() throws IOException {
    assertCode("zip_bomb", "jar.uncompressed-limit");
  }

  @Test
  void duplicateEntryFixtureIsRejectedByProductCode() throws IOException {
    assertCode("duplicate_entries", "jar.duplicate-entry");
  }

  @Test
  void duplicateDescriptorFixtureIsRejectedByProductCode() throws IOException {
    assertCode("duplicate_descriptor", "jar.descriptor-duplicate");
  }

  @Test
  void encryptedEntryFixtureIsRejectedByProductCode() throws IOException {
    assertCode("encrypted_entry", "jar.encrypted-entry");
  }

  @Test
  void symlinkEntryFixtureIsRejectedByProductCode() throws IOException {
    assertCode("symlink_entry", "jar.symlink-entry");
  }

  private static void assertCode(String id, String code) throws IOException {
    JarValidationReport report = validator().validate(fixture(id), context());
    assertTrue(report.hasCode(code), id + ": " + code + " missing from " + report.findings());
    assertEquals(JarVerdict.REJECT, report.verdict());
  }

  private static JarValidator validator() {
    return new JarValidator();
  }

  private static JarValidationContext context() {
    return JarValidationContext.builder(io.github.woxlo1.deploymc.core.jar.JarPlatform.PAPER)
        .requireDescriptor(false)
        .limits(LIMITS)
        .build();
  }

  private static byte[] fixture(String id) throws IOException {
    String relative = manifest.getProperty("fixture." + id + ".file");
    assertNotNull(relative, id);
    return Files.readAllBytes(generated.resolve(relative));
  }

  private static Path locateRepositoryRoot(Path start) {
    Path current = start;
    while (current != null) {
      if (Files.exists(
          current.resolve("tests/security/hostile-inputs/generate_hostile_inputs.py"))) {
        return current;
      }
      current = current.getParent();
    }
    throw new IllegalStateException("Could not locate repository root from " + start);
  }

  private static String readAll(InputStream stream) throws IOException {
    BufferedReader reader =
        new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
    StringBuilder result = new StringBuilder();
    String line;
    while ((line = reader.readLine()) != null) {
      result.append(line).append('\n');
    }
    return result.toString();
  }
}
