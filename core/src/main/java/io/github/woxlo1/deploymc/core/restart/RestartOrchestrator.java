package io.github.woxlo1.deploymc.core.restart;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import java.time.Clock;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Server-free restart decision boundary. Platform restart is delegated to {@link
 * RestartController}; save-all is delegated to {@link SaveAll}. No restart success is reported.
 */
public final class RestartOrchestrator {

  private final RestartController controller;
  private final SaveAll saveAll;
  private final RestartNotifier notifier;
  private final RestartEventSink eventSink;
  private final RestartDeployment deployment;
  private final Clock clock;

  public RestartOrchestrator(
      RestartController controller, SaveAll saveAll, RestartNotifier notifier) {
    this(
        controller,
        saveAll,
        notifier == null ? RestartNotifier.NOOP : notifier,
        RestartEventSink.NOOP,
        null,
        Clock.systemUTC());
  }

  public RestartOrchestrator(
      RestartController controller,
      SaveAll saveAll,
      RestartNotifier notifier,
      RestartEventSink eventSink,
      RestartDeployment deployment) {
    this(
        controller,
        saveAll,
        notifier == null ? RestartNotifier.NOOP : notifier,
        eventSink == null ? RestartEventSink.NOOP : eventSink,
        deployment,
        Clock.systemUTC());
  }

  public RestartOrchestrator(
      RestartController controller,
      SaveAll saveAll,
      RestartNotifier notifier,
      RestartEventSink eventSink,
      RestartDeployment deployment,
      Clock clock) {
    if (controller == null) {
      throw new IllegalArgumentException("controller");
    }
    if (saveAll == null) {
      throw new IllegalArgumentException("saveAll");
    }
    this.controller = controller;
    this.saveAll = saveAll;
    this.notifier = notifier == null ? RestartNotifier.NOOP : notifier;
    this.eventSink = eventSink == null ? RestartEventSink.NOOP : eventSink;
    this.deployment = deployment;
    this.clock = clock == null ? Clock.systemUTC() : clock;
  }

  public RestartResult restart(RestartRequest request) {
    if (request == null) {
      throw new IllegalArgumentException("request");
    }
    long started = clock.millis();
    if (request.mode() == RestartMode.NONE) {
      return result(RestartResult.Status.REFUSED, request, "restart.error.modeNone", started);
    }

    if (request.preChecks().contains(PreRestartCheck.NO_CRITICAL_TASKS)
        && !request.noCriticalTasks()) {
      return rejected(
          request, RestartResult.Status.PRE_CHECK_FAILED, "restart.error.criticalTasks", started);
    }
    if (request.preChecks().contains(PreRestartCheck.MINIMUM_INTERVAL)) {
      long elapsed = started - request.lastRestartEpochMillis();
      long minimumMillis = TimeUnit.SECONDS.toMillis(request.minimumIntervalSeconds());
      if (request.lastRestartEpochMillis() > 0L && elapsed < minimumMillis) {
        return rejected(
            request,
            RestartResult.Status.PRE_CHECK_FAILED,
            "restart.error.minimumInterval",
            started);
      }
    }
    if (request.mode() == RestartMode.SPIGOT_RESTART_SCRIPT && !restartSupported(request.mode())) {
      return rejected(
          request,
          RestartResult.Status.RESTART_REJECTED,
          "restart.error.restartUnsupported",
          started);
    }

    if (!countdown(request)) {
      return rejected(
          request, RestartResult.Status.RESTART_REJECTED, "restart.error.restartRejected", started);
    }

    notifier.notifyPlayers("restart.notification.saveAll", 0);
    publish(RestartEvent.Type.SAVE_ALL_STARTED, request, "restart.notification.saveAll", 0);
    RestartResult save = saveAllWithTimeout(request, started);
    if (save != null) {
      if (save.status() == RestartResult.Status.SAVE_ALL_TIMEOUT) {
        publish(RestartEvent.Type.SAVE_ALL_TIMEOUT, request, save.messageKey(), 0);
      } else {
        publish(RestartEvent.Type.SAVE_ALL_FAILED, request, save.messageKey(), 0);
      }
      return restartRejected(save);
    }
    publish(RestartEvent.Type.SAVE_ALL_SUCCEEDED, request, "restart.notification.saveAll", 0);

    boolean accepted;
    try {
      if (request.mode() == RestartMode.SPIGOT_RESTART_SCRIPT) {
        accepted = controller.invokeSpigotRestartScript(request.reason());
      } else {
        accepted = controller.shutdown(request.reason());
      }
    } catch (RuntimeException failure) {
      accepted = false;
    }
    if (!accepted) {
      return rejected(
          request, RestartResult.Status.RESTART_REJECTED, "restart.error.restartRejected", started);
    }

    if (deployment != null) {
      try {
        deployment.shutdownAccepted();
      } catch (DeploymentException transitionFailure) {
        return result(
            RestartResult.Status.RESTART_REJECTED,
            request,
            "restart.error.restartStateCommit",
            started);
      }
    }

    String notificationKey =
        request.mode() == RestartMode.SPIGOT_RESTART_SCRIPT
            ? "restart.notification.restartScript"
            : "restart.notification.shutdown";
    notifier.notifyPlayers(notificationKey, 0);
    publish(RestartEvent.Type.SHUTDOWN_ACCEPTED, request, notificationKey, 0);
    publish(RestartEvent.Type.RESTARTING, request, "restart.notification.restarting", 0);
    return result(RestartResult.Status.SHUTDOWN_ACCEPTED, request, notificationKey, started);
  }

