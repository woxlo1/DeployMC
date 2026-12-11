package io.github.woxlo1.deploymc.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.auth.Identity;
import io.github.woxlo1.deploymc.core.deploy.DeploymentBeginRequest;
import io.github.woxlo1.deploymc.core.deploy.DeploymentCoordinator;
import io.github.woxlo1.deploymc.core.deploy.DeploymentOperation;
import io.github.woxlo1.deploymc.core.deploy.DeploymentRecord;
import io.github.woxlo1.deploymc.core.deploy.DeploymentSource;
import io.github.woxlo1.deploymc.core.rbac.RbacEvaluator;
import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Server-free regression tests for the deployment REST boundary. No success on unknowns. */
class DeploymentApiHandlerTest {

  private static final String SHA =
      "0000000000000000000000000000000000000000000000000000000000000000";

  @TempDir Path root;

  private DeploymentCoordinator coordinator;
  private SandboxResolver resolver;

  @BeforeEach
  void setUp() throws Exception {
    resolver = new SandboxResolver(root);
    coordinator = DeploymentCoordinator.open(root.resolve("deployments"));
  }

  @AfterEach
  void tearDown() {
    if (coordinator != null) {
      coordinator.close();
    }
  }

  @Test
  void rbacDeniedReturns403() throws Exception {
    DeploymentApiHandler handler = handler(RbacTestSupport.denyAll());
    HttpResponse response =
        handler.handle(
            request("POST", DeploymentApiHandler.PREFIX + "/whatever/rollback", new byte[0]));
    assertEquals(403, response.status());
    assertTrue(body(response).contains("\"code\":\"rbac.denied\""));
  }

  @Test
  void notImplementedReturns501NeverSuccess() throws Exception {
    DeploymentApiHandler handler = handler(RbacTestSupport.permitAll());
    // safeStateService is not wired; NOT_IMPLEMENTED is not success.
    HttpResponse response =
        handler.handle(
            request(
                "POST",
                DeploymentApiHandler.PREFIX + "/whatever/safe-state/acknowledge",
                new byte[0]));
    assertEquals(501, response.status());
    assertTrue(body(response).contains("\"code\":\"internal.not-implemented\""));
  }

  @Test
  void invalidTransitionReturns409() throws Exception {
    DeploymentApiHandler handler = handler(RbacTestSupport.permitAll());
    String id = begin(handler);
    // A CREATED deployment cannot roll back; only FAILED/ROLLING_BACK can.
    HttpResponse response =
        handler.handle(
            request("POST", DeploymentApiHandler.PREFIX + "/" + id + "/rollback", new byte[0]));
    assertEquals(409, response.status());
    assertTrue(body(response).contains("\"code\":\"deployments.invalid-state\""));
  }

  @Test
  void cancelOfUnknownDeploymentReturns404NotFound() throws Exception {
    DeploymentApiHandler handler = handler(RbacTestSupport.permitAll());

    HttpResponse response =
        handler.handle(
            request(
                "POST",
                DeploymentApiHandler.PREFIX + "/dep-00000000000000000000000000000000/cancel",
                new byte[0]));

    assertEquals(404, response.status());
    assertTrue(body(response).contains("\"code\":\"deployments.not-found\""), body(response));
  }

  @Test
  void createMapsIdempotencyConflictTo409() throws Exception {
    DeploymentApiHandler handler = handler(RbacTestSupport.permitAll());
    begin(handler);
    String differentFingerprint =
        "1111111111111111111111111111111111111111111111111111111111111111";
    String json =
        "{\"idempotencyKey\":\"key-1\",\"idempotencyFingerprint\":\""
            + differentFingerprint
            + "\",\"manifest\":[{\"path\":\"plugins/example.jar\",\"kind\":\"jar\","
            + "\"artifactId\":\"example\",\"expectedSha256\":\""
            + SHA
            + "\",\"idempotent\":true}]}";

    HttpResponse response =
        handler.handle(
            request("POST", DeploymentApiHandler.PREFIX, json.getBytes(StandardCharsets.UTF_8)));

    assertEquals(409, response.status());
    assertTrue(
        body(response).contains("\"code\":\"deployments.idempotency-conflict\""), body(response));
  }

  @Test
  void createWithMalformedBodyReturns400RequestInvalid() throws Exception {
    DeploymentApiHandler handler = handler(RbacTestSupport.permitAll());

    HttpResponse response =
        handler.handle(
            request(
                "POST",
                DeploymentApiHandler.PREFIX,
                "{\"idempotencyKey\":\"only-a-key\"}".getBytes(StandardCharsets.UTF_8)));

    assertEquals(400, response.status());
    assertTrue(body(response).contains("\"code\":\"request.invalid\""), body(response));
  }

