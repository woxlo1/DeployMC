package io.github.woxlo1.deploymc.core.restart;

/** Platform restart boundary. No NMS; unknown capability is not restart support. */
public interface RestartController {
  boolean restartSupported(RestartMode mode);

  /** Returns true only when shutdown/restart request was accepted by the platform. */
  boolean shutdown(String reason);

  /** Host-configured Spigot restart-script boundary. */
  boolean invokeSpigotRestartScript(String reason);
}
