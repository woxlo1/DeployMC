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
public final class DeploymentApiHandler implements HttpHandler {

  public static final String PREFIX = "/api/v1/deployments";
  public static final String PERMISSION_READ = "deployments.read";
  public static final String PERMISSION_CANCEL = "deployments.cancel";

  private final DeploymentCoordinator coordinator;
  private final RbacEvaluator rbac;
  private final DeploymentEventPublisher events;

  public DeploymentApiHandler(
      DeploymentCoordinator coordinator, RbacEvaluator rbac, DeploymentEventPublisher events) {
    this.coordinator = Objects.requireNonNull(coordinator, "coordinator");
    this.rbac = Objects.requireNonNull(rbac, "rbac");
    this.events = events;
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
        return problem(request, 501, "NOT_IMPLEMENTED");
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
      return problem(request, 501, "NOT_IMPLEMENTED");
    }
    return problem(request, 501, "NOT_IMPLEMENTED");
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