  @Test
  void listOrdersNewestFirstAndUsesTheDefaultPage() throws Exception {
    DeploymentApiHandler handler = handler(RbacTestSupport.permitAll());
    String oldest = persist("dep-00000000000000000000000000000001", 100L);
    String middle = persist("dep-00000000000000000000000000000002", 200L);
    String newest = persist("dep-00000000000000000000000000000003", 300L);

    HttpResponse response =
        handler.handle(request("GET", DeploymentApiHandler.PREFIX, new byte[0]));

    assertEquals(200, response.status());
    String body = body(response);
    assertTrue(body.indexOf(newest) < body.indexOf(middle), body);
    assertTrue(body.indexOf(middle) < body.indexOf(oldest), body);
    assertEquals(3, itemCount(body));
    assertTrue(body.endsWith("\"nextCursor\":null}"), body);
  }

  @Test
  void listCursorRoundTripsWithoutDuplicates() throws Exception {
    DeploymentApiHandler handler = handler(RbacTestSupport.permitAll());
    Set<String> expected = new HashSet<String>();
    expected.add(persist("dep-00000000000000000000000000000011", 100L));
    expected.add(persist("dep-00000000000000000000000000000012", 200L));
    expected.add(persist("dep-00000000000000000000000000000013", 300L));

    HttpResponse firstPage =
        handler.handle(request("GET", DeploymentApiHandler.PREFIX, "limit=2", new byte[0]));
    assertEquals(200, firstPage.status());
    String cursor = nextCursor(firstPage);
    assertNotNull(cursor, body(firstPage));

    HttpResponse secondPage =
        handler.handle(
            request(
                "GET", DeploymentApiHandler.PREFIX, "cursor=" + cursor + "&limit=2", new byte[0]));
    assertEquals(200, secondPage.status());
    assertNull(nextCursor(secondPage), body(secondPage));

    Set<String> seen = new HashSet<String>();
    seen.addAll(itemIds(firstPage));
    seen.addAll(itemIds(secondPage));
    assertEquals(expected, seen);
  }

  @Test
  void listRejectsMalformedCursor() throws Exception {
    DeploymentApiHandler handler = handler(RbacTestSupport.permitAll());
    persist("dep-00000000000000000000000000000021", 100L);

    HttpResponse response =
        handler.handle(
            request("GET", DeploymentApiHandler.PREFIX, "cursor=not-a-valid-cursor", new byte[0]));

    assertEquals(400, response.status());
    assertTrue(body(response).contains("\"code\":\"request.invalid-cursor\""), body(response));
  }

  @Test
  void listRejectsCursorFromADifferentLimit() throws Exception {
    DeploymentApiHandler handler = handler(RbacTestSupport.permitAll());
    persist("dep-00000000000000000000000000000031", 100L);
    persist("dep-00000000000000000000000000000032", 200L);
    HttpResponse firstPage =
        handler.handle(request("GET", DeploymentApiHandler.PREFIX, "limit=1", new byte[0]));
    String cursor = nextCursor(firstPage);
    assertNotNull(cursor, body(firstPage));

    HttpResponse response =
        handler.handle(
            request(
                "GET", DeploymentApiHandler.PREFIX, "cursor=" + cursor + "&limit=2", new byte[0]));

    assertEquals(400, response.status());
    assertTrue(body(response).contains("\"code\":\"request.invalid-cursor\""), body(response));
  }

  @Test
  void listRejectsNonPositiveLimit() throws Exception {
    DeploymentApiHandler handler = handler(RbacTestSupport.permitAll());

    HttpResponse response =
        handler.handle(request("GET", DeploymentApiHandler.PREFIX, "limit=0", new byte[0]));

    assertEquals(400, response.status());
    assertTrue(body(response).contains("\"code\":\"request.invalid\""), body(response));
  }

  @Test
  void listClampsLimitAboveTheMaximum() throws Exception {
    DeploymentApiHandler handler = handler(RbacTestSupport.permitAll());
    persist("dep-00000000000000000000000000000041", 100L);
    persist("dep-00000000000000000000000000000042", 200L);

    HttpResponse response =
        handler.handle(request("GET", DeploymentApiHandler.PREFIX, "limit=10000", new byte[0]));

    assertEquals(200, response.status());
    assertEquals(2, itemCount(body(response)));
    assertTrue(body(response).endsWith("\"nextCursor\":null}"), body(response));
  }

