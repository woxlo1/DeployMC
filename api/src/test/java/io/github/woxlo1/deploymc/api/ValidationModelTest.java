package io.github.woxlo1.deploymc.api;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ValidationModelTest {

  private static final byte[] CONTENT = "hello".getBytes(StandardCharsets.UTF_8);

  @Test
  void candidateFileCopiesContentInBothDirections() {
    byte[] source = CONTENT.clone();
    CandidateFile file =
        new CandidateFile("plugins/Example/config.yml", source, TestSupport.REVISION);
    source[0] = 'X';

    byte[] first = file.content();
    assertArrayEquals(CONTENT, first);
    first[0] = 'Y';
    assertArrayEquals(CONTENT, file.content());
    assertEquals(TestSupport.REVISION, file.revision());
  }

  @Test
  void candidateFileRejectsUnsafePathsAndMalformedRevisions() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new CandidateFile("../secret.txt", CONTENT, TestSupport.REVISION));
    assertThrows(
        IllegalArgumentException.class,
        () -> new CandidateFile("/absolute.txt", CONTENT, TestSupport.REVISION));
    assertThrows(
        IllegalArgumentException.class,
        () -> new CandidateFile("plugins\\Example\\config.yml", CONTENT, TestSupport.REVISION));
    assertThrows(
        IllegalArgumentException.class,
        () -> new CandidateFile("plugins//Example/config.yml", CONTENT, TestSupport.REVISION));
    assertThrows(
        IllegalArgumentException.class,
        () -> new CandidateFile("plugins/Example/config.yml", CONTENT, "sha256:ABC"));
  }

  @Test
  void candidateFileEqualityUsesContent() {
    CandidateFile first =
        new CandidateFile("plugins/Example/config.yml", CONTENT, TestSupport.REVISION);
    CandidateFile second =
        new CandidateFile("plugins/Example/config.yml", CONTENT.clone(), TestSupport.REVISION);
    CandidateFile third =
        new CandidateFile(
            "plugins/Example/config.yml",
            "other".getBytes(StandardCharsets.UTF_8),
            TestSupport.REVISION);

    assertEquals(first, second);
    assertEquals(first.hashCode(), second.hashCode());
    assertFalse(first.equals(third));
  }

  @Test
  void validationContextCopiesAndFreezesCollections() {
    List<CandidateFile> files = new ArrayList<CandidateFile>();
    files.add(new CandidateFile("plugins/Example/config.yml", CONTENT, TestSupport.REVISION));
    Map<String, String> attributes = new LinkedHashMap<String, String>();
    attributes.put("source", "upload");

    ValidationContext context =
        new ValidationContext("deploy-1", TestSupport.platform(), files, attributes);
    files.clear();
    attributes.put("source", "changed");

    assertEquals(1, context.files().size());
    assertEquals("upload", context.attributes().get("source"));
    assertThrows(
        UnsupportedOperationException.class,
        () ->
            context
                .files()
                .add(new CandidateFile("plugins/Other/config.yml", CONTENT, TestSupport.REVISION)));
    assertThrows(
        UnsupportedOperationException.class, () -> context.attributes().put("other", "value"));
  }

  @Test
  void validationContextEnforcesAttributeAndIdBounds() {
    Map<String, String> tooMany = new LinkedHashMap<String, String>();
    for (int index = 0; index <= ValidationContext.MAX_ATTRIBUTES; index++) {
      tooMany.put("key-" + index, "value");
    }

    assertThrows(
        IllegalArgumentException.class,
        () ->
            new ValidationContext(
                "deploy-1",
                TestSupport.platform(),
                java.util.Collections.<CandidateFile>emptyList(),
                tooMany));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new ValidationContext(
                " ",
                TestSupport.platform(),
                java.util.Collections.<CandidateFile>emptyList(),
                java.util.Collections.<String, String>emptyMap()));
  }

  @Test
  void validationResultIsBoundedAndDetectsErrors() {
    ValidationFinding warning =
        new ValidationFinding(
            ValidationSeverity.WARNING, "example_plugin.header-missing", "No header", null);
    ValidationFinding error =
        new ValidationFinding(
            ValidationSeverity.ERROR,
            "example_plugin.broken",
            "Broken file",
            "plugins/Example/config.yml");

    ValidationResult warningsOnly = ValidationResult.of(warning);
    assertFalse(warningsOnly.hasErrors());
    assertTrue(ValidationResult.of(warning, error).hasErrors());
    assertTrue(ValidationResult.ok().findings().isEmpty());
    assertThrows(UnsupportedOperationException.class, () -> warningsOnly.findings().add(error));

    List<ValidationFinding> tooMany = new ArrayList<ValidationFinding>();
    for (int index = 0; index <= ValidationResult.MAX_FINDINGS; index++) {
      tooMany.add(warning);
    }
    assertThrows(IllegalArgumentException.class, () -> new ValidationResult(tooMany));
  }

  @Test
  void validationFindingValidatesItsFields() {
    assertEquals(
        ValidationSeverity.ERROR,
        new ValidationFinding(ValidationSeverity.ERROR, "example_plugin.broken", "Broken", null)
            .severity());
    assertThrows(
        IllegalArgumentException.class,
        () -> new ValidationFinding(ValidationSeverity.ERROR, "not-namespaced", "Broken", null));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new ValidationFinding(
                ValidationSeverity.ERROR, "example_plugin.broken", "Broken", "../escape"));
    assertThrows(
        NullPointerException.class,
        () -> new ValidationFinding(null, "example_plugin.broken", "Broken", null));
  }

  @Test
  void severityBlocksOnlyForErrors() {
    assertTrue(ValidationSeverity.ERROR.blocksDeployment());
    assertFalse(ValidationSeverity.WARNING.blocksDeployment());
    assertFalse(ValidationSeverity.INFO.blocksDeployment());
    assertEquals(
        Arrays.asList(ValidationSeverity.values()),
        Arrays.asList(
            ValidationSeverity.ERROR, ValidationSeverity.WARNING, ValidationSeverity.INFO));
  }
}
