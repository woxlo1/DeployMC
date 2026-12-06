package io.github.woxlo1.deploymc.transport;

import io.github.woxlo1.deploymc.core.deploy.DeploymentCoordinator;
import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentRecord;
import io.github.woxlo1.deploymc.core.deploy.DeploymentState;
import io.github.woxlo1.deploymc.core.rbac.RbacEvaluator;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Authenticated minimal deployment REST boundary. No target writes; no unknown success. */
public class DeploymentApiHandler implements HttpHandler {

  public static final String PREFIX = "/api/v1/deployments";
  public static final String PERMISSION_READ = "deployments.read";
  public static final String PERMISSION_CANCEL = "deployments.cancel";
  public static final String PERMISSION_CREATE = "deployments.create";
  public static final String PERMISSION_ROLLBACK = "deployments.rollback";

  private final DeploymentCoordinator coordinator;
  private final RbacEvaluator rbac;
  private final DeploymentEventPublisher events;
  private final io.github.woxlo1.deploymc.core.sandbox.SandboxResolver resolver;
  private final io.github.woxlo1.deploymc.core.rollback.RollbackService rollbackService;
  private final io.github.woxlo1.deploymc.core.rollback.SafeStateService safeStateService;
  private final io.github.woxlo1.deploymc.core.rollback.RollbackRestart rollbackRestart;
  private final io.github.woxlo1.deploymc.core.verification.VerificationEngine verificationEngine;
  private final RollbackPlanSource rollbackPlanSource;

  public DeploymentApiHandler(
      DeploymentCoordinator coordinator,
      RbacEvaluator rbac,
      DeploymentEventPublisher events,
      io.github.woxlo1.deploymc.core.sandbox.SandboxResolver resolver) {
    this(coordinator, rbac, events, resolver, null, null, null, null);
  }

  public DeploymentApiHandler(
      DeploymentCoordinator coordinator,
      RbacEvaluator rbac,
      DeploymentEventPublisher events,
      io.github.woxlo1.deploymc.core.sandbox.SandboxResolver resolver,
      io.github.woxlo1.deploymc.core.rollback.RollbackService rollbackService,
      io.github.woxlo1.deploymc.core.rollback.SafeStateService safeStateService,
      io.github.woxlo1.deploymc.core.rollback.RollbackRestart rollbackRestart,
      io.github.woxlo1.deploymc.core.verification.VerificationEngine verificationEngine) {
    this(
        coordinator,
        rbac,
        events,
        resolver,
        rollbackService,
        safeStateService,
        rollbackRestart,
        verificationEngine,
        null);
  }

  /**
   * Fully wired rollback boundary: builds {@link
   * io.github.woxlo1.deploymc.core.rollback.RollbackService} over a real {@link
   * io.github.woxlo1.deploymc.core.snapshot.SnapshotStore} and a {@link RollbackPlanFactory}. No
   * raw target write crosses this boundary; unbuildable plans and unwired capabilities remain
   * NOT_IMPLEMENTED, never success.
   */
  public DeploymentApiHandler(
      DeploymentCoordinator coordinator,
      RbacEvaluator rbac,
      DeploymentEventPublisher events,
      io.github.woxlo1.deploymc.core.sandbox.SandboxResolver resolver,
      io.github.woxlo1.deploymc.core.snapshot.SnapshotStore snapshots,
      io.github.woxlo1.deploymc.core.rollback.SafeStateService safeStateService,
      io.github.woxlo1.deploymc.core.rollback.RollbackRestart rollbackRestart,
      io.github.woxlo1.deploymc.core.verification.VerificationEngine verificationEngine,
      RollbackPlanSource rollbackPlanSource) {
    this(
        coordinator,
        rbac,
        events,
        resolver,
        snapshots == null
            ? null
            : new io.github.woxlo1.deploymc.core.rollback.RollbackService(
                coordinator, snapshots, resolver),
        safeStateService,
        rollbackRestart,
        verificationEngine,
        rollbackPlanSource);
  }

  public DeploymentApiHandler(
      DeploymentCoordinator coordinator,
      RbacEvaluator rbac,
      DeploymentEventPublisher events,
      io.github.woxlo1.deploymc.core.sandbox.SandboxResolver resolver,
      io.github.woxlo1.deploymc.core.rollback.RollbackService rollbackService,
      io.github.woxlo1.deploymc.core.rollback.SafeStateService safeStateService,
      io.github.woxlo1.deploymc.core.rollback.RollbackRestart rollbackRestart,
      io.github.woxlo1.deploymc.core.verification.VerificationEngine verificationEngine,
      RollbackPlanSource rollbackPlanSource) {
    this.coordinator = Objects.requireNonNull(coordinator, "coordinator");
    this.rbac = Objects.requireNonNull(rbac, "rbac");
    this.events = events;
    this.resolver = Objects.requireNonNull(resolver, "resolver");
    this.rollbackService = rollbackService;
    this.safeStateService = safeStateService;
    this.rollbackPlanSource = rollbackPlanSource;
    this.rollbackRestart = rollbackRestart;
    this.verificationEngine = verificationEngine;
  }

