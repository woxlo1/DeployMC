package io.github.woxlo1.deploymc.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.auth.Identity;
import io.github.woxlo1.deploymc.core.deploy.DeploymentBeginRequest;
import io.github.woxlo1.deploymc.core.deploy.DeploymentCoordinator;
import io.github.woxlo1.deploymc.core.deploy.DeploymentOperation;
import io.github.woxlo1.deploymc.core.deploy.DeploymentSource;
import io.github.woxlo1.deploymc.core.rbac.RbacEvaluator;
import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Collections;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Server-free regression tests for the deployment REST boundary. No success on unknowns. */
class DeploymentApiHandlerTest {

  private static final String SHA = "0000000000000000000000000000000000000000000000000000000000000000";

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
    assertTrue(body(response).contains("\"code\":\"RBAC_DENIED\""));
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
    assertTrue(body(response).contains("\"code\":\"NOT_IMPLEMENTED\""));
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
    assertTrue(body(response).contains("\"code\":\"INVALID_TRANSITION\""));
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

  private HttpRequest request(String method, String path, byte[] body) {
    return new HttpRequest(
        "req-1",
        method,
        path,
        "",
        Collections.<String, java.util.List<String>>emptyMap(),
        body,
        new Identity("actor-1", "Actor", "token", false, Collections.<String>emptyList()));
  }

  private static String body(HttpResponse response) {
    return new String(response.body(), StandardCharsets.UTF_8);
  }
}
