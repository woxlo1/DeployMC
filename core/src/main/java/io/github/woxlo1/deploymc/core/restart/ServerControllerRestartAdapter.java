package io.github.woxlo1.deploymc.core.restart;

import io.github.woxlo1.deploymc.core.spi.ServerController;

/** Adapts the existing platform `ServerController` SPI to restart semantics. */
public final class ServerControllerRestartAdapter implements RestartController {

  private final ServerController server;

  public ServerControllerRestartAdapter(ServerController server) {
    if (server == null) {
      throw new IllegalArgumentException("server");
    }
    this.server = server;
  }

  @Override
  public boolean restartSupported(RestartMode mode) {
    if (mode == null || mode == RestartMode.NONE) {
      return false;
    }
    try {
      return server.restartSupported();
    } catch (RuntimeException failure) {
      return false;
    }
  }

  @Override
  public boolean shutdown(String reason) {
    if (reason == null || reason.trim().isEmpty()) {
      return false;
    }
    try {
      return server.shutdownAccepted(reason);
    } catch (RuntimeException failure) {
      return false;
    }
  }

  @Override
  public boolean invokeSpigotRestartScript(String reason) {
    if (reason == null || reason.trim().isEmpty()) {
      return false;
    }
    try {
      return server.invokeSpigotRestartScript(reason);
    } catch (RuntimeException failure) {
      return false;
    }
  }
}
