package io.github.woxlo1.deploymc.core.console;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.spi.ConsoleLine;
import io.github.woxlo1.deploymc.core.spi.LoadedPlugin;
import io.github.woxlo1.deploymc.core.verification.LogAttribution;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class LogAttributionClassifierTest {
  @Test
  void orderedHighMediumUnattributedAndUnknownRulesFailClosed() {
    LoadedPlugin target = new LoadedPlugin("DeployMC", "1", "io.github.example.DeployMC", true);
    LoadedPlugin other = new LoadedPlugin("Other", "1", "com.example.Other", true);
    java.util.List<LoadedPlugin> loaded = Arrays.asList(target, other);

    assertEquals(
        LogAttribution.TARGET, LogAttributionClassifier.classify(line("x", "DeployMC"), loaded));
    assertEquals(
        LogAttribution.TARGET,
        LogAttributionClassifier.classify(line("[DeployMC] hello", "x"), loaded));
    assertEquals(
        LogAttribution.TARGET,
        LogAttributionClassifier.classify(line("x", "io.github.example.DeployMC"), loaded));
    assertEquals(
        LogAttribution.TARGET,
        LogAttributionClassifier.classify(line("x", "io.github.example.sub.Plugin"), loaded));
    assertEquals(
        LogAttribution.OTHER,
        LogAttributionClassifier.targetOnly(line("x", "Other"), loaded, "DeployMC"));
    assertEquals(
        LogAttribution.UNATTRIBUTED,
        LogAttributionClassifier.classify(line("x", "unknown"), Collections.emptyList()));
    assertEquals(
        LogAttribution.UNKNOWN, LogAttributionClassifier.classify(line("x", "unknown"), null));
    assertTrue(LogAttributionClassifier.exceptionLevel("SEVERE"));
    assertTrue(LogAttributionClassifier.exceptionLevel("ERROR"));
    assertFalse(LogAttributionClassifier.exceptionLevel("INFO"));
  }

  private static ConsoleLine line(String message, String logger) {
    return new ConsoleLine(0L, "ERROR", logger, "thread", message);
  }
}
