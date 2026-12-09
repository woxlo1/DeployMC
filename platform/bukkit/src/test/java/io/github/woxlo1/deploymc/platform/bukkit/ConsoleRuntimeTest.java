package io.github.woxlo1.deploymc.platform.bukkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.auth.AuthContext;
import io.github.woxlo1.deploymc.core.auth.Identity;
import io.github.woxlo1.deploymc.core.config.ConfigView;
import io.github.woxlo1.deploymc.core.rbac.PathScope;
import io.github.woxlo1.deploymc.core.rbac.RbacEvaluator;
import io.github.woxlo1.deploymc.core.rbac.RbacPolicy;
import io.github.woxlo1.deploymc.core.rbac.RolePolicy;
import io.github.woxlo1.deploymc.transport.WebSocketSession;
import io.github.woxlo1.deploymc.transport.WebSocketSessionSequences;
import java.lang.reflect.Constructor;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LoggerContext;
import org.junit.jupiter.api.Test;

/** Server-free host wiring test: capture feeds the console channel and detaches on close. */
class ConsoleRuntimeTest {

  @Test
  void captureFeedsSubscribedSessionsAndDetachesOnClose() {
    ConsoleRuntime runtime =
        ConsoleRuntime.create(
            view(Boolean.TRUE, Integer.valueOf(500)),
            evaluator(),
            Collections::emptyList,
            new WebSocketSessionSequences());
    assertNotNull(runtime);
    final FakeSession session = new FakeSession();
    runtime
        .websocketListener()
        .onText(
            session,
            "{\"type\":\"subscribe\",\"id\":\"01J00000000000000000000001\",\"channels\":[\"console\"]}");

    LogManager.getLogger("io.github.woxlo1.deploymc.test.console").error("host hello");

    assertEquals(1, session.sent.size());
    assertTrue(session.sent.get(0).contains("\"type\":\"console.line\""));
    assertTrue(session.sent.get(0).contains("host hello"));

    runtime.close();
    LogManager.getLogger("io.github.woxlo1.deploymc.test.console").error("after close");
    assertEquals(1, session.sent.size());
    assertFalse(
        ((LoggerContext) LogManager.getContext(false))
            .getConfiguration()
            .getAppenders()
            .containsKey("DeployMC-LogCapture"));
  }

  @Test
  void disabledConsoleStartsNoCapture() {
    assertNull(
        ConsoleRuntime.create(
            view(Boolean.FALSE, Integer.valueOf(500)),
            evaluator(),
            Collections::emptyList,
            new WebSocketSessionSequences()));
    assertFalse(
        ((LoggerContext) LogManager.getContext(false))
            .getConfiguration()
            .getAppenders()
            .containsKey("DeployMC-LogCapture"));
  }

  private static RbacEvaluator evaluator() {
    RolePolicy role =
        new RolePolicy(
            "console",
            true,
            Collections.<String>emptyList(),
            PathScope.wholeSandbox(Collections.<String>emptyList()));
    Map<String, RolePolicy> roles = new LinkedHashMap<String, RolePolicy>();
    roles.put("console", role);
    return new RbacEvaluator(
        RbacPolicy.of(roles, Collections.<String, List<String>>emptyMap(), "console"), null);
  }

  private static ConfigView view(Boolean enabled, Integer bufferLines) {
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    Map<String, Object> console = new LinkedHashMap<String, Object>();
    console.put("enabled", enabled);
    console.put("buffer-lines", bufferLines);
    values.put("console", console);
    try {
      Constructor<ConfigView> constructor = ConfigView.class.getDeclaredConstructor(Map.class);
      constructor.setAccessible(true);
      return constructor.newInstance(values);
    } catch (ReflectiveOperationException exception) {
      throw new AssertionError("ConfigView test factory is unavailable", exception);
    }
  }

  private static final class FakeSession implements WebSocketSession {
    private final AuthContext context =
        AuthContext.authenticated(
            "req_console_01",
            new Identity(
                "console-owner", "Owner", "session", false, Collections.<String>emptyList()));
    private final List<String> sent = new CopyOnWriteArrayList<String>();

    @Override
    public String id() {
      return "ws-console-host-test";
    }

    @Override
    public String remoteAddress() {
      return "127.0.0.1";
    }

    @Override
    public AuthContext context() {
      return context;
    }

    @Override
    public boolean sendText(String text) {
      sent.add(text);
      return true;
    }

    @Override
    public void close() {}
  }
}
