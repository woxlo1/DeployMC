package io.github.woxlo1.deploymc.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.api.internal.ExtensionRegistry;
import io.github.woxlo1.deploymc.api.internal.ValidatorExecution;
import io.github.woxlo1.deploymc.api.internal.ValidatorOutcome;
import io.github.woxlo1.deploymc.api.internal.ValidatorPipeline;
import io.github.woxlo1.deploymc.api.internal.ValidatorRunResult;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class ValidatorPipelineTest {

  private static final ValidationFinding WARNING =
      new ValidationFinding(ValidationSeverity.WARNING, "example.warning", "warning", null);
  private static final ValidationFinding ERROR =
      new ValidationFinding(ValidationSeverity.ERROR, "example.error", "error", "plugins/A.yml");

  @Test
  void runsInRegistrationOrderAndPassesCleanResults() {
    ExtensionRegistry registry = registry();
    final List<String> order = Collections.synchronizedList(new ArrayList<String>());
    registry.registerPreDeploymentValidator(
        "first",
        context -> {
          order.add("first");
          return ValidationResult.ok();
        });
    registry.registerPreDeploymentValidator(
        "second",
        context -> {
          order.add("second");
          return ValidationResult.of(WARNING);
        });

    ValidatorRunResult result = new ValidatorPipeline(registry, 1000L).run(context());

    assertEquals(Arrays.asList("first", "second"), order);
    assertFalse(result.blocked());
    assertFalse(result.truncated());
    assertEquals(1, result.findings().size());
    assertEquals(2, result.executions().size());
    assertEquals(ValidatorOutcome.PASSED, result.executions().get(0).outcome());
    assertEquals(ValidatorOutcome.PASSED, result.executions().get(1).outcome());
    registry.close();
  }

  @Test
  void blocksOnErrorAndMergesFindingsInRegistrationOrder() {
    ExtensionRegistry registry = registry();
    ValidationFinding info =
        new ValidationFinding(ValidationSeverity.INFO, "example.info", "info", null);
    registry.registerPreDeploymentValidator("error", context -> ValidationResult.of(ERROR));
    registry.registerPreDeploymentValidator(
        "warnings", context -> ValidationResult.of(WARNING, info));

    ValidatorRunResult result = new ValidatorPipeline(registry, 1000L).run(context());

    assertTrue(result.blocked());
    assertEquals(Arrays.asList("example.error", "example.warning", "example.info"), codes(result));
    assertEquals(ValidatorOutcome.FAILED, result.executions().get(0).outcome());
    assertEquals(ValidatorOutcome.PASSED, result.executions().get(1).outcome());
    registry.close();
  }

  @Test
  void treatsNullAndThrowAsFailuresAndContinues() {
    ExtensionRegistry registry = registry();
    final List<String> order = Collections.synchronizedList(new ArrayList<String>());
    registry.registerPreDeploymentValidator(
        "returns-null",
        context -> {
          order.add("returns-null");
          return null;
        });
    registry.registerPreDeploymentValidator(
        "throws",
        context -> {
          order.add("throws");
          throw new IllegalStateException("secret detail that must not leak");
        });
    registry.registerPreDeploymentValidator(
        "after",
        context -> {
          order.add("after");
          return ValidationResult.ok();
        });

    ValidatorRunResult result = new ValidatorPipeline(registry, 1000L).run(context());

    assertEquals(Arrays.asList("returns-null", "throws", "after"), order);
    assertTrue(result.blocked());
    assertEquals(3, result.executions().size());
    assertEquals(ValidatorOutcome.THREW, result.executions().get(0).outcome());
    assertEquals(ValidatorOutcome.THREW, result.executions().get(1).outcome());
    assertEquals(ValidatorOutcome.PASSED, result.executions().get(2).outcome());
    assertEquals(2, result.findings().size());
    for (ValidationFinding finding : result.findings()) {
      assertEquals(ValidatorPipeline.FAILURE_CODE, finding.code());
      assertEquals(ValidationSeverity.ERROR, finding.severity());
      assertFalse(finding.message().contains("secret"));
    }
    registry.close();
  }

  @Test
  void timesOutAndContinuesWithTheNextValidator() {
    ExtensionRegistry registry = registry();
    registry.registerPreDeploymentValidator(
        "slow",
        context -> {
          sleep(5000L);
          return ValidationResult.ok();
        });
    registry.registerPreDeploymentValidator("fast", context -> ValidationResult.of(WARNING));

    long started = System.nanoTime();
    ValidatorRunResult result = new ValidatorPipeline(registry, 50L).run(context());
    long elapsedMillis = (System.nanoTime() - started) / 1000000L;

    assertTrue(result.blocked());
    assertEquals(ValidatorOutcome.TIMED_OUT, result.executions().get(0).outcome());
    assertEquals(ValidatorOutcome.PASSED, result.executions().get(1).outcome());
    assertTrue(elapsedMillis < 3000L, "pipeline waited " + elapsedMillis + " ms");
    assertEquals(2, result.findings().size());
    assertEquals(ValidatorPipeline.FAILURE_CODE, result.findings().get(0).code());
    registry.close();
  }

  @Test
  void mergedFindingsAreBoundedAndTruncationDoesNotHideAnError() {
    ExtensionRegistry registry = registry();
    final ValidationFinding[] many = new ValidationFinding[200];
    for (int index = 0; index < many.length; index++) {
      many[index] = WARNING;
    }
    for (int index = 0; index < 8; index++) {
      registry.registerPreDeploymentValidator(
          "many-" + index, context -> new ValidationResult(Arrays.asList(many)));
    }
    registry.registerPreDeploymentValidator("late-error", context -> ValidationResult.of(ERROR));

    ValidatorRunResult result = new ValidatorPipeline(registry, 1000L).run(context());

    assertTrue(result.truncated());
    assertEquals(ValidatorPipeline.MAX_MERGED_FINDINGS, result.findings().size());
    assertTrue(result.blocked());
    assertEquals(ValidatorOutcome.FAILED, result.executions().get(8).outcome());
    registry.close();
  }

  @Test
  void snapshotIsStableWhenARegistrationClosesDuringTheRun() {
    ExtensionRegistry registry = registry();
    final ApiRegistration[] second = new ApiRegistration[1];
    registry.registerPreDeploymentValidator(
        "first",
        context -> {
          second[0].close();
          return ValidationResult.ok();
        });
    second[0] = registry.registerPreDeploymentValidator("second", context -> ValidationResult.ok());

    ValidatorRunResult result = new ValidatorPipeline(registry, 1000L).run(context());

    assertFalse(result.blocked());
    assertEquals(2, result.executions().size());
    assertEquals("first", result.executions().get(0).id());
    assertEquals("second", result.executions().get(1).id());
    assertFalse(second[0].isActive());
    registry.close();
  }

  @Test
  void noValidatorsIsAnUnblockedEmptyRun() {
    ExtensionRegistry registry = registry();

    ValidatorRunResult result = new ValidatorPipeline(registry, 1000L).run(context());

    assertFalse(result.blocked());
    assertTrue(result.executions().isEmpty());
    assertTrue(result.findings().isEmpty());
    registry.close();
  }

  @Test
  void executionRecordsAreValueObjects() {
    ValidatorExecution first = new ValidatorExecution("id", ValidatorOutcome.THREW, 2);
    ValidatorExecution second = new ValidatorExecution("id", ValidatorOutcome.THREW, 2);

    assertEquals(first, second);
    assertEquals(first.hashCode(), second.hashCode());
    assertEquals(ValidatorOutcome.THREW, first.outcome());
    assertFalse(first.outcome().isSuccess());
  }

  private static ExtensionRegistry registry() {
    return new ExtensionRegistry(TestSupport.serverInfo(), "1.0.0");
  }

  private static ValidationContext context() {
    return new ValidationContext(
        "deploy-1",
        TestSupport.platform(),
        Collections.<CandidateFile>emptyList(),
        Collections.<String, String>emptyMap());
  }

  private static List<String> codes(ValidatorRunResult result) {
    List<String> codes = new ArrayList<String>();
    for (ValidationFinding finding : result.findings()) {
      codes.add(finding.code());
    }
    return codes;
  }

  private static void sleep(long millis) {
    try {
      Thread.sleep(millis);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
    }
  }
}
