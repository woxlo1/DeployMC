package io.github.woxlo1.deploymc.transport;

import io.github.woxlo1.deploymc.core.deploy.DeploymentCoordinator;
import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentRecord;
import io.github.woxlo1.deploymc.core.deploy.DeploymentState;
import io.github.woxlo1.deploymc.core.rbac.RbacEvaluator;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Authenticated minimal deployment REST boundary. No target writes; no unknown success. */
public class DeploymentApiHandler implements HttpHandler {

  public static final String PREFIX = "/api/v1/deployments";
  public static final String PERMISSION_READ = "deployments.read";
  public static final String PERMISSION_CANCEL = "deployments.cancel";
  public static final String PERMISSION_CREATE = "deployments.create";
  public static final String PERMISSION_ROLLBACK = "deployments.rollback";

  private static final java.util.regex.Pattern EVENT_REASON =
      java.util.regex.Pattern.compile("^deploy\\.[a-z0-9-]{1,120}$");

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
      return problem(request, 401, "auth.required");
    }
    if (request.path().equals(PREFIX) || request.path().equals(PREFIX + "/")) {
      if ("GET".equals(method)) {
        return list(request);
      }
      if ("POST".equals(method)) {
        return create(request);
      }
      return problem(request, 405, "request.method-not-allowed");
    }
    if (request.path().equals(PREFIX + "/validate")) {
      if ("POST".equals(method)) {
        return validateArtifact(request);
      }
      return problem(request, 405, "request.method-not-allowed");
    }
    String id = deploymentId(request.path());
    if (id == null || id.isEmpty()) {
      return problem(request, 400, "request.invalid");
    }
    String suffix = request.path().substring((PREFIX + "/" + id).length());
    if (suffix.isEmpty() || suffix.equals("/")) {
      if ("GET".equals(method)) {
        return read(request, id);
      }
      return problem(request, 405, "request.method-not-allowed");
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
    return problem(request, 501, "internal.not-implemented");
  }

  private HttpResponse create(HttpRequest request) {
    if (!allowed(request, PERMISSION_CREATE)) {
      return problem(request, 403, "rbac.denied");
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
        return problem(request, 400, "request.invalid");
      }
      io.github.woxlo1.deploymc.core.config.YamlValue manifest = body.get("manifest");
      if (manifest == null || !manifest.isArray()) {
        return problem(request, 400, "request.invalid");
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
      publishTransition(io.github.woxlo1.deploymc.core.deploy.DeploymentState.CREATED, record);
      return HttpResponse.json(result.reused() ? 200 : 201, record.toJson());
    } catch (RequestProblem invalid) {
      return problem(request, invalid.status(), invalid.code());
    } catch (io.github.woxlo1.deploymc.core.sandbox.SandboxRejectionException invalid) {
      return sandboxProblem(request, invalid);
    } catch (io.github.woxlo1.deploymc.core.deploy.DeploymentException failure) {
      return deploymentProblem(request, failure);
    } catch (RuntimeException invalid) {
      return problem(request, 400, "request.invalid");
    }
  }

  private static final int MAX_FILENAME_LENGTH = 256;
  private static final int MAX_QUERY_LENGTH = 8192;

  private HttpResponse validateArtifact(HttpRequest request) {
    if (!allowed(request, PERMISSION_CREATE)) {
      return problem(request, 403, "rbac.denied");
    }
    String contentType = request.header("content-type");
    if (contentType == null
        || !"application/octet-stream"
            .equals(contentType.split(";", 2)[0].trim().toLowerCase(java.util.Locale.ROOT))) {
      return problem(request, 415, "request.unsupported-media-type");
    }
    String filename;
    try {
      filename = requiredQuery(request.query(), "filename", MAX_FILENAME_LENGTH);
    } catch (RequestProblem invalid) {
      return problem(request, invalid.status(), invalid.code());
    }
    String lower = filename.toLowerCase(java.util.Locale.ROOT);
    byte[] body = request.body();
    if (lower.endsWith(".jar")) {
      if (body.length
          > io.github.woxlo1.deploymc.core.jar.JarValidationLimits.defaults().maxBytes()) {
        return problem(request, 413, "request.too-large");
      }
      io.github.woxlo1.deploymc.core.jar.JarValidationReport report =
          new io.github.woxlo1.deploymc.core.jar.JarValidator()
              .validate(
                  body,
                  io.github.woxlo1.deploymc.core.jar.JarValidationContext.builder(
                          io.github.woxlo1.deploymc.core.jar.JarPlatform.PAPER)
                      .build());
      return HttpResponse.json(200, jarValidationJson(filename, report));
    }
    if (lower.endsWith(".json")) {
      if (body.length > io.github.woxlo1.deploymc.core.bundle.BundleLimits.MAX_MANIFEST_BYTES) {
        return problem(request, 413, "request.too-large");
      }
      try {
        io.github.woxlo1.deploymc.core.bundle.BundleManifest manifest =
            io.github.woxlo1.deploymc.core.bundle.BundleManifest.parse(body);
        return HttpResponse.json(200, bundleValidationJson(filename, body, manifest));
      } catch (DeploymentException invalid) {
        return problem(request, 422, "deployments.bundle-invalid");
      }
    }
    return problem(request, 400, "request.invalid");
  }

  private static String jarValidationJson(
      String filename, io.github.woxlo1.deploymc.core.jar.JarValidationReport report) {
    io.github.woxlo1.deploymc.core.jar.JarChecks checks = report.checks();
    StringBuilder json = new StringBuilder();
    json.append("{\"kind\":\"jar\",");
    json.append("\"filename\":\"").append(escape(filename)).append("\",");
    json.append("\"sha256\":\"").append(escape(bareSha256(report.sha256()))).append("\",");
    json.append("\"size\":").append(report.size()).append(',');
    json.append("\"verdict\":\"").append(report.verdict().name()).append("\",");
    json.append("\"staticOnly\":").append(report.staticOnly()).append(',');
    json.append("\"jar\":{");
    json.append("\"checks\":{");
    json.append("\"zip\":").append(checks.zip()).append(',');
    json.append("\"descriptor\":").append(checks.descriptor()).append(',');
    json.append("\"platform\":").append(checks.platform()).append(',');
    json.append("\"apiVersion\":").append(checks.apiVersion()).append(',');
    json.append("\"version\":").append(checks.version()).append(',');
    json.append("\"dependencies\":").append(checks.dependencies()).append(',');
    json.append("\"hash\":").append(checks.hash()).append(',');
    json.append("\"signature\":").append(checks.signature()).append("},");
    json.append("\"descriptor\":");
    io.github.woxlo1.deploymc.core.jar.JarDescriptor descriptor = report.descriptor();
    if (descriptor == null) {
      json.append("null");
    } else {
      json.append('{');
      json.append("\"family\":\"").append(descriptor.family().name()).append("\",");
      json.append("\"entryName\":\"").append(escape(descriptor.entryName())).append("\",");
      json.append("\"name\":\"").append(escape(descriptor.name())).append("\",");
      json.append("\"version\":\"").append(escape(descriptor.version())).append("\",");
      json.append("\"main\":\"").append(escape(descriptor.main())).append("\",");
      json.append("\"apiVersion\":").append(nullable(descriptor.apiVersion())).append(',');
      json.append("\"load\":").append(nullable(descriptor.load())).append(',');
      json.append("\"dependencies\":").append(stringArray(descriptor.dependencies())).append(',');
      json.append("\"softDependencies\":")
          .append(stringArray(descriptor.softDependencies()))
          .append(',');
      json.append("\"loadBefore\":").append(stringArray(descriptor.loadBefore()));
      json.append('}');
    }
    json.append(",\"findings\":[");
    boolean first = true;
    for (io.github.woxlo1.deploymc.core.jar.JarFinding finding : report.findings()) {
      if (!first) {
        json.append(',');
      }
      first = false;
      json.append("{\"severity\":\"")
          .append(finding.severity().name())
          .append("\",\"code\":\"")
          .append(escape(finding.code()))
          .append("\",\"pointer\":\"")
          .append(escape(finding.pointer()))
          .append("\",\"parameters\":")
          .append(stringArray(finding.parameters()))
          .append('}');
    }
    json.append("]}}");
    return json.toString();
  }

  private static String bundleValidationJson(
      String filename, byte[] body, io.github.woxlo1.deploymc.core.bundle.BundleManifest manifest) {
    StringBuilder json = new StringBuilder();
    json.append("{\"kind\":\"bundle\",");
    json.append("\"filename\":\"").append(escape(filename)).append("\",");
    json.append("\"sha256\":\"")
        .append(escape(bareSha256(io.github.woxlo1.deploymc.core.files.FileRevision.of(body))))
        .append("\",");
    json.append("\"size\":").append(body.length).append(',');
    json.append("\"verdict\":\"ALLOW\",");
    json.append("\"staticOnly\":true,");
    json.append("\"bundle\":{");
    json.append("\"version\":").append(manifest.version()).append(',');
    json.append("\"deploymentId\":\"").append(escape(manifest.deploymentId())).append("\",");
    json.append("\"createdAt\":\"").append(escape(manifest.createdAt().toString())).append("\",");
    json.append("\"operationCount\":").append(manifest.operations().size()).append(',');
    json.append("\"operationKinds\":[");
    boolean first = true;
    for (io.github.woxlo1.deploymc.core.bundle.BundleOperation operation : manifest.operations()) {
      if (!first) {
        json.append(',');
      }
      first = false;
      json.append('"').append(operation.kind().name()).append('"');
    }
    json.append("],");
    json.append("\"healthCheckCount\":").append(manifest.healthChecks().size());
    json.append("}}");
    return json.toString();
  }

  private static String bareSha256(String revision) {
    return revision.startsWith("sha256:") ? revision.substring("sha256:".length()) : revision;
  }

  private static String nullable(String value) {
    return value == null ? "null" : "\"" + escape(value) + "\"";
  }

  private static String stringArray(java.util.List<String> values) {
    StringBuilder json = new StringBuilder("[");
    for (int index = 0; index < values.size(); index++) {
      if (index > 0) {
        json.append(',');
      }
      json.append('"').append(escape(values.get(index))).append('"');
    }
    return json.append(']').toString();
  }

  private static String requiredQuery(String raw, String name, int maximum) throws RequestProblem {
    java.util.Map<String, String> values = query(raw);
    String value = values.get(name);
    if (value == null || value.isEmpty() || value.length() > maximum) {
      throw RequestProblem.invalid();
    }
    return value;
  }

  private static java.util.Map<String, String> query(String raw) throws RequestProblem {
    java.util.Map<String, String> values = new java.util.LinkedHashMap<String, String>();
    if (raw == null || raw.isEmpty()) {
      return values;
    }
    if (raw.length() > MAX_QUERY_LENGTH) {
      throw RequestProblem.invalid();
    }
    for (String pair : raw.split("&")) {
      int equals = pair.indexOf('=');
      String key = equals < 0 ? pair : pair.substring(0, equals);
      String value = equals < 0 ? "" : pair.substring(equals + 1);
      if (key.isEmpty() || values.containsKey(key)) {
        throw RequestProblem.invalid();
      }
      values.put(key, value);
    }
    return values;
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
      return problem(request, 403, "rbac.denied");
    }
    int limit;
    int offset = 0;
    try {
      Map<String, String> query = query(request.query());
      limit = intQuery(query, "limit", DEFAULT_LIST_LIMIT, 1, MAX_LIST_LIMIT);
      String cursor = optionalQuery(query, "cursor", MAX_CURSOR_LENGTH);
      if (cursor != null) {
        offset = decodeCursor(cursor, limit);
      }
    } catch (RequestProblem invalid) {
      return problem(request, invalid.status(), invalid.code());
    }
    List<DeploymentRecord> records;
    try {
      records = new ArrayList<DeploymentRecord>(coordinator.list());
    } catch (DeploymentException failure) {
      return deploymentProblem(request, failure);
    }
    Collections.sort(records, NEWEST_FIRST);
    int start = (int) Math.min((long) records.size(), (long) offset);
    int end = (int) Math.min((long) records.size(), (long) offset + (long) limit);
    List<DeploymentRecord> page = records.subList(start, end);
    String nextCursor = end < records.size() ? encodeCursor(limit, end) : null;
    StringBuilder body = new StringBuilder("{\"items\":[");
    for (int index = 0; index < page.size(); index++) {
      if (index > 0) {
        body.append(',');
      }
      body.append(page.get(index).toJson());
    }
    body.append("],\"nextCursor\":");
    body.append(nextCursor == null ? "null" : "\"" + escape(nextCursor) + "\"");
    return HttpResponse.json(200, body.append('}').toString());
  }

  private static final int DEFAULT_LIST_LIMIT = 50;
  private static final int MAX_LIST_LIMIT = 500;
  private static final int MAX_CURSOR_LENGTH = 512;
  private static final String CURSOR_SCOPE = "deployments";

  /** Stable list order: newest created time first, then ascending opaque id. */
  private static final Comparator<DeploymentRecord> NEWEST_FIRST =
      new Comparator<DeploymentRecord>() {
        @Override
        public int compare(DeploymentRecord first, DeploymentRecord second) {
          int byCreated = second.createdAt().compareTo(first.createdAt());
          return byCreated != 0 ? byCreated : first.id().compareTo(second.id());
        }
      };

  private static String optionalQuery(Map<String, String> query, String name, int maximum)
      throws RequestProblem {
    String value = query.get(name);
    if (value != null && value.length() > maximum) {
      throw RequestProblem.invalid();
    }
    return value;
  }

  private static int intQuery(
      Map<String, String> query, String name, int fallback, int minimum, int maximum)
      throws RequestProblem {
    String value = query.get(name);
    if (value == null) {
      return fallback;
    }
    try {
      int number = Integer.parseInt(value);
      if (number < minimum) {
        throw RequestProblem.invalid();
      }
      return Math.min(number, maximum);
    } catch (NumberFormatException invalid) {
      throw RequestProblem.invalid();
    }
  }

  private static String encodeCursor(int limit, int offset) {
    String payload = CURSOR_SCOPE + '\u0000' + limit + '\u0000' + offset;
    byte[] payloadBytes = payload.getBytes(StandardCharsets.UTF_8);
    byte[] encoded = new byte[8 + payloadBytes.length];
    System.arraycopy(digest(payloadBytes), 0, encoded, 0, 8);
    System.arraycopy(payloadBytes, 0, encoded, 8, payloadBytes.length);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(encoded);
  }

  private static int decodeCursor(String cursor, int limit) throws RequestProblem {
    if (cursor.isEmpty() || cursor.length() > MAX_CURSOR_LENGTH) {
      throw RequestProblem.invalidCursor();
    }
    byte[] encoded;
    try {
      encoded = Base64.getUrlDecoder().decode(cursor);
    } catch (IllegalArgumentException invalid) {
      throw RequestProblem.invalidCursor();
    }
    if (encoded.length < 9) {
      throw RequestProblem.invalidCursor();
    }
    byte[] payload = Arrays.copyOfRange(encoded, 8, encoded.length);
    byte[] digest = digest(payload);
    for (int index = 0; index < 8; index++) {
      if (digest[index] != encoded[index]) {
        throw RequestProblem.invalidCursor();
      }
    }
    String[] parts = new String(payload, StandardCharsets.UTF_8).split("\\u0000", -1);
    if (parts.length != 3
        || !parts[0].equals(CURSOR_SCOPE)
        || !parts[1].equals(String.valueOf(limit))) {
      throw RequestProblem.invalidCursor();
    }
    try {
      int offset = Integer.parseInt(parts[2]);
      if (offset < 0) {
        throw RequestProblem.invalidCursor();
      }
      return offset;
    } catch (NumberFormatException invalid) {
      throw RequestProblem.invalidCursor();
    }
  }

  private static byte[] digest(byte[] input) {
    try {
      return Arrays.copyOf(MessageDigest.getInstance("SHA-256").digest(input), 8);
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException(impossible);
    }
  }

  private HttpResponse read(HttpRequest request, String id) {
    if (!allowed(request, PERMISSION_READ)) {
      return problem(request, 403, "rbac.denied");
    }
    try {
      DeploymentRecord record = coordinator.read(id);
      if (record == null || record.state() == null) {
        return problem(request, 404, "deployments.not-found");
      }
      return HttpResponse.json(200, record.toJson());
    } catch (DeploymentException failure) {
      return deploymentProblem(request, failure);
    }
  }

  private HttpResponse cancel(HttpRequest request, String id) {
    if (!allowed(request, PERMISSION_CANCEL)) {
      return problem(request, 403, "rbac.denied");
    }
    try {
      DeploymentRecord current = coordinator.read(id);
      if (current == null || current.state() == null) {
        return problem(request, 404, "deployments.not-found");
      }
      if (current.state() == DeploymentState.SAFE_STATE || current.targetWritesOccurred()) {
        return problem(request, 409, "deployments.invalid-state");
      }
      DeploymentRecord next =
          coordinator.transition(
              id, "requester-cancel", request.context().identity().id(), 0L, null);
      publishTransition(current.state(), next);
      return HttpResponse.json(200, next.toJson());
    } catch (DeploymentException failure) {
      return deploymentProblem(request, failure);
    }
  }

  private HttpResponse rollback(HttpRequest request, String id) {
    if (!allowed(request, PERMISSION_ROLLBACK)) {
      return problem(request, 403, "rbac.denied");
    }
    try {
      DeploymentRecord current = readCurrent(id);
      if (current == null || current.state() == null) {
        return problem(request, 404, "deployments.not-found");
      }
      DeploymentState state = current.state();
      // SAFE_STATE is terminal; it requires human safe-state acknowledgment, not rollback.
      if (state == DeploymentState.SAFE_STATE) {
        return problem(request, 409, "deployments.invalid-state");
      }
      if (state != DeploymentState.FAILED && state != DeploymentState.ROLLING_BACK) {
        return problem(request, 409, "deployments.invalid-state");
      }
      if (!current.targetWritesOccurred()) {
        return problem(request, 409, "deployments.invalid-state");
      }
      if (rollbackService == null || rollbackRestart == null || verificationEngine == null) {
        return problem(request, 501, "internal.not-implemented");
      }
      io.github.woxlo1.deploymc.core.rollback.RollbackPlan plan = rollbackPlan(current);
      if (plan == null) {
        // No snapshot source is wired to construct a valid RollbackPlan; never claim success.
        return problem(request, 501, "internal.not-implemented");
      }
      io.github.woxlo1.deploymc.core.rollback.RollbackResult result =
          rollbackService.rollback(plan, rollbackRestart, verificationEngine, 30L);
      try {
        publishTransition(current.state(), coordinator.read(id));
      } catch (DeploymentException ignored) {
        // The rollback result is authoritative; a failed re-read never becomes a false success.
      }
      return HttpResponse.json(200, "{\"status\":\"" + escape(result.status().name()) + "\"}");
    } catch (DeploymentException failure) {
      return deploymentProblem(request, failure);
    } catch (Exception failure) {
      return problem(request, 500, "deployments.rollback-failed");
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

  /**
   * Publishes one state event using the persisted history reason code. A record without a valid
   * `deploy.*` reason is not broadcast, so no client receives an unsupported message.
   */
  private void publishTransition(DeploymentState from, DeploymentRecord record) {
    if (events == null || record == null || record.state() == null) {
      return;
    }
    java.util.List<java.util.Map<String, Object>> history = record.history();
    if (history == null || history.isEmpty()) {
      return;
    }
    Object reason = history.get(history.size() - 1).get("reasonCode");
    if (!(reason instanceof String) || !EVENT_REASON.matcher((String) reason).matches()) {
      return;
    }
    events.publish(
        new DeploymentEvent(
            record.id(),
            from == null ? "" : from.name(),
            record.state().name(),
            (String) reason,
            java.time.Instant.now()));
  }

  /** Reads the current persisted record; overridable for tests. */
  protected DeploymentRecord readCurrent(String id) throws DeploymentException {
    return coordinator.read(id);
  }

  private HttpResponse acknowledgeSafeState(HttpRequest request, String id) {
    if (!allowed(request, PERMISSION_ROLLBACK)) {
      return problem(request, 403, "rbac.denied");
    }
    if (safeStateService == null) {
      return problem(request, 501, "internal.not-implemented");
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
      return problem(request, 409, "deployments.recovery-blocked");
    } catch (DeploymentException failure) {
      return deploymentProblem(request, failure);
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

  /**
   * Maps a deployment failure code to its catalogued HTTP status. An unrecognized code is never
   * turned into a success or a default 409: it fails closed as {@code server.internal} (500).
   */
  private static HttpResponse deploymentProblem(HttpRequest request, DeploymentException failure) {
    String code = failure == null ? null : failure.code();
    int status = deploymentStatus(code);
    if (status < 0) {
      return problem(request, 500, "server.internal");
    }
    return problem(request, status, code);
  }

  private static int deploymentStatus(String code) {
    if (code == null) {
      return -1;
    }
    switch (code) {
      case "deployments.not-found":
        return 404;
      case "deployments.busy":
      case "deployments.invalid-state":
      case "deployments.idempotency-conflict":
      case "deployments.approval-required":
      case "deployments.verification-failed":
      case "deployments.restart-unsupported":
      case "deployments.hash-mismatch":
      case "deployments.application-unsupported":
      case "deployments.data-folder-protected":
      case "deployments.bundle-conflict":
      case "deployments.bundle-not-atomic":
      case "deployments.recovery-blocked":
        return 409;
      case "deployments.validation-failed":
      case "deployments.artifact-invalid":
      case "deployments.bundle-invalid":
      case "deployments.staging-invalid":
        return 422;
      case "request.invalid":
        return 400;
      case "deployments.record-corrupt":
      case "deployments.rollback-failed":
      case "deployments.rollback-incomplete":
        return 500;
      default:
        return -1;
    }
  }

  private static HttpResponse sandboxProblem(
      HttpRequest request,
      io.github.woxlo1.deploymc.core.sandbox.SandboxRejectionException rejection) {
    if (rejection.code()
        == io.github.woxlo1.deploymc.core.sandbox.SandboxErrorCode.SANDBOX_PROTECTED) {
      return problem(request, 403, "files.protected");
    }
    return problem(request, 400, "files.path-rejected");
  }

  private static HttpResponse problem(HttpRequest request, int status, String code) {
    return HttpResponse.problem(status, code, code, code, request.id());
  }
}
