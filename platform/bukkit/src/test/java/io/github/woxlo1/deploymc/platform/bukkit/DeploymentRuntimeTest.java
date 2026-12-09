package io.github.woxlo1.deploymc.platform.bukkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.audit.AuditConfig;
import io.github.woxlo1.deploymc.core.audit.AuditStore;
import io.github.woxlo1.deploymc.core.auth.Identity;
import io.github.woxlo1.deploymc.core.config.ConfigManager;
import io.github.woxlo1.deploymc.core.config.ConfigView;
import io.github.woxlo1.deploymc.core.config.DefaultConfigWriter;
import io.github.woxlo1.deploymc.core.rbac.PathScope;
import io.github.woxlo1.deploymc.core.rbac.RbacEvaluator;
import io.github.woxlo1.deploymc.core.rbac.RbacPolicy;
import io.github.woxlo1.deploymc.core.rbac.RolePolicy;
import io.github.woxlo1.deploymc.transport.DeploymentApiHandler;
import io.github.woxlo1.deploymc.transport.HttpRequest;
import io.github.woxlo1.deploymc.transport.HttpResponse;
import io.github.woxlo1.deploymc.transport.WebSocketSessionSequences;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Server-free coverage for the host-wired deployment services and their data lock. */
class DeploymentRuntimeTest {

  private static final Identity OWNER =
      new Identity("owner", "owner", "session", false, Collections.<String>emptyList());
  private static final Identity STRANGER =
      new Identity("stranger", "stranger", "session", false, Collections.<String>emptyList());

  @TempDir Path pluginsDirectory;

  @Test
  void routesTheDeploymentApiAndReleasesTheDataLock() throws Exception {
    ConfigView view = loadConfig();
    Path dataRoot = pluginsDirectory.resolve("deploymc-data");
    Files.createDirectories(dataRoot);

    try (AuditStore audit = openAudit(dataRoot);
        FileApiRuntime files =
            FileApiRuntime.create(view, pluginsDirectory, Locale.ENGLISH, 2 << 20);
        DeploymentRuntime first =
            DeploymentRuntime.create(
                dataRoot,
                view,
                evaluator(),
                audit,
                files.sandboxResolver(),
                files.snapshotStore(),
                null,
                new WebSocketSessionSequences())) {
      HttpResponse allowed =
          first.handler().handle(request("GET", DeploymentApiHandler.PREFIX, OWNER));
      assertEquals(200, allowed.status());
      assertTrue(body(allowed).contains("\"items\":[]"));
      assertEquals(
          403,
          first.handler().handle(request("GET", DeploymentApiHandler.PREFIX, STRANGER)).status());
    }

    // The data lock must be released so a restarted host can reopen the same directory.
    try (AuditStore audit = openAudit(dataRoot);
        FileApiRuntime files =
            FileApiRuntime.create(view, pluginsDirectory, Locale.ENGLISH, 2 << 20);
        DeploymentRuntime second =
            DeploymentRuntime.create(
                dataRoot,
                view,
                evaluator(),
                audit,
                files.sandboxResolver(),
                files.snapshotStore(),
                null,
                new WebSocketSessionSequences())) {
      assertEquals(
          200,
          second.handler().handle(request("GET", DeploymentApiHandler.PREFIX, OWNER)).status());
    }
  }