  @Override
  public HttpResponse handle(HttpRequest request) throws Exception {
    String method = request.method().toUpperCase(java.util.Locale.ROOT);
    if (request.context().identity() == null) {
      return problem(request, 401, "UNAUTHENTICATED");
    }
    if (request.path().equals(PREFIX) || request.path().equals(PREFIX + "/")) {
      if ("GET".equals(method)) {
        return list(request);
      }
      if ("POST".equals(method)) {
        return create(request);
      }
      return problem(request, 405, "METHOD_NOT_ALLOWED");
    }
    String id = deploymentId(request.path());
    if (id == null || id.isEmpty()) {
      return problem(request, 400, "INVALID_REQUEST");
    }
    String suffix = request.path().substring((PREFIX + "/" + id).length());
    if (suffix.isEmpty() || suffix.equals("/")) {
      if ("GET".equals(method)) {
        return read(request, id);
      }
      return problem(request, 405, "METHOD_NOT_ALLOWED");
    }
    if (suffix.equals("/cancel") && "POST".equals(method)) {
      return cancel(request, id);
    }
    if (suffix.equals("/rollback") && "POST".equals(method)) {
      return rollback(request, id);
    }
    if (suffix.equals("/safe-state/acknowledge") && "POST".equals(method)) {
      return acknowledgeSafeState(request, id);
    }
    return problem(request, 501, "NOT_IMPLEMENTED");
  }

  private HttpResponse create(HttpRequest request) {
    if (!allowed(request, PERMISSION_CREATE)) {
      return problem(request, 403, "RBAC_DENIED");
    }
    try {
      io.github.woxlo1.deploymc.core.config.YamlValue body =
          RequestJson.parse(request.body(), 1024 * 1024);
      RequestJson.rejectUnknownFields(
          body, "idempotencyKey", "idempotencyFingerprint", "source", "manifest");
      RequestJson.requireFields(body, "idempotencyKey", "idempotencyFingerprint", "manifest");
      String key = RequestJson.requiredString(body, "idempotencyKey", 128);
      String fingerprint = RequestJson.requiredString(body, "idempotencyFingerprint", 64);
      String sourceRaw = RequestJson.optionalString(body, "source", 32);
      io.github.woxlo1.deploymc.core.deploy.DeploymentSource source =
          sourceRaw == null
              ? io.github.woxlo1.deploymc.core.deploy.DeploymentSource.UI
              : io.github.woxlo1.deploymc.core.deploy.DeploymentSource.parse(sourceRaw);
      if (source == null) {
        return problem(request, 400, "INVALID_REQUEST");
      }
      io.github.woxlo1.deploymc.core.config.YamlValue manifest = body.get("manifest");
      if (manifest == null || !manifest.isArray()) {
        return problem(request, 400, "INVALID_REQUEST");
      }
      java.util.List<io.github.woxlo1.deploymc.core.deploy.DeploymentOperation> operations =
          new java.util.ArrayList<io.github.woxlo1.deploymc.core.deploy.DeploymentOperation>();
      for (io.github.woxlo1.deploymc.core.config.YamlValue item : manifest.items()) {
        operations.add(operation(item));
      }
      io.github.woxlo1.deploymc.core.deploy.DeploymentBeginRequest begin =
          io.github.woxlo1.deploymc.core.deploy.DeploymentBeginRequest.builder()
              .idempotencyKey(key)
              .idempotencyFingerprint(fingerprint)
              .requester(request.context().identity().id())
              .source(source)
              .manifest(operations)
              .build();
      io.github.woxlo1.deploymc.core.deploy.DeploymentBeginResult result = coordinator.begin(begin);
      io.github.woxlo1.deploymc.core.deploy.DeploymentRecord record = result.record();
      if (events != null) {
        events.publish(
            new DeploymentEvent(
                record.id(),
                io.github.woxlo1.deploymc.core.deploy.DeploymentState.CREATED.name(),
                record.state().name(),
                "created",
                java.time.Instant.now()));
      }
      return HttpResponse.json(result.reused() ? 200 : 201, record.toJson());
    } catch (RequestProblem invalid) {
      return problem(request, invalid.status(), invalid.code());
    } catch (io.github.woxlo1.deploymc.core.sandbox.SandboxRejectionException invalid) {
      return problem(request, 400, invalid.code().name());
    } catch (io.github.woxlo1.deploymc.core.deploy.DeploymentException failure) {
      return problem(request, 409, failure.code());
    } catch (RuntimeException invalid) {
      return problem(request, 400, "INVALID_REQUEST");
    }
  }

