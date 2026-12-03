package io.github.woxlo1.deploymc.core.restart;

import io.github.woxlo1.deploymc.core.spi.ServerController;

/** Uses the platform `ServerController` save-all boundary. Fails closed without confirmation. */
public final class ServerControllerSaveAll implements SaveAll {

  private final ServerController server;

  public ServerControllerSaveAll(ServerController server) {
    if (server == null) {
      throw new IllegalArgumentException("server");
    }
    this.server = server;
  }

  @Override
  public boolean saveAll() {
    try {
      return server.saveAllWithConfirmation();
    } catch (RuntimeException failure) {
      return false;
    }
  }
}
