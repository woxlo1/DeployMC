package io.github.woxlo1.deploymc.core.staging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import org.junit.jupiter.api.Test;

/** Closed decision-table behavior for WP-5.3 application strategies. */
class StagingDecisionTest {

  @Test
  void firstMatchingDecisionMatchesTheNormativePriority() throws Exception {
    for (TargetLoadState load : TargetLoadState.values()) {
      for (CapabilityState updateFolder : CapabilityState.values()) {
        for (CapabilityState restartSwap : CapabilityState.values()) {
          for (CapabilityState directReplace : CapabilityState.values()) {
            ApplicationObservation observation =
                ApplicationObservation.of(load, updateFolder, restartSwap, directReplace);
            ApplicationStrategy expected = expected(load, updateFolder, restartSwap, directReplace);
            assertEquals(
                expected, ApplicationDecisionResolver.decide(observation), observation.toString());
          }
        }
      }
    }
  }

  @Test
  void loadedTargetsNeverSelectTheDirectWriteStrategy() throws Exception {
    for (CapabilityState updateFolder : CapabilityState.values()) {
      for (CapabilityState restartSwap : CapabilityState.values()) {
        for (CapabilityState directReplace : CapabilityState.values()) {
          ApplicationStrategy strategy =
              ApplicationDecisionResolver.decide(
                  ApplicationObservation.of(
                      TargetLoadState.LOADED, updateFolder, restartSwap, directReplace));
          assertFalse(strategy.directWrite(), "loaded target must never select a direct write");
        }
      }
    }
  }

  @Test
  void unknownCapabilitiesAndUnknownLoadStateFailClosed() throws Exception {
    ApplicationObservation unknownLoad =
        ApplicationObservation.of(
            TargetLoadState.UNKNOWN,
            CapabilityState.UNAVAILABLE,
            CapabilityState.UNAVAILABLE,
            CapabilityState.AVAILABLE);
    assertEquals(ApplicationStrategy.REFUSE, ApplicationDecisionResolver.decide(unknownLoad));

    ApplicationObservation unknownDirectCapability =
        ApplicationObservation.of(
            TargetLoadState.UNLOADED,
            CapabilityState.UNAVAILABLE,
            CapabilityState.UNAVAILABLE,
            CapabilityState.UNKNOWN);
    assertEquals(
        ApplicationStrategy.REFUSE, ApplicationDecisionResolver.decide(unknownDirectCapability));

    ApplicationObservation unrelatedUnknownCapability =
        ApplicationObservation.of(
            TargetLoadState.UNLOADED,
            CapabilityState.UNKNOWN,
            CapabilityState.UNAVAILABLE,
            CapabilityState.AVAILABLE);
    assertEquals(
        ApplicationStrategy.DIRECT_UNLOADED,
        ApplicationDecisionResolver.decide(unrelatedUnknownCapability));

    assertEquals(
        DeploymentException.Reason.STAGING_INVALID.code(),
        assertThrows(
                DeploymentException.class,
                () ->
                    ApplicationObservation.of(
                        null,
                        CapabilityState.AVAILABLE,
                        CapabilityState.AVAILABLE,
                        CapabilityState.AVAILABLE))
            .code());
    assertThrows(DeploymentException.class, () -> ApplicationDecisionResolver.decide(null));
  }

  @Test
  void closedStrategyVocabularyCarriesNormativeFlags() {
    assertEquals(4, ApplicationStrategy.values().length);
    assertFalse(ApplicationStrategy.UPDATE_FOLDER.directWrite());
    assertTrue(ApplicationStrategy.UPDATE_FOLDER.requiresRestart());
    assertFalse(ApplicationStrategy.RESTART_TIME_SWAP.directWrite());
    assertTrue(ApplicationStrategy.RESTART_TIME_SWAP.requiresRestart());
    assertTrue(ApplicationStrategy.DIRECT_UNLOADED.directWrite());
    assertFalse(ApplicationStrategy.DIRECT_UNLOADED.requiresRestart());
    assertFalse(ApplicationStrategy.REFUSE.directWrite());
    assertFalse(ApplicationStrategy.REFUSE.requiresRestart());
  }

  private static ApplicationStrategy expected(
      TargetLoadState load,
      CapabilityState updateFolder,
      CapabilityState restartSwap,
      CapabilityState directReplace) {
    if (updateFolder == CapabilityState.AVAILABLE) {
      return ApplicationStrategy.UPDATE_FOLDER;
    }
    if (restartSwap == CapabilityState.AVAILABLE) {
      return ApplicationStrategy.RESTART_TIME_SWAP;
    }
    if (load == TargetLoadState.UNLOADED && directReplace == CapabilityState.AVAILABLE) {
      return ApplicationStrategy.DIRECT_UNLOADED;
    }
    return ApplicationStrategy.REFUSE;
  }
}
