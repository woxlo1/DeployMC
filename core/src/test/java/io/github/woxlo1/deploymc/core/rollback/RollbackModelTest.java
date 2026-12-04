package io.github.woxlo1.deploymc.core.rollback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.restart.RestartMode;
import io.github.woxlo1.deploymc.core.verification.VerificationCheckKind;
import io.github.woxlo1.deploymc.core.verification.VerificationResult;
import io.github.woxlo1.deploymc.core.verification.VerificationStatus;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;

final class RollbackModelTest {

  @Test
  void rollbackStatusIsClosedAndOnlyRolledBackSucceeds() {
    assertEquals(
        Arrays.asList(
            RollbackStatus.RESTORING,
            RollbackStatus.RESTORED,
            RollbackStatus.RESTARTING,
            RollbackStatus.RESTART_PENDING,
            RollbackStatus.VERIFYING,
            RollbackStatus.ROLLED_BACK,
            RollbackStatus.ROLLBACK_FAILED,
            RollbackStatus.SAFE_STATE,
            RollbackStatus.UNKNOWN),
        Arrays.asList(RollbackStatus.values()));

    for (RollbackStatus status : RollbackStatus.values()) {
      assertEquals(status == RollbackStatus.ROLLED_BACK, status.success());
      if (status != RollbackStatus.ROLLED_BACK && status != RollbackStatus.SAFE_STATE) {
        assertFalse(status.terminal());
      }
    }
    assertTrue(RollbackStatus.ROLLED_BACK.terminal());
    assertTrue(RollbackStatus.SAFE_STATE.terminal());
    assertNull(RollbackStatus.parse("NOT_IMPLEMENTED"));
    assertNull(RollbackStatus.parse("NOT_RUN"));
    assertNull(RollbackStatus.parse("TIMEOUT"));
    assertNull(RollbackStatus.parse(null));
  }

  @Test
  void rollbackRequestIsBoundedAndRequiresKnownRestartMode() {
    RollbackRequest request = new RollbackRequest("deploy-1", RestartMode.SHUTDOWN_ONLY, true, 1);
    assertEquals("deploy-1", request.deploymentId());
    assertEquals(RestartMode.SHUTDOWN_ONLY, request.originalRestartMode());
    assertTrue(request.restartRequired());
    assertEquals(1, request.restartAttempt());

    assertThrows(
        IllegalArgumentException.class,
        () -> new RollbackRequest(null, RestartMode.NONE, false, 0));
    assertThrows(
        IllegalArgumentException.class, () -> new RollbackRequest("", RestartMode.NONE, false, 0));
    assertThrows(
        IllegalArgumentException.class, () -> new RollbackRequest("deploy-1", null, false, 0));
    assertThrows(
        IllegalArgumentException.class,
        () -> new RollbackRequest("deploy-1", RestartMode.NONE, false, -1));
    assertThrows(
        IllegalArgumentException.class,
        () -> new RollbackRequest("deploy-1", RestartMode.NONE, false, 11));
  }

  @Test
  void restartDefaultIsFailClosedNotImplemented() {
    RollbackRequest request =
        new RollbackRequest("deploy-1", RestartMode.SPIGOT_RESTART_SCRIPT, true, 0);
    RollbackRestartResult result = RollbackRestart.NOT_IMPLEMENTED.restart(request);

    assertEquals(RollbackRestartResult.Status.NOT_IMPLEMENTED, result.status());
    assertEquals(RestartMode.SPIGOT_RESTART_SCRIPT, result.mode());
    assertEquals(RollbackRestartResult.NOT_IMPLEMENTED_MESSAGE_KEY, result.messageKey());
    assertEquals("NOT_IMPLEMENTED", result.code());
    assertFalse(result.success());
    assertFalse(new RollbackRestart() {}.restart(request).success());
    assertEquals(
        RollbackRestartResult.Status.NOT_IMPLEMENTED,
        new RollbackRestart() {}.restart(request).status());
  }

  @Test
  void rollbackResultIsImmutableAndFailClosed() {
    VerificationResult passed =
        VerificationResult.passed("ready", VerificationCheckKind.SERVER_READY);
    VerificationResult unknown =
        VerificationResult.unknown(
            "ready", VerificationCheckKind.SERVER_READY, "verification.unknown");
    assertEquals(VerificationStatus.PASSED, passed.status());
    assertEquals(VerificationStatus.UNKNOWN, unknown.status());

    RollbackResult result =
        RollbackResult.of(
            "deploy-1",
            RollbackStatus.ROLLBACK_FAILED,
            "rollback.failed",
            "RESTORE_ERROR",
            1,
            0,
            Collections.singletonList("snap-1"),
            Collections.singletonList("failed-1"),
            Collections.singletonList(unknown));
    assertFalse(result.success());
    assertEquals(RollbackStatus.ROLLBACK_FAILED, result.status());
    assertThrows(UnsupportedOperationException.class, () -> result.snapshotIds().add("snap-2"));
    assertThrows(UnsupportedOperationException.class, () -> result.verification().add(passed));
    assertThrows(UnsupportedOperationException.class, () -> result.snapshotIds().set(0, ""));

    RollbackResult unknownResult = RollbackResult.unknown("deploy-1");
    assertEquals(RollbackStatus.UNKNOWN, unknownResult.status());
    assertFalse(unknownResult.success());
    assertFalse(RollbackResult.rollbackFailed("deploy-1", "UNKNOWN").success());
    assertEquals(
        RollbackStatus.SAFE_STATE, RollbackResult.safeState("deploy-1", "UNKNOWN").status());
    assertFalse(RollbackResult.safeState("deploy-1", "UNKNOWN").success());
  }

  @Test
  void rolledBackCannotBeConstructedWithoutVerifiedSnapshotEvidence() {
    VerificationResult passed =
        VerificationResult.passed("ready", VerificationCheckKind.SERVER_READY);
    assertThrows(
        IllegalArgumentException.class,
        () ->
            RollbackResult.of(
                "deploy-1",
                RollbackStatus.ROLLED_BACK,
                "rollback.restored-verified",
                "RESTORED_VERIFIED",
                1,
                0,
                Collections.singletonList("snap-1"),
                Collections.singletonList("failed-1"),
                Collections.emptyList()));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            RollbackResult.of(
                "deploy-1",
                RollbackStatus.ROLLED_BACK,
                "rollback.restored-verified",
                "RESTORED_VERIFIED",
                1,
                0,
                Collections.singletonList("snap-1"),
                Collections.singletonList("failed-1"),
                Collections.singletonList(
                    VerificationResult.unknown(
                        "ready", VerificationCheckKind.SERVER_READY, "verification.unknown"))));
    RollbackResult result =
        RollbackResult.of(
            "deploy-1",
            RollbackStatus.ROLLED_BACK,
            "rollback.restored-verified",
            "RESTORED_VERIFIED",
            1,
            0,
            Collections.singletonList("snap-1"),
            Collections.singletonList("failed-1"),
            Collections.singletonList(passed));
    assertTrue(result.success());
  }
}
