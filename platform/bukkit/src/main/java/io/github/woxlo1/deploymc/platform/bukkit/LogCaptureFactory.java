package io.github.woxlo1.deploymc.platform.bukkit;

import io.github.woxlo1.deploymc.core.log.LogCapture;
import io.github.woxlo1.deploymc.core.spi.LoadedPlugin;
import java.util.List;
import java.util.function.Supplier;

/**
 * Selects the best available capture without guessing: Log4j 2 when the server provides it,
 * otherwise the {@link java.util.logging} fallback. No capability is advertised from this choice
 * alone; the host still has to attach and detach it.
 */
public final class LogCaptureFactory {

  private LogCaptureFactory() {}

  public static LogCapture create(Supplier<List<LoadedPlugin>> plugins) {
    return create(Log4jLogCapture.DEFAULT_APPENDER_NAME, plugins);
  }

  public static LogCapture create(String appenderName, Supplier<List<LoadedPlugin>> plugins) {
    if (Log4jLogCapture.available()) {
      return new Log4jLogCapture(appenderName, plugins);
    }
    return new JulLogCapture(plugins);
  }

  /** True when structured Log4j 2 capture is possible in this runtime. */
  public static boolean structuredAvailable() {
    return Log4jLogCapture.available();
  }
}