  private String persist(String id, long epochSeconds) throws Exception {
    DeploymentOperation operation =
        DeploymentOperation.of(
            resolver.resolve("plugins/example.jar", SandboxAccessMode.WRITE),
            resolver.rootIdentity(),
            "jar",
            "example",
            SHA,
            true);
    DeploymentRecord record =
        DeploymentRecord.create(
            id,
            "key-" + id,
            SHA,
            "owner",
            DeploymentSource.UI,
            Instant.ofEpochSecond(epochSeconds),
            Collections.singletonList(operation));
    Files.write(
        root.resolve("deployments").resolve("transactions").resolve(id + ".json"),
        record.toJsonBytes());
    return id;
  }

  private static int itemCount(String body) {
    return body.split("\"schemaVersion\":", -1).length - 1;
  }

  private static Set<String> itemIds(HttpResponse response) {
    Set<String> ids = new HashSet<String>();
    Matcher matcher = Pattern.compile("\"id\":\"(dep-[0-9a-f]{32})\"").matcher(body(response));
    while (matcher.find()) {
      ids.add(matcher.group(1));
    }
    return ids;
  }

  private static String nextCursor(HttpResponse response) {
    Matcher matcher = Pattern.compile("\"nextCursor\":\"([^\"]+)\"").matcher(body(response));
    return matcher.find() ? matcher.group(1) : null;
  }

  private DeploymentApiHandler handler(RbacEvaluator rbac) {
    return new DeploymentApiHandler(coordinator, rbac, null, resolver);
  }

  private String begin(DeploymentApiHandler handler) throws Exception {
    DeploymentOperation operation =
        DeploymentOperation.of(
            resolver.resolve("plugins/example.jar", SandboxAccessMode.WRITE),
            resolver.rootIdentity(),
            "jar",
            "example",
            SHA,
            true);
    DeploymentBeginRequest request =
        DeploymentBeginRequest.builder()
            .idempotencyKey("key-1")
            .idempotencyFingerprint(SHA)
            .requester("owner")
            .source(DeploymentSource.UI)
            .manifest(Collections.singletonList(operation))
            .build();
    // create via coordinator directly; we only need a persisted CREATED record.
    io.github.woxlo1.deploymc.core.deploy.DeploymentBeginResult result = coordinator.begin(request);
    return result.record().id();
  }

  @Test
  void postCreateSuccessReturns201() throws Exception {
    DeploymentApiHandler handler = handler(RbacTestSupport.permitAll());
    String json =
        "{\"idempotencyKey\":\"key-create\",\"idempotencyFingerprint\":\""
            + SHA
            + "\",\"source\":\"ui\",\"manifest\":[{"
            + "\"path\":\"plugins/example.jar\",\"kind\":\"jar\",\"artifactId\":\"example\","
            + "\"expectedSha256\":\""
            + SHA
            + "\",\"idempotent\":true}]}";
    HttpResponse response =
        handler.handle(
            request("POST", DeploymentApiHandler.PREFIX, json.getBytes(StandardCharsets.UTF_8)));
    assertEquals(201, response.status());
    assertTrue(body(response).contains("\"state\":\"CREATED\""));
  }

