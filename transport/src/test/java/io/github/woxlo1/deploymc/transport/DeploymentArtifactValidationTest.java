package io.github.woxlo1.deploymc.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.audit.AuditJson;
import io.github.woxlo1.deploymc.core.auth.Identity;
import io.github.woxlo1.deploymc.core.deploy.DeploymentCoordinator;
import io.github.woxlo1.deploymc.core.rbac.RbacEvaluator;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Server-free regression tests for authenticated deployment artifact validation. */
class DeploymentArtifactValidationTest {

  private static final String PLUGIN_YML =
      "name: DemoPlugin\n"
          + "version: 1.2.3\n"
          + "main: com.example.demo.DemoPlugin\n"
          + "api-version: 1.21\n";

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
  void validJarReturnsAllowReport() throws Exception {
    HttpResponse response =
        handler(RbacTestSupport.permitAll())
            .handle(
                request(
                    "POST",
                    "/api/v1/deployments/validate?filename=demo.jar",
                    "application/octet-stream",
                    jar(PLUGIN_YML)));

    assertEquals(200, response.status());
    String body = body(response);
    assertTrue(body.contains("\"kind\":\"jar\""));
    assertTrue(body.contains("\"verdict\":\"ALLOW\""), body);
    assertTrue(body.contains("\"filename\":\"demo.jar\""));
    assertTrue(body.contains("\"staticOnly\":true"));
    assertTrue(body.contains("\"descriptor\":{\"family\":\"BUKKIT\""));
    assertTrue(body.contains("\"sha256\":\""));
    assertFalse(body.contains("sha256:"));
  }

  @Test
  void invalidJarReturnsReportedRejectNotTransportSuccess() throws Exception {
    HttpResponse response =
        handler(RbacTestSupport.permitAll())
            .handle(
                request(
                    "POST",
                    "/api/v1/deployments/validate?filename=demo.jar",
                    "application/octet-stream",
                    "not a zip".getBytes(StandardCharsets.UTF_8)));

    assertEquals(200, response.status());
    String body = body(response);
    assertTrue(body.contains("\"verdict\":\"REJECT\""), body);
    assertTrue(body.contains("\"findings\":[{"), body);
  }

  @Test
  void validBundleReturnsBundleEvidence() throws Exception {
    HttpResponse response =
        handler(RbacTestSupport.permitAll())
            .handle(
                request(
                    "POST",
                    "/api/v1/deployments/validate?filename=deploymc-bundle.json",
                    "application/octet-stream",
                    bundle()));

    assertEquals(200, response.status());
    String body = body(response);
    assertTrue(body.contains("\"kind\":\"bundle\""), body);
    assertTrue(body.contains("\"verdict\":\"ALLOW\""), body);
    assertTrue(body.contains("\"deploymentId\":\"bundle-1\""), body);
    assertTrue(body.contains("\"operationKinds\":[\"DELETE_FILE\"]"), body);
    assertTrue(body.contains("\"healthCheckCount\":0"), body);
  }

  @Test
  void invalidBundleIsRejected() throws Exception {
    HttpResponse response =
        handler(RbacTestSupport.permitAll())
            .handle(
                request(
                    "POST",
                    "/api/v1/deployments/validate?filename=deploymc-bundle.json",
                    "application/octet-stream",
                    "{\"version\":1}".getBytes(StandardCharsets.UTF_8)));

    assertEquals(422, response.status());
    assertTrue(body(response).contains("\"code\":\"deployments.bundle-invalid\""));
  }

  @Test
  void unsupportedMediaTypeAndUnknownKindFailClosed() throws Exception {
    HttpResponse mediaType =
        handler(RbacTestSupport.permitAll())
            .handle(
                request(
                    "POST",
                    "/api/v1/deployments/validate?filename=demo.jar",
                    "application/json",
                    jar(PLUGIN_YML)));
    assertEquals(415, mediaType.status());

    HttpResponse kind =
        handler(RbacTestSupport.permitAll())
            .handle(
                request(
                    "POST",
                    "/api/v1/deployments/validate?filename=demo.txt",
                    "application/octet-stream",
                    new byte[] {1}));
    assertEquals(400, kind.status());
  }

  @Test
  void missingFilenameIsRejected() throws Exception {
    HttpResponse response =
        handler(RbacTestSupport.permitAll())
            .handle(
                request(
                    "POST",
                    "/api/v1/deployments/validate",
                    "application/octet-stream",
                    jar(PLUGIN_YML)));
    assertEquals(400, response.status());
  }

  @Test
  void rbacDeniedReturns403() throws Exception {
    HttpResponse response =
        handler(RbacTestSupport.denyAll())
            .handle(
                request(
                    "POST",
                    "/api/v1/deployments/validate?filename=demo.jar",
                    "application/octet-stream",
                    jar(PLUGIN_YML)));
    assertEquals(403, response.status());
  }

  private DeploymentApiHandler handler(RbacEvaluator rbac) {
    return new DeploymentApiHandler(coordinator, rbac, null, resolver);
  }

  private static byte[] jar(String descriptor) throws Exception {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    ZipOutputStream zip = new ZipOutputStream(bytes);
    try {
      zip.putNextEntry(new ZipEntry("plugin.yml"));
      zip.write(descriptor.getBytes(StandardCharsets.UTF_8));
      zip.closeEntry();
    } finally {
      zip.close();
    }
    return bytes.toByteArray();
  }

  private static byte[] bundle() {
    List<Map<String, Object>> operations = new ArrayList<Map<String, Object>>();
    Map<String, Object> operation = new LinkedHashMap<String, Object>();
    operation.put("index", Long.valueOf(0L));
    operation.put("kind", "DELETE_FILE");
    operation.put("target", "plugins/old.jar");
    operations.add(operation);

    Map<String, Object> root = new LinkedHashMap<String, Object>();
    root.put("version", Long.valueOf(1L));
    root.put("deploymentId", "bundle-1");
    root.put("createdAt", "2026-01-01T00:00:00Z");
    root.put("operations", operations);
    root.put("healthChecks", Collections.<Map<String, Object>>emptyList());
    return AuditJson.canonical(root).getBytes(StandardCharsets.UTF_8);
  }

  private static HttpRequest request(String method, String path, String contentType, byte[] body) {
    Map<String, List<String>> headers = new LinkedHashMap<String, List<String>>();
    headers.put("content-type", Collections.singletonList(contentType));
    int separator = path.indexOf('?');
    String requestPath = separator < 0 ? path : path.substring(0, separator);
    String query = separator < 0 ? "" : path.substring(separator + 1);
    return new HttpRequest(
        "req-1",
        method,
        requestPath,
        query,
        headers,
        body,
        new Identity("actor-1", "Actor", "token", false, Collections.<String>emptyList()));
  }

  private static String body(HttpResponse response) {
    return new String(response.body(), StandardCharsets.UTF_8);
  }
}
