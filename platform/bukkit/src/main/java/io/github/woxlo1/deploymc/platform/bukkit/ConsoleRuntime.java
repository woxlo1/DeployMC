package io.github.woxlo1.deploymc.platform.bukkit;

import io.github.woxlo1.deploymc.core.config.ConfigView;
import io.github.woxlo1.deploymc.core.console.LogRingBuffer;
import io.github.woxlo1.deploymc.core.log.LogCapture;
import io.github.woxlo1.deploymc.core.rbac.RbacEvaluator;
import io.github.woxlo1.deploymc.core.spi.LoadedPlugin;
import io.github.woxlo1.deploymc.transport.ConsoleEventPublisher;
import io.github.woxlo1.deploymc.transport.ConsoleWebSocketListener;
import io.github.woxlo1.deploymc.transport.WebSocketSessionSequences;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Host-owned console channel: server log capture feeds the bounded ring buffer and the
 * authenticated WebSocket console subscriptions. Closing detaches the capture from the platform
 * logger so no plugin class stays referenced after disable.
 */
public final class ConsoleRuntime implements AutoCloseable {

  static final String ENABLED = "console.enabled";
  static final String BUFFER_LINES = "console.buffer-lines";
  static final int MIN_BUFFER_LINES = 100;
  static final int MAX_BUFFER_LINES = 100_000;

  private final LogCapture capture;
  private final ConsoleWebSocketListener listener;

  private ConsoleRuntime(LogCapture capture, ConsoleWebSocketListener listener) {
    this.capture = capture;
    this.listener = listener;
  }

  /**
   * Starts capture when the console is enabled; returns null when it is disabled. The supplied
   * sequences are shared with the deployment channel so one connection has one envelope counter.
   */
  public static ConsoleRuntime create(
      ConfigView view,
      RbacEvaluator evaluator,
      Supplier<List<LoadedPlugin>> plugins,
      WebSocketSessionSequences sequences) {
    Objects.requireNonNull(view, "view");
    Objects.requireNonNull(evaluator, "evaluator");
    Objects.requireNonNull(sequences, "sequences");
    if (!view.getBoolean(ENABLED, true)) {
      return null;
    }
    int bufferLines =
        clamp(
            view.getInt(BUFFER_LINES, LogRingBuffer.DEFAULT_MAX_RECORDS),
            MIN_BUFFER_LINES,
            MAX_BUFFER_LINES);
    LogRingBuffer buffer = new LogRingBuffer(bufferLines, LogRingBuffer.DEFAULT_MAX_BYTES);
    ConsoleEventPublisher publisher = new ConsoleEventPublisher(evaluator, buffer, sequences);
    LogCapture capture = LogCaptureFactory.create(plugins);
    capture.attach(publisher);
    return new ConsoleRuntime(capture, new ConsoleWebSocketListener(publisher));
  }

  public ConsoleWebSocketListener websocketListener() {
    return listener;
  }

  @Override
  public void close() {
    capture.detach();
  }

  private static int clamp(int value, int minimum, int maximum) {
    return Math.max(minimum, Math.min(value, maximum));
  }
}
