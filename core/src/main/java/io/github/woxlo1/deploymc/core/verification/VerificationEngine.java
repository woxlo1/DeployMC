package io.github.woxlo1.deploymc.core.verification;

import io.github.woxlo1.deploymc.core.spi.LoadedPlugin;
import io.github.woxlo1.deploymc.core.spi.PluginInspector;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;

/** Bounded, server-free WP-5.6 verification engine. No rollback or target-file writes. */
public final class VerificationEngine implements AutoCloseable {
  private final VerificationProbes probes;

  public VerificationEngine(VerificationProbes probes) {
    this.probes = Objects.requireNonNull(probes, "probes");
  }

  /** Runs every check sequentially with a total absolute deadline and per-check deadline. */
  public synchronized VerificationSummary verify(final VerificationRequest request) {
    return verify(request, TimeUnit.SECONDS.toNanos(request.timeoutSeconds()));
  }

  /** Runs with an explicit remaining total timeout; used by persisted `VERIFYING` recovery. */
  public synchronized VerificationSummary verify(
      final VerificationRequest request, long totalTimeoutNanos) {
    Objects.requireNonNull(request, "request");
    final long startNanos = System.nanoTime();
    final long totalNanos = Math.max(0L, totalTimeoutNanos);
    final long totalDeadline = startNanos + totalNanos;
    List<VerificationResult> results = new ArrayList<VerificationResult>();
    ExecutorService executor = Executors.newSingleThreadExecutor(new VerificationThreadFactory());
    try {
      for (VerificationCheck check : request.checks()) {
        long remainingNanos = Math.max(0L, totalDeadline - System.nanoTime());
        if (remainingNanos <= 0L) {
          results.add(
              VerificationResult.timeout(check.name(), check.kind(), "verification.timeout"));
          continue;
        }
        long perCheckNanos =
            Math.min(remainingNanos, TimeUnit.SECONDS.toNanos(check.timeoutSeconds()));
        long graceNanos = TimeUnit.MILLISECONDS.toNanos(check.gracePeriodMillis());
        long operationNanos = Math.min(remainingNanos, perCheckNanos + graceNanos);
        Future<VerificationResult> future = null;
        try {
          future =
              executor.submit(
                  new CheckCallable(check, probes, perCheckNanos, operationNanos, totalDeadline));
          VerificationResult result = future.get(operationNanos, TimeUnit.NANOSECONDS);
          if (System.nanoTime() - startNanos > totalNanos) {
            results.add(
                VerificationResult.timeout(check.name(), check.kind(), timeoutMessage(check)));
          } else {
            results.add(result);
          }
        } catch (TimeoutException timeout) {
          cancel(future);
          results.add(
              VerificationResult.timeout(check.name(), check.kind(), timeoutMessage(check)));
        } catch (InterruptedException interrupted) {
          cancel(future);
          Thread.currentThread().interrupt();
          results.add(
              VerificationResult.notRun(check.name(), check.kind(), "verification.not-run"));
        } catch (ExecutionException failure) {
          cancel(future);
          results.add(mapFailure(check, failure.getCause()));
        } catch (RuntimeException runtime) {
          cancel(future);
          results.add(mapFailure(check, runtime));
        }
      }
    } finally {
      executor.shutdownNow();
    }
    return new VerificationSummary(results);
  }

  private static VerificationResult mapFailure(VerificationCheck check, Throwable cause) {
    if (cause == null) {
      return VerificationResult.unknown(check.name(), check.kind(), "verification.unknown");
    }
    if (cause instanceof UnsupportedOperationException) {
      return VerificationResult.notImplemented(check.name(), check.kind());
    }
    if (cause instanceof InterruptedException) {
      Thread.currentThread().interrupt();
      return VerificationResult.notRun(check.name(), check.kind(), "verification.not-run");
    }
    if (cause instanceof VerificationException) {
      VerificationException verification = (VerificationException) cause;
      if ("verification.output-truncated".equals(verification.messageKey())) {
        return VerificationResult.failed(
            check.name(), check.kind(), "verification.output-truncated");
      }
      if ("verification.http-unsafe-url".equals(verification.messageKey())) {
        return VerificationResult.failed(
            check.name(), check.kind(), "verification.http-unsafe-url");
      }
    }
    if (cause instanceof java.net.SocketTimeoutException) {
      return VerificationResult.timeout(check.name(), check.kind(), timeoutMessage(check));
    }
    if (cause instanceof java.io.IOException) {
      return VerificationResult.failed(
          check.name(), check.kind(), httpOrUnknown(check, "verification.http-failed"));
    }
    return VerificationResult.unknown(check.name(), check.kind(), "verification.unknown");
  }

