package io.github.woxlo1.deploymc.platform.bukkit;

import io.github.woxlo1.deploymc.core.audit.AuditStore;
import io.github.woxlo1.deploymc.core.config.ConfigView;
import io.github.woxlo1.deploymc.core.deploy.DeploymentCoordinator;
import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.rbac.RbacEvaluator;
import io.github.woxlo1.deploymc.core.restart.RestartMode;
import io.github.woxlo1.deploymc.core.rollback.RollbackPolicy;
import io.github.woxlo1.deploymc.core.rollback.RollbackRestart;
import io.github.woxlo1.deploymc.core.rollback.SafeStateAcknowledgmentStore;
import io.github.woxlo1.deploymc.core.rollback.SafeStateException;
import io.github.woxlo1.deploymc.core.rollback.SafeStateService;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import io.github.woxlo1.deploymc.core.snapshot.SnapshotStore;
import io.github.woxlo1.deploymc.core.spi.PluginInspector;
import io.github.woxlo1.deploymc.core.verification.VerificationEngine;
import io.github.woxlo1.deploymc.core.verification.VerificationProbes;
import io.github.woxlo1.deploymc.transport.DeploymentApiHandler;
import io.github.woxlo1.deploymc.transport.DeploymentEventPublisher;
import io.github.woxlo1.deploymc.transport.DeploymentWebSocketListener;
import io.github.woxlo1.deploymc.transport.HttpHandler;
import io.github.woxlo1.deploymc.transport.WebSocketSessionSequences;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Collections;
import java.util.Objects;

/**
 * Host-owned deployment services: the REST boundary, the WebSocket `deployments` channel, the
 * persisted coordinator, rollback, safe-state acknowledgment, and the verification engine. All
 * capabilities that are not wired stay fail-closed; no plan is fabricated from missing data.
 */
public final class DeploymentRuntime implements AutoCloseable {

  private final DeploymentCoordinator coordinator;
  private final VerificationEngine verification;
  private final DeploymentWebSocketListener listener;
  private final HttpHandler handler;

  private DeploymentRuntime(
      DeploymentCoordinator coordinator,
      VerificationEngine verification,
      DeploymentWebSocketListener listener,
      HttpHandler handler) {
    this.coordinator = coordinator;
    this.verification = verification;
    this.listener = listener;
    this.handler = handler;
  }

  /**
   * Opens the deployment data directory and builds the authenticated REST and WebSocket services
   * from the same resolver, snapshot store, RBAC evaluator, audit store, and plugin inspector that
   * the host already uses. Rollback restart remains {@link RollbackRestart#NOT_IMPLEMENTED} until
   * an external supervisor contract is verified.
   */
  public static DeploymentRuntime create(
      Path dataRoot,
      ConfigView view,
      RbacEvaluator evaluator,
      AuditStore auditStore,
      SandboxResolver resolver,
      SnapshotStore snapshots,
      PluginInspector inspector,
      WebSocketSessionSequences sequences)
      throws StartupConfigurationException {
    Objects.requireNonNull(dataRoot, "dataRoot");
    Objects.requireNonNull(view, "view");
    Objects.requireNonNull(evaluator, "evaluator");
    Objects.requireNonNull(auditStore, "auditStore");
    Objects.requireNonNull(resolver, "resolver");
    Objects.requireNonNull(snapshots, "snapshots");
    Objects.requireNonNull(sequences, "sequences");

    int maxRollbackAttempts =
        clamp(
            view.getInt("deploy.rollback.max-attempts", RollbackPolicy.DEFAULT_ROLLBACK_ATTEMPTS),
            RollbackPolicy.MAX_ROLLBACK_ATTEMPTS);
    int maxRestartAttempts =
        clamp(
            view.getInt("deploy.rollback.max-attempts", RollbackPolicy.DEFAULT_RESTART_ATTEMPTS),
            RollbackPolicy.MAX_RESTART_ATTEMPTS);
    RestartMode restartMode =
        RestartMode.parse(view.getString("deploy.restart.mode", RestartMode.NONE.wire()));
    if (restartMode == null) {
      throw new StartupConfigurationException(
          MessageKeys.STARTUP_DEPLOYMENTS_FAILED,
          Collections.singletonMap("reason", "deploy.restart.mode"));
    }

    DeploymentCoordinator opened = null;
    VerificationEngine engine = null;
    try {
      opened = DeploymentCoordinator.open(dataRoot, Clock.systemUTC(), maxRollbackAttempts);
      SafeStateService safeState =
          new SafeStateService(
              opened,
              evaluator,
              auditStore,
              new SafeStateAcknowledgmentStore(dataRoot),
              Clock.systemUTC());
      engine = new VerificationEngine(new VerificationProbes(inspector, null, null, null, null));
      DeploymentEventPublisher events = new DeploymentEventPublisher(evaluator, sequences);
      io.github.woxlo1.deploymc.transport.RollbackPlanFactory plans =
          new io.github.woxlo1.deploymc.transport.RollbackPlanFactory(
              resolver,
              restartMode,
              restartMode != RestartMode.NONE,
              maxRollbackAttempts,
              maxRestartAttempts,
              Collections
                  .<io.github.woxlo1.deploymc.core.verification.VerificationCheck>emptyList());
      HttpHandler handler =
          new DeploymentApiHandler(
              opened,
              evaluator,
              events,
              resolver,
              snapshots,
              safeState,
              RollbackRestart.NOT_IMPLEMENTED,
              engine,
              plans);
      return new DeploymentRuntime(
          opened, engine, new DeploymentWebSocketListener(events), handler);
    } catch (DeploymentException | SafeStateException | RuntimeException failure) {
      if (engine != null) {
        engine.close();
      }
      if (opened != null) {
        opened.close();
      }
      throw new StartupConfigurationException(
          MessageKeys.STARTUP_DEPLOYMENTS_FAILED,
          Collections.singletonMap("reason", reason(failure)));
    }
  }

  public HttpHandler handler() {
    return handler;
  }

  public DeploymentWebSocketListener websocketListener() {
    return listener;
  }

  @Override
  public void close() {
    verification.close();
    coordinator.close();
  }

  private static int clamp(int value, int maximum) {
    if (value < 0) {
      return 0;
    }
    return Math.min(value, maximum);
  }

  private static String reason(Exception failure) {
    if (failure instanceof DeploymentException) {
      return ((DeploymentException) failure).code();
    }
    String message = failure.getMessage();
    return message == null || message.isEmpty() ? "deployment-services" : message;
  }
}