  private io.github.woxlo1.deploymc.core.deploy.DeploymentOperation operation(
      io.github.woxlo1.deploymc.core.config.YamlValue item)
      throws RequestProblem, io.github.woxlo1.deploymc.core.sandbox.SandboxRejectionException {
    RequestJson.requireFields(item, "path", "kind", "artifactId", "expectedSha256", "idempotent");
    RequestJson.rejectUnknownFields(
        item, "path", "kind", "artifactId", "expectedSha256", "idempotent");
    io.github.woxlo1.deploymc.core.sandbox.SandboxPath path =
        resolver.resolve(
            RequestJson.requiredString(item, "path", 4096),
            io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode.WRITE);
    return io.github.woxlo1.deploymc.core.deploy.DeploymentOperation.of(
        path,
        resolver.rootIdentity(),
        RequestJson.requiredString(item, "kind", 64),
        RequestJson.requiredString(item, "artifactId", 256),
        RequestJson.requiredString(item, "expectedSha256", 64),
        RequestJson.optionalBoolean(item, "idempotent", false));
  }

  private HttpResponse list(HttpRequest request) {
    if (!allowed(request, PERMISSION_READ)) {
      return problem(request, 403, "RBAC_DENIED");
    }
    List<String> json = new ArrayList<String>();
    try {
      for (DeploymentRecord record : coordinator.list()) {
        json.add(record.toJson());
      }
    } catch (DeploymentException failure) {
      return problem(request, 500, "UNKNOWN");
    }
    StringBuilder body = new StringBuilder("{\"items\":[");
    for (int index = 0; index < json.size(); index++) {
      if (index > 0) {
        body.append(',');
      }
      body.append(json.get(index));
    }
    return HttpResponse.json(200, body.append("]}").toString());
  }

  private HttpResponse read(HttpRequest request, String id) {
    if (!allowed(request, PERMISSION_READ)) {
      return problem(request, 403, "RBAC_DENIED");
    }
    try {
      DeploymentRecord record = coordinator.read(id);
      if (record == null || record.state() == null) {
        return problem(request, 404, "UNKNOWN");
      }
      return HttpResponse.json(200, record.toJson());
    } catch (DeploymentException failure) {
      return problem(request, 404, "UNKNOWN");
    }
  }

  private HttpResponse cancel(HttpRequest request, String id) {
    if (!allowed(request, PERMISSION_CANCEL)) {
      return problem(request, 403, "RBAC_DENIED");
    }
    try {
      DeploymentRecord current = coordinator.read(id);
      if (current == null
          || current.state() == DeploymentState.SAFE_STATE
          || current.targetWritesOccurred()) {
        return problem(request, 409, "NOT_CANCELLABLE");
      }
      DeploymentRecord next =
          coordinator.transition(
              id, "requester-cancel", request.context().identity().id(), 0L, null);
      if (events != null && next != null) {
        events.publish(
            new DeploymentEvent(
                id,
                current.state().name(),
                next.state().name(),
                "requester-cancel",
                java.time.Instant.now()));
      }
      return HttpResponse.json(200, next.toJson());
    } catch (DeploymentException failure) {
      return problem(request, 409, "NOT_CANCELLABLE");
    }
  }

