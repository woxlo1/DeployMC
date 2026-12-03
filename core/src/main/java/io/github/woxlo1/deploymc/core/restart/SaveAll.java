package io.github.woxlo1.deploymc.core.restart;

/** Platform-correct save-all boundary. Failure/timeout must not shut down. */
public interface SaveAll {
  /** Returns true only when the platform confirms the world save completed. */
  boolean saveAll();
}
