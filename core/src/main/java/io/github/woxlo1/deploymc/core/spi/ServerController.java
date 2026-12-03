package io.github.woxlo1.deploymc.core.spi;

/** Platform-independent server lifecycle operations that a platform can support. */
public interface ServerController {

  /** Requests a world save on the correct platform thread. */
  void saveAll();

  /**
   * Requests a shutdown. The method must not return until the request has been accepted by the
   * platform, not until the process has exited.
   */
  void shutdown(String reason);

  /** Returns true when an external restart mechanism is known to be configured. */
  boolean restartSupported();

  /**
   * Saves all worlds on the platform-correct scheduler and returns only when completion is known.
   *
   * <p>Default is fail-closed. A platform that cannot prove save-all success must return false.
   */
  default boolean saveAllWithConfirmation() {
    return false;
  }

  /** Returns accepted state. The default is true only when `shutdown` returns without rejection. */
  default boolean shutdownAccepted(String reason) {
    shutdown(reason);
    return true;
  }

  /** Host-configured Spigot restart-script boundary. Unknown/unsupported is false. */
  default boolean invokeSpigotRestartScript(String reason) {
    return false;
  }
}
