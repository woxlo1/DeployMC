package io.github.woxlo1.deploymc.platform.bukkit;

import io.github.woxlo1.deploymc.core.auth.Identity;
import io.github.woxlo1.deploymc.core.config.ConfigView;
import io.github.woxlo1.deploymc.core.console.CommandConfirmationStore;
import io.github.woxlo1.deploymc.core.console.CommandOutcome;
import io.github.woxlo1.deploymc.core.console.CommandPolicy;
import io.github.woxlo1.deploymc.core.console.CommandRateLimiter;
import io.github.woxlo1.deploymc.core.console.ConsoleCommandService;
import io.github.woxlo1.deploymc.core.console.LogRingBuffer;
import io.github.woxlo1.deploymc.core.log.LogCapture;
import io.github.woxlo1.deploymc.core.rbac.RbacEvaluator;
import io.github.woxlo1.deploymc.core.spi.ConsoleBridge;
import io.github.woxlo1.deploymc.core.spi.LoadedPlugin;
import io.github.woxlo1.deploymc.transport.AuditRecorder;
import io.github.woxlo1.deploymc.transport.ConsoleEventPublisher;
import io.github.woxlo1.deploymc.transport.ConsoleWebSocketListener;
import io.github.woxlo1.deploymc.transport.WebSocketSessionSequences;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Host-owned console channel: server log capture feeds the bounded ring buffer and the
 * authenticated WebSocket console subscriptions. Command execution is bounded by policy, the hard
 * unsafe guard, a per-identity rate limit, and one-time confirmation, and every attempt is audited.
 * Closing detaches the capture from the platform logger so no plugin class stays referenced after
 * disable.
 */
public final class ConsoleRuntime implements AutoCloseable {

  static final String ENABLED = "console.enabled";
  static final String BUFFER_LINES = "console.buffer-lines";
  static final String COMMAND_RATE_LIMIT = "console.command-rate-limit-per-minute";
  static final String COMMAND_ALLOW = "console.command-policy.allow";
  static final String COMMAND_DENY = "console.command-policy.deny";
  static final String COMMAND_CONFIRM = "console.command-policy.confirm";
  static final int MIN_BUFFER_LINES = 100;
  static final int MAX_BUFFER_LINES = 100_000;
  static final int MAX_COMMAND_RATE_LIMIT = 1_000;

  private final LogCapture capture;
  private final ConsoleWebSocketListener listener;

  private ConsoleRuntime(LogCapture capture, ConsoleWebSocketListener listener) {
    this.capture = capture;
    this.listener = listener;
  }

  public static ConsoleRuntime create(
      ConfigView view,
      RbacEvaluator evaluator,
      Supplier<List<LoadedPlugin>> plugins,
      WebSocketSessionSequences sequences) {
    return create(view, evaluator, plugins, sequences, null, null);
  }

  /**
   * Starts capture when the console is enabled; returns null when it is disabled. The supplied
   * sequences are shared with the deployment channel so one connection has one envelope counter.
   */
  public static ConsoleRuntime create(
      ConfigView view,
      RbacEvaluator evaluator,
      Supplier<List<LoadedPlugin>> plugins,
      WebSocketSessionSequences sequences,
      ConsoleBridge console,
      AuditRecorder auditRecorder) {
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
    ConsoleCommandService commands = commandService(view, console, auditRecorder);
    LogCapture capture = LogCaptureFactory.create(plugins);
    capture.attach(publisher);
    return new ConsoleRuntime(
        capture, new ConsoleWebSocketListener(publisher, commands, evaluator));
  }

  public ConsoleWebSocketListener websocketListener() {
    return listener;
  }

  @Override
  public void close() {
    capture.detach();
  }

  private static ConsoleCommandService commandService(
      ConfigView view, ConsoleBridge console, AuditRecorder auditRecorder) {
    if (console == null) {
      return null;
    }
    CommandPolicy policy =
        CommandPolicy.of(
            strings(view, COMMAND_ALLOW),
            strings(view, COMMAND_DENY),
            strings(view, COMMAND_CONFIRM));
    int perMinute =
        clamp(
            view.getInt(COMMAND_RATE_LIMIT, CommandRateLimiter.DEFAULT_PER_MINUTE),
            1,
            MAX_COMMAND_RATE_LIMIT);
    return new ConsoleCommandService(
        policy,
        new CommandRateLimiter(
            perMinute, CommandRateLimiter.DEFAULT_MAX_KEYS, Clock.systemUTC()),
        new CommandConfirmationStore(),
        console::dispatchCommand,
        (identity, command, outcome) -> recordCommand(auditRecorder, identity, command, outcome));
  }

  private static void recordCommand(
      AuditRecorder auditRecorder, Identity identity, String command, CommandOutcome outcome) {
    if (auditRecorder == null) {
      return;
    }
    try {
      auditRecorder.consoleCommand(identity, command, outcome);
    } catch (Exception ignored) {
      // The command outcome is authoritative; a failed audit write is never shown as success.
    }
  }

  private static List<String> strings(ConfigView view, String path) {
    Object raw = view.get(path);
    if (!(raw instanceof List)) {
      return Collections.emptyList();
    }
    List<String> values = new ArrayList<String>();
    for (Object item : (List<?>) raw) {
      if (!(item instanceof String)) {
        return Collections.emptyList();
      }
      values.add((String) item);
    }
    return values;
  }

  private static int clamp(int value, int minimum, int maximum) {
    return Math.max(minimum, Math.min(value, maximum));
  }
}
