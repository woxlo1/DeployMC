package io.github.woxlo1.deploymc.core.restart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class RestartOrchestratorTest {

  private final FakeController controller = new FakeController();
  private final List<String> notifications = new ArrayList<String>();
  private final List<RestartEvent> events = new ArrayList<RestartEvent>();
  private int saveAllCalls;

  @Test
  void modeNoneRefusesBeforeSaveAllAndDoesNotRestart() {
    RestartResult result = orchestrator(saved()).restart(request(RestartMode.NONE));

    assertEquals(RestartResult.Status.REFUSED, result.status());
    assertEquals("restart.error.modeNone", result.messageKey());
    assertEquals(0, saveAllCalls);
    assertEquals(0, controller.shutdownCalls);
    assertEquals(0, controller.restartScriptCalls);
    assertTrue(notifications.isEmpty());
    assertFalse(result.shutdownAccepted());
  }

  @Test
  void preChecksRunBeforeCountdownAndSaveAll() {
    Set<PreRestartCheck> checks = new HashSet<PreRestartCheck>();
    checks.add(PreRestartCheck.NO_CRITICAL_TASKS);
    checks.add(PreRestartCheck.MINIMUM_INTERVAL);

    RestartRequest noCriticalTasks =
        new RestartRequest(
            RestartMode.SHUTDOWN_ONLY,
            30,
            10,
            RestartRequest.DEFAULT_MINIMUM_INTERVAL_SECONDS,
            checks,
            false,
            0L,
            "test");
    RestartResult critical = orchestrator(saved()).restart(noCriticalTasks);
    assertEquals(RestartResult.Status.PRE_CHECK_FAILED, critical.status());
    assertEquals("restart.error.criticalTasks", critical.messageKey());
    assertEquals(0, saveAllCalls);

    RestartRequest tooSoon =
        new RestartRequest(
            RestartMode.SHUTDOWN_ONLY,
            30,
            10,
            RestartRequest.DEFAULT_MINIMUM_INTERVAL_SECONDS,
            checks,
            true,
            System.currentTimeMillis(),
            "test");
    RestartResult interval = orchestrator(saved()).restart(tooSoon);
    assertEquals(RestartResult.Status.PRE_CHECK_FAILED, interval.status());
    assertEquals("restart.error.minimumInterval", interval.messageKey());
    assertEquals(0, saveAllCalls);
  }

  @Test
  void minimumIntervalDefaultAndUnknownChecksAreClosed() {
    assertEquals(300, RestartRequest.DEFAULT_MINIMUM_INTERVAL_SECONDS);
    assertEquals(PreRestartCheck.NO_CRITICAL_TASKS, PreRestartCheck.parse("no-critical-tasks"));
    assertEquals(PreRestartCheck.MINIMUM_INTERVAL, PreRestartCheck.parse("minimum-interval"));
    assertEquals(null, PreRestartCheck.parse("unknown-check"));
    assertEquals(RestartMode.NONE, RestartMode.parse("none"));
    assertEquals(RestartMode.SHUTDOWN_ONLY, RestartMode.parse("shutdown-only"));
    assertEquals(RestartMode.SPIGOT_RESTART_SCRIPT, RestartMode.parse("spigot-restart-script"));
    assertEquals(null, RestartMode.parse("hot-reload"));
  }

  @Test
  void saveAllMustSucceedBeforeShutdown() {
    RestartResult success = orchestrator(saved()).restart(request(RestartMode.SHUTDOWN_ONLY));
    assertEquals(RestartResult.Status.SHUTDOWN_ACCEPTED, success.status());
    assertTrue(success.shutdownAccepted());
    assertEquals(1, saveAllCalls);
    assertEquals(1, controller.shutdownCalls);
    assertTrue(events.stream().anyMatch(e -> e.type() == RestartEvent.Type.SAVE_ALL_SUCCEEDED));
    assertTrue(events.stream().anyMatch(e -> e.type() == RestartEvent.Type.SHUTDOWN_ACCEPTED));
    assertTrue(events.stream().anyMatch(e -> e.type() == RestartEvent.Type.RESTARTING));

    int shutdowns = controller.shutdownCalls;
    RestartResult failed =
        orchestrator(
                () -> {
                  saveAllCalls++;
                  return false;
                })
            .restart(request(RestartMode.SHUTDOWN_ONLY));
    assertEquals(RestartResult.Status.SAVE_ALL_FAILED, failed.status());
    assertEquals("restart.error.saveAllFailed", failed.messageKey());
    assertEquals(shutdowns, controller.shutdownCalls);
  }

  @Test
  void saveAllFailureAndTimeoutDoNotShutdown() throws Exception {
    RestartResult failed =
        orchestrator(
                () -> {
                  saveAllCalls++;
                  throw new IllegalStateException("save failed");
                })
            .restart(request(RestartMode.SHUTDOWN_ONLY));
    assertEquals(RestartResult.Status.SAVE_ALL_FAILED, failed.status());
    assertEquals(0, controller.shutdownCalls);

    CountDownLatch blocked = new CountDownLatch(1);
    RestartRequest timeoutRequest =
        new RestartRequest(
            RestartMode.SHUTDOWN_ONLY,
            0,
            1,
            300,
            Collections.<PreRestartCheck>emptySet(),
            true,
            0L,
            "test");
    RestartResult timeout =
        orchestrator(
                () -> {
                  saveAllCalls++;
                  try {
                    blocked.await(10, TimeUnit.SECONDS);
                  } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                  }
                  return true;
                })
            .restart(timeoutRequest);
    assertEquals(RestartResult.Status.SAVE_ALL_TIMEOUT, timeout.status());
    assertEquals("restart.error.saveAllTimeout", timeout.messageKey());
    assertEquals(0, controller.shutdownCalls);
  }

  @Test
  void countdownSecondsAreBoundedAndCountdownIsLocalized() {
    assertEquals(30, RestartRequest.DEFAULT_COUNTDOWN_SECONDS);
    RestartRequest request =
        new RestartRequest(
            RestartMode.SHUTDOWN_ONLY,
            0,
            1,
            300,
            Collections.<PreRestartCheck>emptySet(),
            true,
            0L,
            "test");
    assertEquals(0, request.countdownSeconds());

    orchestrator(saved()).restart(request);
    assertTrue(notifications.stream().anyMatch(n -> n.startsWith("restart.countdown.zero:0")));
    assertEquals(
        "&eServer restart in &c30&e seconds.",
        RestartMessages.format(java.util.Locale.ROOT, "restart.countdown", 30));
    assertEquals(
        "&eサーバーは &c30&e 秒後に再起動します。",
        RestartMessages.format(java.util.Locale.JAPANESE, "restart.countdown", 30));
  }

  @Test
  void shutdownOnlyUsesShutdownAndDoesNotClaimSupervisorRestart() {
    RestartResult result = orchestrator(saved()).restart(request(RestartMode.SHUTDOWN_ONLY));
    assertEquals(1, controller.shutdownCalls);
    assertEquals(0, controller.restartScriptCalls);
    assertTrue(result.messageKey().contains("shutdown"));
    assertFalse(result.messageKey().contains("restarted"));
  }

  @Test
  void spigotRestartScriptRequiresFeatureDetectionAndUsesScriptBoundary() {
    controller.restartSupported = false;
    RestartResult unsupported =
        orchestrator(saved()).restart(request(RestartMode.SPIGOT_RESTART_SCRIPT));
    assertEquals(RestartResult.Status.RESTART_REJECTED, unsupported.status());
    assertEquals("restart.error.restartUnsupported", unsupported.messageKey());
    assertEquals(0, saveAllCalls);
    assertEquals(0, controller.restartScriptCalls);

    controller.restartSupported = true;
    RestartResult accepted =
        orchestrator(saved()).restart(request(RestartMode.SPIGOT_RESTART_SCRIPT));
    assertEquals(RestartResult.Status.SHUTDOWN_ACCEPTED, accepted.status());
    assertEquals(1, controller.restartScriptCalls);
    assertEquals(0, controller.shutdownCalls);
  }

  @Test
  void platformRejectionAndExceptionAreRestartRejectedWithoutShutdownClaim() {
    controller.accept = false;
    RestartResult rejected = orchestrator(saved()).restart(request(RestartMode.SHUTDOWN_ONLY));
    assertEquals(RestartResult.Status.RESTART_REJECTED, rejected.status());
    assertFalse(rejected.shutdownAccepted());
    assertEquals(1, saveAllCalls);

    controller.throwOnShutdown = true;
    RestartResult failed = orchestrator(saved()).restart(request(RestartMode.SHUTDOWN_ONLY));
    assertEquals(RestartResult.Status.RESTART_REJECTED, failed.status());
  }

  private RestartOrchestrator orchestrator(SaveAll saveAll) {
    return new RestartOrchestrator(
        controller,
        () -> {
          saveAllCalls++;
          return saveAll.saveAll();
        },
        (key, seconds) -> notifications.add(key + ":" + seconds),
        events::add,
        null);
  }

  private static SaveAll saved() {
    return () -> true;
  }

  private static RestartRequest request(RestartMode mode) {
    return new RestartRequest(
        mode, 0, 10, 300, Collections.<PreRestartCheck>emptySet(), true, 0L, "test");
  }

  private static final class FakeController implements RestartController {
    private boolean restartSupported = true;
    private boolean accept = true;
    private boolean throwOnShutdown;
    private int shutdownCalls;
    private int restartScriptCalls;

    @Override
    public boolean restartSupported(RestartMode mode) {
      return restartSupported && mode != RestartMode.NONE;
    }

    @Override
    public boolean shutdown(String reason) {
      shutdownCalls++;
      if (throwOnShutdown) {
        throw new IllegalStateException("rejected");
      }
      return accept;
    }

    @Override
    public boolean invokeSpigotRestartScript(String reason) {
      restartScriptCalls++;
      return accept;
    }
  }
}