  private boolean countdown(RestartRequest request) {
    int totalSeconds = request.countdownSeconds();
    ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    CountDownLatch finished = new CountDownLatch(1);
    AtomicBoolean countdownSucceeded = new AtomicBoolean(true);
    try {
      for (int remaining = totalSeconds; remaining >= 1; remaining--) {
        final int seconds = remaining;
        scheduler.schedule(
            new Runnable() {
              @Override
              public void run() {
                try {
                  notifier.notifyPlayers("restart.countdown", seconds);
                  publish(RestartEvent.Type.COUNTDOWN, request, "restart.countdown", seconds);
                } catch (RuntimeException failure) {
                  countdownSucceeded.set(false);
                }
              }
            },
            totalSeconds - remaining,
            TimeUnit.SECONDS);
      }
      scheduler.schedule(
          new Runnable() {
            @Override
            public void run() {
              try {
                notifier.notifyPlayers("restart.countdown.zero", 0);
                publish(RestartEvent.Type.COUNTDOWN_FINISHED, request, "restart.countdown.zero", 0);
              } catch (RuntimeException failure) {
                countdownSucceeded.set(false);
              } finally {
                finished.countDown();
              }
            }
          },
          totalSeconds,
          TimeUnit.SECONDS);
      finished.await();
      return countdownSucceeded.get();
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      return false;
    } catch (RuntimeException failure) {
      return false;
    } finally {
      scheduler.shutdownNow();
    }
  }

  private boolean restartSupported(RestartMode mode) {
    try {
      return controller.restartSupported(mode);
    } catch (RuntimeException failure) {
      return false;
    }
  }

  private RestartResult saveAllWithTimeout(RestartRequest request, long started) {
    ExecutorService executor = Executors.newSingleThreadExecutor();
    try {
      Future<Boolean> future =
          executor.submit(
              new Callable<Boolean>() {
                @Override
                public Boolean call() {
                  return Boolean.valueOf(saveAll.saveAll());
                }
              });
      Boolean saved = future.get(request.saveAllTimeoutSeconds() * 1000L, TimeUnit.MILLISECONDS);
      if (saved == null || !saved.booleanValue()) {
        return result(
            RestartResult.Status.SAVE_ALL_FAILED, request, "restart.error.saveAllFailed", started);
      }
      return null;
    } catch (TimeoutException timeout) {
      return result(
          RestartResult.Status.SAVE_ALL_TIMEOUT, request, "restart.error.saveAllTimeout", started);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      return result(
          RestartResult.Status.SAVE_ALL_FAILED, request, "restart.error.saveAllFailed", started);
    } catch (Exception failure) {
      return result(
          RestartResult.Status.SAVE_ALL_FAILED, request, "restart.error.saveAllFailed", started);
    } finally {
      executor.shutdownNow();
    }
  }

  private RestartResult rejected(
      RestartRequest request, RestartResult.Status status, String key, long started) {
    RestartResult result = result(status, request, key, started);
    return restartRejected(result);
  }

  private RestartResult restartRejected(RestartResult result) {
    notifier.notifyPlayers("restart.notification.rejected", 0);
    RestartMode mode = result.mode();
    eventSink.publish(
        new RestartEvent(
            RestartEvent.Type.RESTART_REJECTED,
            mode,
            result.messageKey(),
            0,
            deployment == null ? null : deployment.deploymentId()));
    if (deployment != null && mode != RestartMode.NONE) {
      try {
        deployment.restartRejected();
      } catch (DeploymentException transitionFailure) {
        // The original restart rejection is preserved; no restart success or state change is
        // claimed.
      }
    }
    return result;
  }

  private void publish(
      RestartEvent.Type type, RestartRequest request, String messageKey, int secondsRemaining) {
    eventSink.publish(
        new RestartEvent(
            type,
            request.mode(),
            messageKey,
            secondsRemaining,
            deployment == null ? null : deployment.deploymentId()));
  }

  private RestartResult result(
      RestartResult.Status status, RestartRequest request, String key, long started) {
    return new RestartResult(status, request.mode(), key, clock.millis() - started);
  }
}
