package io.github.woxlo1.deploymc.core.log;

/**
 * Platform log capture that can be attached and detached exactly once per lifecycle. Detaching must
 * remove every handler or appender so no platform logger keeps a reference to the plugin.
 */
public interface LogCapture extends AutoCloseable {

  void attach(LogSink sink);

  boolean isAttached();

  void detach();

  @Override
  default void close() {
    detach();
  }
}