  private static String httpOrUnknown(VerificationCheck check, String httpMessage) {
    return check.kind() == VerificationCheckKind.HTTP_PROBE ? httpMessage : "verification.unknown";
  }

  private static String timeoutMessage(VerificationCheck check) {
    return check.kind() == VerificationCheckKind.HTTP_PROBE
        ? "verification.http-timeout"
        : "verification.timeout";
  }

  private static void cancel(Future<?> future) {
    if (future != null) {
      future.cancel(true);
    }
  }

  @Override
  public void close() {
    // No persistent executor or subscription is retained.
  }

  private static final class CheckCallable implements Callable<VerificationResult> {
    private final VerificationCheck check;
    private final VerificationProbes probes;
    private final long perCheckNanos;
    private final long operationNanos;
    private final long totalDeadline;

    CheckCallable(
        VerificationCheck check,
        VerificationProbes probes,
        long perCheckNanos,
        long operationNanos,
        long totalDeadline) {
      this.check = check;
      this.probes = probes;
      this.perCheckNanos = perCheckNanos;
      this.operationNanos = operationNanos;
      this.totalDeadline = totalDeadline;
    }

    @Override
    public VerificationResult call() throws Exception {
      switch (check.kind()) {
        case PLUGIN_ENABLED:
          return pluginEnabled();
        case SERVER_READY:
          return serverReady();
        case NO_ATTRIBUTED_EXCEPTION:
          return logCheck();
        case LOG_REGEX_MUST_APPEAR:
          return logCheck();
        case LOG_REGEX_MUST_NOT_APPEAR:
          return logCheck();
        case CONSOLE_COMMAND_OUTPUT:
          return consoleCommand();
        case HTTP_PROBE:
          return httpProbe();
        default:
          return VerificationResult.notImplemented(check.name(), check.kind());
      }
    }

    private VerificationResult pluginEnabled() {
      PluginInspector inspector = probes.pluginInspector();
      if (inspector == null) {
        return notRun("verification.not-run");
      }
      List<LoadedPlugin> plugins;
      try {
        plugins = inspector.loadedPlugins();
      } catch (UnsupportedOperationException unsupported) {
        throw unsupported;
      }
      if (plugins == null) {
        return VerificationResult.unknown(check.name(), check.kind(), "verification.unknown");
      }
      for (LoadedPlugin plugin : plugins) {
        if (plugin != null && check.targetPlugin().equals(plugin.name())) {
          return plugin.isEnabled() ? passed() : failed("verification.plugin-disabled");
        }
      }
      return failed("verification.plugin-not-found");
    }

    private VerificationResult serverReady() throws Exception {
      ServerReadinessProbe readiness = probes.serverReadiness();
      if (readiness == null) {
        return notRun("verification.not-run");
      }
      Readiness state = readiness.readiness();
      if (state == null) {
        return VerificationResult.unknown(check.name(), check.kind(), "verification.unknown");
      }
      if (state == Readiness.READY) {
        return passed();
      }
      if (state == Readiness.UNKNOWN) {
        return VerificationResult.unknown(
            check.name(), check.kind(), "verification.server-not-ready");
      }
      return failed("verification.server-not-ready");
    }

    private VerificationResult logCheck() throws Exception {
      LogEvidenceProvider provider = probes.logEvidence();
      if (provider == null) {
        return notRun("verification.log-capture-unavailable");
      }
      LogQuery query =
          new LogQuery(
              check.kind(),
              check.targetPlugin(),
              check.regex(),
              TimeUnit.NANOSECONDS.toMillis(perCheckNanos),
              check.gracePeriodMillis(),
              Math.min(totalDeadline, System.nanoTime() + operationNanos));
      LogEvidence evidence = provider.logEvidence(query);
      if (evidence == null) {
        return notRun("verification.log-capture-unavailable");
      }
      if (!evidence.complete()) {
        return notRun("verification.log-capture-unavailable");
      }
      if (!evidence.attributionKnown() || hasUnknownAttribution(evidence)) {
        return notRun("verification.log-attribution-unknown");
      }
      Pattern pattern =
          check.kind() == VerificationCheckKind.NO_ATTRIBUTED_EXCEPTION ? null : check.pattern();
      if (check.kind() == VerificationCheckKind.NO_ATTRIBUTED_EXCEPTION) {
        return noAttributedException(evidence);
      }
      boolean matched = false;
      for (LogLine line : evidence.lines()) {
        if (pattern != null && pattern.matcher(line.message()).find()) {
          matched = true;
          break;
        }
      }
      if (check.kind() == VerificationCheckKind.LOG_REGEX_MUST_APPEAR) {
        return matched ? passed() : failed("verification.regex-not-found");
      }
      if (!evidence.observationWindowComplete()) {
        return notRun("verification.log-capture-unavailable");
      }
      return matched ? failed("verification.regex-appeared") : passed();
    }

