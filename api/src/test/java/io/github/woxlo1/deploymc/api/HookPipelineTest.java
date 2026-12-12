package io.github.woxlo1.deploymc.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.api.internal.ExtensionRegistry;
import io.github.woxlo1.deploymc.api.internal.HookExecution;
import io.github.woxlo1.deploymc.api.internal.HookOutcome;
import io.github.woxlo1.deploymc.api.internal.HookPipeline;
import io.github.woxlo1.deploymc.api.internal.HookRunResult;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class HookPipelineTest {

  @Test
  void runsHooksInRegistrationOrderAndReportsCompletion() {
    ExtensionRegistry registry = registry();
    final List<String> order = Collections.synchronizedList(new ArrayList<String>());
    registry.registerPostDeploymentHook("first", outcome -> order.add("first"));
    registry.registerPostDeploymentHook("second", outcome -> order.add("second"));

    HookRunResult result = new HookPipeline(registry, 1000L).run(outcome());

    assertEquals(Arrays.asList("first", "second"), order);
    assertTrue(result.allCompleted());
    assertEquals(HookOutcome.COMPLETED, result.executions().get(0).outcome());
    assertEquals(HookOutcome.COMPLETED, result.executions().get(1).outcome());
    registry.close();
  }

  @Test
  void containsAThrowingHookAndContinues() {
    ExtensionRegistry registry = registry();
    final List<String> order = Collections.synchronizedList(new ArrayList<String>());
    registry.registerPostDeploymentHook(
        "throws",
        outcome -> {
          order.add("throws");
          throw new IllegalStateException("hook detail");
        });
    registry.registerPostDeploymentHook("after", outcome -> order.add("after"));

    HookRunResult result = new HookPipeline(registry, 1000L).run(outcome());

    assertEquals(Arrays.asList("throws", "after"), order);
    assertFalse(result.allCompleted());
    assertEquals(HookOutcome.FAILED, result.executions().get(0).outcome());
    assertEquals(HookOutcome.COMPLETED, result.executions().get(1).outcome());
    registry.close();
  }

  @Test
  void timesOutSlowHookAndContinues() {
    ExtensionRegistry registry = registry();
    registry.registerPostDeploymentHook("slow", outcome -> sleep(5000L));
    registry.registerPostDeploymentHook("fast", outcome -> {});

    long started = System.nanoTime();
    HookRunResult result = new HookPipeline(registry, 50L).run(outcome());
    long elapsedMillis = (System.nanoTime() - started) / 1000000L;

    assertFalse(result.allCompleted());
    assertEquals(HookOutcome.TIMED_OUT, result.executions().get(0).outcome());
    assertEquals(HookOutcome.COMPLETED, result.executions().get(1).outcome());
    assertTrue(elapsedMillis < 3000L, "pipeline waited " + elapsedMillis + " ms");
    registry.close();
  }

  @Test
  void noHooksIsAnAllCompletedEmptyRun() {
    ExtensionRegistry registry = registry();

    HookRunResult result = new HookPipeline(registry, 1000L).run(outcome());

    assertTrue(result.allCompleted());
    assertTrue(result.executions().isEmpty());
    registry.close();
  }

  @Test
  void executionRecordsAreValueObjects() {
    HookExecution first = new HookExecution("id", HookOutcome.TIMED_OUT);
    HookExecution second = new HookExecution("id", HookOutcome.TIMED_OUT);

    assertEquals(first, second);
    assertEquals(first.hashCode(), second.hashCode());
    assertFalse(first.outcome().isSuccess());
  }

  private static ExtensionRegistry registry() {
    return new ExtensionRegistry(TestSupport.serverInfo(), "1.0.0");
  }

  private static DeploymentOutcome outcome() {
    return new DeploymentOutcome(
        "deploy-1", DeploymentOutcomeState.SUCCEEDED, Collections.<String>emptyList(), 1000L);
  }

  private static void sleep(long millis) {
    try {
      Thread.sleep(millis);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
    }
  }
}
