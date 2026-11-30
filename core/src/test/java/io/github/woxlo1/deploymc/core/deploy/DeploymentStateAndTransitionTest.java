package io.github.woxlo1.deploymc.core.deploy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DeploymentStateAndTransitionTest {

  @Test
  void statesMatchNormativeClassesAndWriteRule() {
    assertEquals(19, DeploymentState.values().length);
    assertEquals("initial", DeploymentState.CREATED.stateClass());
    assertEquals("across-process", DeploymentState.RESTARTING.stateClass());
    assertEquals("safe", DeploymentState.SAFE_STATE.stateClass());

    Set<DeploymentState> terminal = new HashSet<DeploymentState>();
    Set<DeploymentState> writers = new HashSet<DeploymentState>();
    for (DeploymentState state : DeploymentState.values()) {
      if (state.terminal()) {
        terminal.add(state);
      }
      if (state.targetWrites() == DeploymentState.TargetWrites.YES) {
        writers.add(state);
      }
    }
    assertEquals(
        new HashSet<DeploymentState>(
            Arrays.asList(
                DeploymentState.REJECTED,
                DeploymentState.SUCCEEDED,
                DeploymentState.ROLLED_BACK,
                DeploymentState.CANCELLED,
                DeploymentState.SAFE_STATE)),
        terminal);
    assertEquals(
        new HashSet<DeploymentState>(
            Arrays.asList(DeploymentState.APPLYING, DeploymentState.ROLLING_BACK)),
        writers);
    assertEquals(DeploymentState.TargetWrites.UNKNOWN, DeploymentState.SAFE_STATE.targetWrites());
  }

  @Test
  void transitionsAreClosedAndReasonCodesAreStable() throws DeploymentException {
    assertEquals(29, TransitionTable.all().size());
    Set<String> triples = new HashSet<String>();
    for (Transition transition : TransitionTable.all()) {
      assertEquals("deployment.state", transition.emits());
      assertTrue(transition.reasonCode().startsWith("deploy."));
      assertNotNull(transition.guard());
      triples.add(transition.from() + "|" + transition.to() + "|" + transition.trigger());
    }
    assertEquals(29, triples.size());

    Transition approval = TransitionTable.require(DeploymentState.AWAITING_APPROVAL, "approve");
    assertEquals(DeploymentState.APPROVED, approval.to());
    assertEquals(Transition.ActorKind.APPROVER, approval.actor());
    assertEquals("deploy.approve", approval.reasonCode());

    DeploymentException failure =
        assertThrows(
            DeploymentException.class,
            () -> TransitionTable.require(DeploymentState.SUCCEEDED, "approve"));
    assertEquals("deployments.invalid-state", failure.code());
  }

  @Test
  void cancellationIsReachableOnlyBeforeTargetWrites() {
    Set<DeploymentState> cancellable = new HashSet<DeploymentState>();
    for (DeploymentState state : DeploymentState.values()) {
      if (TransitionTable.cancellable(state)) {
        cancellable.add(state);
      }
    }
    assertEquals(
        new HashSet<DeploymentState>(
            Arrays.asList(
                DeploymentState.CREATED,
                DeploymentState.UPLOADING,
                DeploymentState.VALIDATING,
                DeploymentState.STAGED,
                DeploymentState.AWAITING_APPROVAL)),
        cancellable);
    assertFalse(TransitionTable.cancellable(DeploymentState.APPLYING));
    assertFalse(TransitionTable.cancellable(DeploymentState.ROLLING_BACK));
  }

  @Test
  void diagnosticsAreLocalized() {
    DeploymentException failure = new DeploymentException(DeploymentException.Reason.BUSY, "token");
    assertTrue(failure.localizedMessage(Locale.ENGLISH).contains("Another deployment"));
    assertTrue(failure.localizedMessage(Locale.JAPANESE).contains("別のデプロイ"));
    assertEquals("deployments.busy", failure.code());
  }
}