  @Test
  void refusesAnUnknownRestartMode() throws Exception {
    Map<String, Object> deploy = new LinkedHashMap<String, Object>();
    deploy.put("rollback", Collections.singletonMap("max-attempts", Integer.valueOf(2)));
    deploy.put("restart", Collections.singletonMap("mode", "not-a-mode"));
    ConfigView view = viewOf("deploy", deploy);
    Path dataRoot = pluginsDirectory.resolve("deploymc-data");
    Files.createDirectories(dataRoot);

    try (AuditStore audit = openAudit(dataRoot);
        FileApiRuntime files =
            FileApiRuntime.create(loadConfig(), pluginsDirectory, Locale.ENGLISH, 2 << 20)) {
      StartupConfigurationException failure =
          assertThrows(
              StartupConfigurationException.class,
              () ->
                  DeploymentRuntime.create(
                      dataRoot,
                      view,
                      evaluator(),
                      audit,
                      files.sandboxResolver(),
                      files.snapshotStore(),
                      null,
                      new WebSocketSessionSequences()));
      assertEquals(MessageKeys.STARTUP_DEPLOYMENTS_FAILED, failure.messageKey());
      assertEquals("deploy.restart.mode", failure.values().get("reason"));
    }
  }

  @Test
  void exposesTheWiredHandlerAndListener() throws Exception {
    ConfigView view = loadConfig();
    Path dataRoot = pluginsDirectory.resolve("deploymc-data");
    Files.createDirectories(dataRoot);

    try (AuditStore audit = openAudit(dataRoot);
        FileApiRuntime files =
            FileApiRuntime.create(view, pluginsDirectory, Locale.ENGLISH, 2 << 20);
        DeploymentRuntime runtime =
            DeploymentRuntime.create(
                dataRoot,
                view,
                evaluator(),
                audit,
                files.sandboxResolver(),
                files.snapshotStore(),
                null,
                new WebSocketSessionSequences())) {
      assertNotNull(runtime.websocketListener());
      assertNotNull(runtime.handler());
    }
  }

  private AuditStore openAudit(Path dataRoot) throws Exception {
    AuditConfig auditConfig =
        AuditConfig.of("audit", 1024L * 1024L * 1024L, 365, AuditConfig.FsyncPolicy.RECORD, 1);
    return AuditStore.open(dataRoot, auditConfig, Clock.systemUTC());
  }

  private static RbacEvaluator evaluator() {
    Map<String, RolePolicy> roles = new LinkedHashMap<String, RolePolicy>();
    roles.put(
        "deployer",
        new RolePolicy(
            "deployer",
            false,
            Arrays.asList(
                DeploymentApiHandler.PERMISSION_READ,
                DeploymentApiHandler.PERMISSION_CREATE,
                DeploymentApiHandler.PERMISSION_CANCEL,
                DeploymentApiHandler.PERMISSION_ROLLBACK),
            PathScope.wholeSandbox(Collections.<String>emptyList())));
    Map<String, List<String>> users = new LinkedHashMap<String, List<String>>();
    users.put("owner", Collections.singletonList("deployer"));
    final RbacPolicy policy = RbacPolicy.of(roles, users, "none");
    return new RbacEvaluator(() -> policy, null);
  }

  private ConfigView loadConfig(String[]... replacements) throws Exception {
    String template = DefaultConfigWriter.template();
    for (String[] replacement : replacements) {
      assertTrue(template.contains(replacement[0]));
      template = template.replace(replacement[0], replacement[1]);
    }
    Path configFile = pluginsDirectory.resolve("config.yml");
    Files.write(configFile, template.getBytes(StandardCharsets.UTF_8));
    return new ConfigManager(configFile).load();
  }

  private static ConfigView viewOf(String path, Object value) {
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    values.put(path, value);
    try {
      java.lang.reflect.Constructor<ConfigView> constructor =
          ConfigView.class.getDeclaredConstructor(Map.class);
      constructor.setAccessible(true);
      return constructor.newInstance(values);
    } catch (ReflectiveOperationException exception) {
      throw new AssertionError("ConfigView test factory is unavailable", exception);
    }
  }

  private static HttpRequest request(String method, String path, Identity identity) {
    return new HttpRequest(
        "req-deployments",
        method,
        path,
        "",
        Collections.<String, List<String>>emptyMap(),
        new byte[0],
        identity);
  }

  private static String body(HttpResponse response) {
    return new String(response.body(), StandardCharsets.UTF_8);
  }
}
