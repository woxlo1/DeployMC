package io.github.woxlo1.deploymc.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class DeploymentOutcomeTest {

  @Test
  void copiesAndFreezesChangedPaths() {
    List<String> paths = new ArrayList<String>(Arrays.asList("plugins/A.jar", "plugins/B.jar"));
    DeploymentOutcome outcome =
        new DeploymentOutcome("deploy-1", DeploymentOutcomeState.SUCCEEDED, paths, 1000L);
    paths.add("plugins/C.jar");

    assertEquals(2, outcome.changedPaths().size());
    assertThrows(
        UnsupportedOperationException.class, () -> outcome.changedPaths().add("plugins/D.jar"));
  }

  @Test
  void rejectsInvalidFields() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new DeploymentOutcome(
                "deploy-1", DeploymentOutcomeState.FAILED, Arrays.asList("../escape"), 1000L));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new DeploymentOutcome(
                "deploy-1",
                DeploymentOutcomeState.FAILED,
                java.util.Collections.<String>emptyList(),
                -1L));
    assertThrows(
        NullPointerException.class,
        () ->
            new DeploymentOutcome(
                "deploy-1", null, java.util.Collections.<String>emptyList(), 1000L));
  }

  @Test
  void outcomeStatesAreTerminalAndClosed() {
    for (DeploymentOutcomeState state : DeploymentOutcomeState.values()) {
      assertTrue(state.terminal());
    }
    assertEquals(4, DeploymentOutcomeState.values().length);
  }

  @Test
  void equalityUsesEveryField() {
    DeploymentOutcome first =
        new DeploymentOutcome(
            "deploy-1", DeploymentOutcomeState.CANCELLED, Arrays.asList("plugins/A.jar"), 1000L);
    DeploymentOutcome second =
        new DeploymentOutcome(
            "deploy-1", DeploymentOutcomeState.CANCELLED, Arrays.asList("plugins/A.jar"), 1000L);
    DeploymentOutcome third =
        new DeploymentOutcome(
            "deploy-1", DeploymentOutcomeState.CANCELLED, Arrays.asList("plugins/A.jar"), 1001L);

    assertEquals(first, second);
    assertEquals(first.hashCode(), second.hashCode());
    assertEquals(false, first.equals(third));
  }
}
