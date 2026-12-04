package io.github.woxlo1.deploymc.core.verification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.spi.LoadedPlugin;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class VerificationEngineTest {

  @Test
  void pluginMustBePresentEnabledAndCapabilityAvailable() {
    VerificationCheck check = VerificationCheck.pluginEnabled("plugin", "DeployMC", 1L);
    VerificationRequest request = VerificationRequest.of(Collections.singletonList(check), 2L);

    VerificationSummary missing = engine(VerificationProbes.empty()).verify(request);
    assertEquals(VerificationStatus.NOT_RUN, missing.results().get(0).status());

    VerificationProbes disabled =
        VerificationProbes.empty()
            .withPluginInspector(
                () -> Collections.singletonList(new LoadedPlugin("DeployMC", "1", "Main", false)));
    assertEquals(
        VerificationStatus.FAILED, engine(disabled).verify(request).results().get(0).status());

    VerificationProbes absent =
        VerificationProbes.empty().withPluginInspector(Collections::emptyList);
    assertEquals(
        VerificationStatus.FAILED, engine(absent).verify(request).results().get(0).status());

    VerificationProbes enabled =
        VerificationProbes.empty()
            .withPluginInspector(
                () -> Collections.singletonList(new LoadedPlugin("DeployMC", "1", "Main", true)));
    VerificationSummary passed = engine(enabled).verify(request);
    assertEquals(VerificationStatus.PASSED, passed.results().get(0).status());
    assertTrue(passed.checksPassed());
    assertEquals("verification.checks-passed", passed.messageKey());
  }

  @Test
  void serverReadyUnknownIsNotSuccessAndMissingProbeIsNotRun() {
    VerificationCheck check = VerificationCheck.serverReady("ready", 1L, 0L);
    VerificationRequest request = VerificationRequest.of(Collections.singletonList(check), 2L);
    assertEquals(
        VerificationStatus.NOT_RUN,
        engine(VerificationProbes.empty()).verify(request).results().get(0).status());
    assertEquals(
        VerificationStatus.UNKNOWN,
        engine(VerificationProbes.empty().withServerReadiness(() -> Readiness.UNKNOWN))
            .verify(request)
            .results()
            .get(0)
            .status());
    assertEquals(
        VerificationStatus.FAILED,
        engine(VerificationProbes.empty().withServerReadiness(() -> Readiness.NOT_READY))
            .verify(request)
            .results()
            .get(0)
            .status());
    assertEquals(
        VerificationStatus.PASSED,
        engine(VerificationProbes.empty().withServerReadiness(() -> Readiness.READY))
            .verify(request)
            .results()
            .get(0)
            .status());
  }

  @Test
  void noAttributedExceptionRequiresCompleteKnownWindowAndNoTargetException() {
    VerificationCheck check = VerificationCheck.noAttributedException("enable", "DeployMC", 1L, 0L);
    VerificationRequest request = VerificationRequest.of(Collections.singletonList(check), 2L);
    VerificationProbes complete =
        VerificationProbes.empty()
            .withLogEvidence(
                query ->
                    evidence(
                        Collections.singletonList(LogLine.of("other", LogAttribution.OTHER, true)),
                        true,
                        true,
                        true,
                        true,
                        true));
    assertEquals(
        VerificationStatus.PASSED, engine(complete).verify(request).results().get(0).status());

    VerificationProbes targetException =
        VerificationProbes.empty()
            .withLogEvidence(
                query ->
                    evidence(
                        Collections.singletonList(LogLine.of("boom", LogAttribution.TARGET, true)),
                        true,
                        true,
                        true,
                        true,
                        true));
    assertEquals(
        VerificationStatus.FAILED,
        engine(targetException).verify(request).results().get(0).status());

    VerificationProbes unknown =
        VerificationProbes.empty()
            .withLogEvidence(
                query ->
                    evidence(
                        Collections.singletonList(LogLine.of("?", LogAttribution.UNKNOWN, false)),
                        true,
                        false,
                        true,
                        true,
                        true));
    assertEquals(
        VerificationStatus.NOT_RUN, engine(unknown).verify(request).results().get(0).status());

    VerificationProbes incomplete =
        VerificationProbes.empty()
            .withLogEvidence(
                query -> evidence(Collections.emptyList(), false, true, true, true, true));
    assertEquals(
        VerificationStatus.NOT_RUN, engine(incomplete).verify(request).results().get(0).status());
  }

  @Test
  void customLogRegexRequiresCompleteWindowAndFullNegativeWindow() {
    VerificationRequest appear =
        VerificationRequest.of(
            Collections.singletonList(
                VerificationCheck.logRegexMustAppear("appear", "READY", 1L, 0L)),
            2L);
    VerificationRequest notAppear =
        VerificationRequest.of(
            Collections.singletonList(
                VerificationCheck.logRegexMustNotAppear("not", "ERROR", 1L, 0L)),
            2L);
    VerificationProbes matching =
        VerificationProbes.empty()
            .withLogEvidence(
                query ->
                    evidence(
                        Collections.singletonList(
                            LogLine.of("READY now", LogAttribution.UNATTRIBUTED, false)),
                        true,
                        true,
                        false,
                        false,
                        query.kind() != VerificationCheckKind.LOG_REGEX_MUST_APPEAR));
    assertEquals(
        VerificationStatus.PASSED, engine(matching).verify(appear).results().get(0).status());

    VerificationProbes incompleteNegative =
        VerificationProbes.empty()
            .withLogEvidence(
                query -> evidence(Collections.emptyList(), true, true, false, false, false));
    assertEquals(
        VerificationStatus.NOT_RUN,
        engine(incompleteNegative).verify(notAppear).results().get(0).status());

    VerificationProbes clean =
        VerificationProbes.empty()
            .withLogEvidence(
                query -> evidence(Collections.emptyList(), true, true, false, false, true));
    assertEquals(
        VerificationStatus.PASSED, engine(clean).verify(notAppear).results().get(0).status());
  }

  @Test
  void consoleOutputCannotPassOnDispatchUnknownCorrelationOrTruncation() {
    VerificationCheck check =
        VerificationCheck.consoleCommandOutput(
            "command", "fixture", 1L, 0L, CommandOutputMatch.REGEX, "ok");
    VerificationRequest request = VerificationRequest.of(Collections.singletonList(check), 2L);
    assertEquals(
        VerificationStatus.NOT_RUN,
        engine(VerificationProbes.empty()).verify(request).results().get(0).status());

    VerificationProbes output =
        VerificationProbes.empty()
            .withCommandProbe(
                invocation ->
                    new CommandOutput(
                        true, true, true, true, true, true, false, "prefix ok suffix"));
    assertEquals(
        VerificationStatus.PASSED, engine(output).verify(request).results().get(0).status());

    VerificationProbes noOutputCapability =
        VerificationProbes.empty()
            .withCommandProbe(
                invocation -> new CommandOutput(true, true, true, true, true, false, false, "ok"));
    assertEquals(
        VerificationStatus.NOT_RUN,
        engine(noOutputCapability).verify(request).results().get(0).status());

    VerificationProbes unknownCorrelation =
        VerificationProbes.empty()
            .withCommandProbe(
                invocation -> new CommandOutput(true, true, true, true, false, true, false, "ok"));
    assertEquals(
        VerificationStatus.UNKNOWN,
        engine(unknownCorrelation).verify(request).results().get(0).status());

    VerificationProbes truncated =
        VerificationProbes.empty()
            .withCommandProbe(
                invocation -> new CommandOutput(true, true, true, true, true, true, true, "ok"));
    assertEquals(
        VerificationStatus.FAILED, engine(truncated).verify(request).results().get(0).status());
    assertEquals(
        "verification.output-truncated",
        engine(truncated).verify(request).results().get(0).messageKey());
  }

  @Test
  void httpProbeIsLoopbackOnlyBoundedAndCannotPassOnTruncationOrStatusMismatch() {
    VerificationCheck check =
        VerificationCheck.httpProbe("http", "http://127.0.0.1:8080/health", 1L, 0L, 200, null);
    VerificationRequest request = VerificationRequest.of(Collections.singletonList(check), 2L);
    VerificationProbes ok =
        VerificationProbes.empty()
            .withHttpProbe((url, timeout) -> new HttpProbeResult(200, "ok", false, true));
    assertEquals(VerificationStatus.PASSED, engine(ok).verify(request).results().get(0).status());

    VerificationProbes truncated =
        VerificationProbes.empty()
            .withHttpProbe((url, timeout) -> new HttpProbeResult(200, "ok", true, false));
    assertEquals(
        VerificationStatus.FAILED, engine(truncated).verify(request).results().get(0).status());

    VerificationProbes wrongStatus =
        VerificationProbes.empty()
            .withHttpProbe((url, timeout) -> new HttpProbeResult(503, "no", false, true));
    assertEquals(
        VerificationStatus.FAILED, engine(wrongStatus).verify(request).results().get(0).status());

    assertThrows(
        VerificationException.class,
        () -> VerificationCheck.httpProbe("bad", "http://example.com/", 1L, 0L, 200, null));
    assertThrows(
        VerificationException.class,
        () ->
            VerificationCheck.httpProbe("bad", "http://127.0.0.1@example.com/", 1L, 0L, 200, null));
    assertThrows(
        VerificationException.class,
        () -> VerificationCheck.httpProbe("bad", "https://127.0.0.1/", 1L, 0L, 200, null));
    assertThrows(
        VerificationException.class,
        () ->
            VerificationCheck.httpProbe(
                "bad", "http://127.0.0.1/?access_token=x", 1L, 0L, 200, null));
  }

  @Test
  void notImplementedNotRunUnknownAndClosedKindsFailClosed() {
    VerificationCheck check = VerificationCheck.serverReady("ready", 1L, 0L);
    VerificationRequest request = VerificationRequest.of(Collections.singletonList(check), 1L);
    VerificationProbes unsupported =
        VerificationProbes.empty()
            .withServerReadiness(
                () -> {
                  throw new UnsupportedOperationException();
                });
    assertEquals(
        VerificationStatus.NOT_IMPLEMENTED,
        engine(unsupported).verify(request).results().get(0).status());

    VerificationSummary empty =
        engine(VerificationProbes.empty())
            .verify(VerificationRequest.of(Collections.emptyList(), 1L));
    assertFalse(empty.checksPassed());
    assertEquals(VerificationCheckKind.parse("UNKNOWN"), null);
    assertEquals(
        VerificationCheckKind.PLUGIN_ENABLED, VerificationCheckKind.parse("PLUGIN_ENABLED"));
    assertEquals(7, VerificationCheckKind.values().length);
    assertEquals(6, VerificationStatus.values().length);
    assertFalse(VerificationStatus.NOT_RUN.success());
    assertFalse(VerificationStatus.UNKNOWN.success());
    assertFalse(VerificationStatus.NOT_IMPLEMENTED.success());
  }

  @Test
  void everyCheckIsRequiredAndBoundsAreClosed() {
    List<VerificationCheck> two =
        Arrays.asList(
            VerificationCheck.serverReady("one", 1L, 0L),
            VerificationCheck.serverReady("two", 1L, 0L));
    VerificationProbes ready =
        VerificationProbes.empty().withServerReadiness(() -> Readiness.READY);
    assertEquals(2, engine(ready).verify(VerificationRequest.of(two, 2L)).results().size());
    assertThrows(VerificationException.class, () -> VerificationRequest.of(two, 0L));
    assertThrows(VerificationException.class, () -> VerificationRequest.of(two, 1801L));
    assertThrows(VerificationException.class, () -> VerificationCheck.serverReady("x", 0L, 0L));
    assertThrows(VerificationException.class, () -> VerificationCheck.serverReady("x", 1L, 60001L));
    assertThrows(
        VerificationException.class, () -> VerificationCheck.logRegexMustAppear("x", "(", 1L, 0L));
  }

  private static VerificationEngine engine(VerificationProbes probes) {
    return new VerificationEngine(probes);
  }

  private static LogEvidence evidence(
      List<LogLine> lines,
      boolean complete,
      boolean attributionKnown,
      boolean exceptionAttributionKnown,
      boolean captureCoversEnable,
      boolean observationWindowComplete) {
    return new LogEvidence(
        lines,
        complete,
        attributionKnown,
        exceptionAttributionKnown,
        captureCoversEnable,
        observationWindowComplete);
  }
}