  private HttpResponse rollback(HttpRequest request, String id) {
    if (!allowed(request, PERMISSION_ROLLBACK)) {
      return problem(request, 403, "RBAC_DENIED");
    }
    try {
      DeploymentRecord current = readCurrent(id);
      if (current == null || current.state() == null) {
        return problem(request, 409, "INVALID_TRANSITION");
      }
      DeploymentState state = current.state();
      // SAFE_STATE is terminal; it requires human safe-state acknowledgment, not rollback.
      if (state == DeploymentState.SAFE_STATE) {
        return problem(request, 409, "INVALID_TRANSITION");
      }
      if (state != DeploymentState.FAILED && state != DeploymentState.ROLLING_BACK) {
        return problem(request, 409, "INVALID_TRANSITION");
      }
      if (!current.targetWritesOccurred()) {
        return problem(request, 409, "INVALID_TRANSITION");
      }
      if (rollbackService == null || rollbackRestart == null || verificationEngine == null) {
        return problem(request, 501, "NOT_IMPLEMENTED");
      }
      io.github.woxlo1.deploymc.core.rollback.RollbackPlan plan = rollbackPlan(current);
      if (plan == null) {
        // No snapshot source is wired to construct a valid RollbackPlan; never claim success.
        return problem(request, 501, "NOT_IMPLEMENTED");
      }
      io.github.woxlo1.deploymc.core.rollback.RollbackResult result =
          rollbackService.rollback(plan, rollbackRestart, verificationEngine, 30L);
      return HttpResponse.json(200, "{\"status\":\"" + escape(result.status().name()) + "\"}");
    } catch (DeploymentException failure) {
      return problem(request, 404, "UNKNOWN");
    } catch (Exception failure) {
      return problem(request, 500, "ROLLBACK_FAILED");
    }
  }

  /**
   * Builds a valid {@link io.github.woxlo1.deploymc.core.rollback.RollbackPlan}. Returns null when
   * no snapshot source is wired to supply pre-deployment snapshot ids; callers fail closed.
   */
  private io.github.woxlo1.deploymc.core.rollback.RollbackPlan rollbackPlan(
      DeploymentRecord current) {
    return rollbackPlanSource == null ? null : rollbackPlanSource.plan(current);
  }

  /** Reads the current persisted record; overridable for tests. */
  protected DeploymentRecord readCurrent(String id) throws DeploymentException {
    return coordinator.read(id);
  }

  private HttpResponse acknowledgeSafeState(HttpRequest request, String id) {
    if (!allowed(request, PERMISSION_ROLLBACK)) {
      return problem(request, 403, "RBAC_DENIED");
    }
    if (safeStateService == null) {
      return problem(request, 501, "NOT_IMPLEMENTED");
    }
    try {
      io.github.woxlo1.deploymc.core.config.YamlValue body =
          RequestJson.parse(request.body(), 65536);
      String reason = RequestJson.optionalString(body, "reason", 256);
      String scope = RequestJson.optionalString(body, "scope", 128);
      String acknowledgmentId = RequestJson.optionalString(body, "acknowledgmentId", 256);
      String evidenceDigest = RequestJson.optionalString(body, "evidenceDigest", 256);
      // evidenceDigest is required; UNKNOWN is never accepted as evidence.
      if (evidenceDigest == null || evidenceDigest.isEmpty() || "UNKNOWN".equals(evidenceDigest)) {
        return problem(request, 400, "request.invalid");
      }
      io.github.woxlo1.deploymc.core.rollback.SafeStateAcknowledgment ack =
          safeStateService.acknowledge(
              request.context(),
              id,
              reason == null ? "safe-state-acknowledged" : reason,
              scope == null ? "deployment" : scope,
              acknowledgmentId == null ? java.util.UUID.randomUUID().toString() : acknowledgmentId,
              evidenceDigest);
      return HttpResponse.json(
          200,
          "{\"acknowledged\":true,\"acknowledgmentId\":\""
              + escape(ack.acknowledgmentId())
              + "\"}");
    } catch (RequestProblem invalid) {
      return problem(request, invalid.status(), invalid.code());
    } catch (io.github.woxlo1.deploymc.core.rollback.SafeStateException failure) {
      return problem(request, 409, "SAFE_STATE");
    } catch (DeploymentException failure) {
      return problem(request, 404, "UNKNOWN");
    }
  }

  private static String escape(String value) {
    StringBuilder result = new StringBuilder();
    for (int index = 0; index < value.length(); index++) {
      char c = value.charAt(index);
      switch (c) {
        case '\\':
          result.append("\\\\");
          break;
        case '"':
          result.append("\\\"");
          break;
        case '\n':
          result.append("\\n");
          break;
        case '\r':
          result.append("\\r");
          break;
        case '\t':
          result.append("\\t");
          break;
        default:
          result.append(c);
          break;
      }
    }
    return result.toString();
  }

  private boolean allowed(HttpRequest request, String permission) {
    return rbac.authorize(request.context().identity(), permission, null).allowed();
  }

  private static String deploymentId(String path) {
    if (!path.startsWith(PREFIX + "/")) {
      return null;
    }
    String rest = path.substring((PREFIX + "/").length());
    int slash = rest.indexOf('/');
    return slash < 0 ? rest : rest.substring(0, slash);
  }

  private static HttpResponse problem(HttpRequest request, int status, String code) {
    return HttpResponse.problem(status, code, code, code, request.id());
  }
}
