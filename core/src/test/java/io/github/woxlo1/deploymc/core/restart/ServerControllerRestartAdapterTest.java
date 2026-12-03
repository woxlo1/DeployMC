package io.github.woxlo1.deploymc.core.restart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.spi.ServerController;
import org.junit.jupiter.api.Test;

class ServerControllerRestartAdapterTest {

  @Test
  void serverControllerAdaptsToRestartControllerAndSaveAll() {
    FakeServer server = new FakeServer();
    ServerControllerRestartAdapter restart = new ServerControllerRestartAdapter(server);
    ServerControllerSaveAll saveAll = new ServerControllerSaveAll(server);

    assertFalse(restart.restartSupported(RestartMode.NONE));
    assertFalse(restart.restartSupported(RestartMode.SPIGOT_RESTART_SCRIPT));
    assertFalse(saveAll.saveAll());

    server.restartSupported = true;
    server.saveAllWithConfirmation = true;
    assertTrue(restart.restartSupported(RestartMode.SPIGOT_RESTART_SCRIPT));
    assertTrue(restart.restartSupported(RestartMode.SHUTDOWN_ONLY));
    assertTrue(restart.shutdown("test"));
    assertEquals("test", server.lastShutdownReason);
    assertTrue(saveAll.saveAll());
    assertEquals(2, server.saveAllConfirmationCalls);
  }

  @Test
  void unknownSaveAllAndRestartCapabilitiesFailClosed() {
    FakeServer server = new FakeServer();
    server.throwOnRestart = true;
    server.throwOnSaveAll = true;
    ServerControllerRestartAdapter restart = new ServerControllerRestartAdapter(server);
    ServerControllerSaveAll saveAll = new ServerControllerSaveAll(server);

    assertFalse(restart.restartSupported(RestartMode.SPIGOT_RESTART_SCRIPT));
    assertFalse(restart.invokeSpigotRestartScript("test"));
    assertFalse(saveAll.saveAll());
  }

  private static final class FakeServer implements ServerController {
    private boolean restartSupported;
    private boolean saveAllWithConfirmation;
    private boolean throwOnRestart;
    private boolean throwOnSaveAll;
    private int saveAllConfirmationCalls;
    private String lastShutdownReason;

    @Override
    public void saveAll() {}

    @Override
    public void shutdown(String reason) {}

    @Override
    public boolean restartSupported() {
      if (throwOnRestart) {
        throw new IllegalStateException("unknown");
      }
      return restartSupported;
    }

    @Override
    public boolean shutdownAccepted(String reason) {
      lastShutdownReason = reason;
      return true;
    }

    @Override
    public boolean saveAllWithConfirmation() {
      saveAllConfirmationCalls++;
      if (throwOnSaveAll) {
        throw new IllegalStateException("unknown");
      }
      return saveAllWithConfirmation;
    }

    @Override
    public boolean invokeSpigotRestartScript(String reason) {
      if (throwOnRestart) {
        throw new IllegalStateException("unknown");
      }
      return restartSupported;
    }
  }
}
