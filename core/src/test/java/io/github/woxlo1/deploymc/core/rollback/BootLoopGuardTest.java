package io.github.woxlo1.deploymc.core.rollback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class BootLoopGuardTest {

  @TempDir Path tempDir;

  private static final Instant NOW = Instant.parse("2026-12-05T00:00:00Z");
  private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

  @Test
  void restartIsBoundedAndPersistedAtomically() throws Exception {
    BootLoopGuard guard = new BootLoopGuard(tempDir, "deploy-1", 1, 100, CLOCK);
    assertTrue(guard.restartAllowed());

    BootLoopState restarted = guard.recordRestart();
    assertEquals(BootLoopStatus.RESTARTING, restarted.state());
    assertEquals(1L, restarted.attempts());
    assertEquals(1L, restarted.restartGeneration());
    assertFalse(guard.restartAllowed());

    BootLoopGuard reopened = new BootLoopGuard(tempDir, "deploy-1", 1, 100, CLOCK);
    assertEquals(1L, reopened.read().attempts());
    assertFalse(reopened.restartAllowed());
  }

  @Test
  void markStableRequiresFullVerificationAndOnlyResetsConsecutiveFailures() throws Exception {
    BootLoopGuard guard = new BootLoopGuard(tempDir, "deploy-1", 2, 100, CLOCK);
    guard.recordRestart();
    guard.recordFailure("NOT_RUN");
    assertEquals(1L, guard.read().consecutiveFailures());

    assertThrows(BootLoopException.class, () -> guard.markStable(false));
    BootLoopState stable = guard.markStable(true);
    assertEquals(BootLoopStatus.STABLE, stable.state());
    assertEquals(0L, stable.consecutiveFailures());
    assertEquals(1L, stable.attempts());
    assertTrue(guard.restartAllowed());
  }

  @Test
  void safeStateCannotBeClearedOrRestarted() throws Exception {
    BootLoopGuard guard = new BootLoopGuard(tempDir, "deploy-1", 2, 100, CLOCK);
    guard.markSafeState("UNKNOWN");
    assertFalse(guard.restartAllowed());
    assertEquals(BootLoopStatus.SAFE_STATE, guard.read().state());
    assertThrows(BootLoopException.class, () -> guard.markStable(true));
    assertEquals(BootLoopStatus.SAFE_STATE, guard.recordRestart().state());
    assertEquals(BootLoopStatus.SAFE_STATE, guard.read().state());
  }

  @Test
  void corruptPersistedStateFailsClosedAsSafeState() throws Exception {
    BootLoopGuard guard = new BootLoopGuard(tempDir, "deploy-1", 2, 100, CLOCK);
    guard.read();
    Path file = tempDir.resolve(".deploymc").resolve("boot-loop").resolve("deploy-1.properties");
    Files.write(file, "state=NOT_A_STATE".getBytes(StandardCharsets.UTF_8));

    BootLoopState state = guard.read();
    assertEquals(BootLoopStatus.SAFE_STATE, state.state());
    assertFalse(guard.restartAllowed());
  }
}