  @Test
  void postRollbackWithStubbedServicesReturnsNon501() throws Exception {
    io.github.woxlo1.deploymc.core.deploy.DeploymentRecord created = beginCreated();
    java.util.Map<String, Object> values =
        new java.util.LinkedHashMap<String, Object>(created.values());
    values.put("state", "FAILED");
    values.put("targetWritesOccurred", Boolean.TRUE);
    final io.github.woxlo1.deploymc.core.deploy.DeploymentRecord failed =
        io.github.woxlo1.deploymc.core.deploy.DeploymentRecord.fromValidatedRecord(values);

    io.github.woxlo1.deploymc.core.snapshot.SnapshotStore snaps =
        io.github.woxlo1.deploymc.core.snapshot.SnapshotStore.open(root.resolve("snaps"), resolver);
    io.github.woxlo1.deploymc.core.rollback.RollbackService stubRollback =
        new io.github.woxlo1.deploymc.core.rollback.RollbackService(coordinator, snaps, resolver) {
          @Override
          public io.github.woxlo1.deploymc.core.rollback.RollbackResult rollback(
              io.github.woxlo1.deploymc.core.rollback.RollbackPlan plan,
              io.github.woxlo1.deploymc.core.rollback.RollbackRestart restart,
              io.github.woxlo1.deploymc.core.verification.VerificationEngine verificationEngine,
              long verificationTimeoutSeconds) {
            return io.github.woxlo1.deploymc.core.rollback.RollbackResult.of(
                plan.deploymentId(),
                io.github.woxlo1.deploymc.core.rollback.RollbackStatus.ROLLED_BACK,
                "rollback.restored",
                "ROLLED_BACK",
                1,
                0,
                java.util.Collections.singletonList("snap-1"),
                java.util.Collections.singletonList("failed-1"),
                java.util.Collections.singletonList(
                    io.github.woxlo1.deploymc.core.verification.VerificationResult.passed(
                        "x",
                        io.github.woxlo1.deploymc.core.verification.VerificationCheckKind
                            .PLUGIN_ENABLED)));
          }
        };
    io.github.woxlo1.deploymc.core.rollback.RollbackRestart stubRestart =
        new io.github.woxlo1.deploymc.core.rollback.RollbackRestart() {
          @Override
          public io.github.woxlo1.deploymc.core.rollback.RollbackRestartResult restart(
              io.github.woxlo1.deploymc.core.rollback.RollbackRequest request) {
            return null;
          }
        };
    io.github.woxlo1.deploymc.core.verification.VerificationEngine stubVerification =
        new io.github.woxlo1.deploymc.core.verification.VerificationEngine(
            io.github.woxlo1.deploymc.core.verification.VerificationProbes.empty()) {};

    io.github.woxlo1.deploymc.core.sandbox.SandboxPath target =
        resolver.resolve("plugins/example.jar", SandboxAccessMode.WRITE);
    io.github.woxlo1.deploymc.core.rollback.RollbackOperation op =
        io.github.woxlo1.deploymc.core.rollback.RollbackOperation.of(
            target, 0, "snap-1", io.github.woxlo1.deploymc.core.snapshot.SnapshotKind.FILE, 0);
    final io.github.woxlo1.deploymc.core.rollback.RollbackPlan plan =
        new io.github.woxlo1.deploymc.core.rollback.RollbackPlan(
            failed.id(),
            io.github.woxlo1.deploymc.core.deploy.DeploymentState.FAILED,
            io.github.woxlo1.deploymc.core.restart.RestartMode.NONE,
            false,
            java.util.Collections.singletonList(op),
            java.util.Collections.singletonList("snap-1"),
            java.util.Collections.singletonList("failed-1"),
            java.util.Collections
                .<io.github.woxlo1.deploymc.core.verification.VerificationCheck>emptyList(),
            2,
            2,
            0,
            0,
            io.github.woxlo1.deploymc.core.rollback.RollbackProgress.empty());

    DeploymentApiHandler handler =
        new DeploymentApiHandler(
            coordinator,
            RbacTestSupport.permitAll(),
            null,
            resolver,
            stubRollback,
            null,
            stubRestart,
            stubVerification,
            record -> plan) {
          @Override
          protected io.github.woxlo1.deploymc.core.deploy.DeploymentRecord readCurrent(String id) {
            return failed;
          }
        };

    HttpResponse response =
        handler.handle(
            request(
                "POST",
                DeploymentApiHandler.PREFIX + "/" + failed.id() + "/rollback",
                new byte[0]));
    assertEquals(200, response.status());
    assertTrue(body(response).contains("ROLLED_BACK"));
    assertTrue(response.status() != 501);
  }

  private io.github.woxlo1.deploymc.core.deploy.DeploymentRecord beginCreated() throws Exception {
    DeploymentOperation operation =
        DeploymentOperation.of(
            resolver.resolve("plugins/example.jar", SandboxAccessMode.WRITE),
            resolver.rootIdentity(),
            "jar",
            "example",
            SHA,
            true);
    DeploymentBeginRequest request =
        DeploymentBeginRequest.builder()
            .idempotencyKey("key-1")
            .idempotencyFingerprint(SHA)
            .requester("owner")
            .source(DeploymentSource.UI)
            .manifest(java.util.Collections.singletonList(operation))
            .build();
    return coordinator.begin(request).record();
  }

  private HttpRequest request(String method, String path, byte[] body) {
    return request(method, path, "", body);
  }

  private HttpRequest request(String method, String path, String query, byte[] body) {
    return new HttpRequest(
        "req-1",
        method,
        path,
        query,
        Collections.<String, java.util.List<String>>emptyMap(),
        body,
        new Identity("actor-1", "Actor", "token", false, Collections.<String>emptyList()));
  }

  private static String body(HttpResponse response) {
    return new String(response.body(), StandardCharsets.UTF_8);
  }
}