    private static boolean hasUnknownAttribution(LogEvidence evidence) {
      for (LogLine line : evidence.lines()) {
        if (line.attribution() == LogAttribution.UNKNOWN) {
          return true;
        }
      }
      return false;
    }

    private VerificationResult noAttributedException(LogEvidence evidence) {
      if (!evidence.attributionKnown()
          || !evidence.exceptionAttributionKnown()
          || !evidence.captureCoversEnable()
          || !evidence.observationWindowComplete()) {
        return notRun("verification.log-attribution-unknown");
      }
      for (LogLine line : evidence.lines()) {
        if (line.attribution() == LogAttribution.UNKNOWN || !line.exceptionKnown()) {
          return notRun("verification.log-attribution-unknown");
        }
        if (line.exception() && line.attribution() == LogAttribution.TARGET) {
          return failed("verification.attributed-exception");
        }
      }
      return passed();
    }

    private VerificationResult consoleCommand() throws Exception {
      CommandProbe probe = probes.commandProbe();
      if (probe == null) {
        return notRun("verification.command-unavailable");
      }
      long timeoutMillis = TimeUnit.NANOSECONDS.toMillis(perCheckNanos);
      CommandOutput output = probe.run(new CommandInvocation(check.command(), timeoutMillis));
      if (output == null) {
        return VerificationResult.unknown(check.name(), check.kind(), "verification.unknown");
      }
      if (!output.outputSupported()) {
        return notRun("verification.command-unavailable");
      }
      if (!output.completionKnown()
          || !output.successKnown()
          || !output.outputComplete()
          || !output.correlationKnown()) {
        return VerificationResult.unknown(check.name(), check.kind(), "verification.unknown");
      }
      if (output.truncated()) {
        return failed("verification.output-truncated");
      }
      if (!output.success()) {
        return failed("verification.command-failed");
      }
      boolean outputMatches =
          check.commandOutputMatch() == CommandOutputMatch.EXACT
              ? check.expectedOutput().equals(output.output())
              : Pattern.compile(check.expectedOutput()).matcher(output.output()).find();
      return outputMatches ? passed() : failed("verification.output-mismatch");
    }

    private VerificationResult httpProbe() throws Exception {
      HttpProbe probe = probes.httpProbe();
      if (probe == null) {
        return notRun("verification.not-run");
      }
      // Core re-validates URL safety before invoking even a host-supplied probe.
      LocalHttpProbe.requireSafeUrl(check.httpUrl());
      long timeoutMillis = TimeUnit.NANOSECONDS.toMillis(perCheckNanos);
      HttpProbeResult result = probe.probe(check.httpUrl(), timeoutMillis);
      if (result == null) {
        return VerificationResult.unknown(check.name(), check.kind(), "verification.unknown");
      }
      if (result.status() != check.expectedHttpStatus()) {
        return failed("verification.http-failed");
      }
      if (!result.responseComplete() || result.truncated()) {
        return failed("verification.output-truncated");
      }
      if (check.httpBodyRegex() != null
          && !Pattern.compile(check.httpBodyRegex()).matcher(result.body()).find()) {
        return failed("verification.http-failed");
      }
      return passed();
    }

    private VerificationResult passed() {
      return VerificationResult.passed(check.name(), check.kind());
    }

    private VerificationResult failed(String messageKey) {
      return VerificationResult.failed(check.name(), check.kind(), messageKey);
    }

    private VerificationResult notRun(String messageKey) {
      return VerificationResult.notRun(check.name(), check.kind(), messageKey);
    }
  }

  private static final class VerificationThreadFactory implements ThreadFactory {
    @Override
    public Thread newThread(Runnable runnable) {
      Thread thread = new Thread(runnable, "deploymc-verification");
      thread.setDaemon(true);
      return thread;
    }
  }
}
