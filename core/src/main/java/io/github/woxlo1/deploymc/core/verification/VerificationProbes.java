package io.github.woxlo1.deploymc.core.verification;

import io.github.woxlo1.deploymc.core.spi.PluginInspector;

/** Host-supplied, server-free capability boundaries. Null means missing capability. */
public final class VerificationProbes {
  private final PluginInspector pluginInspector;
  private final ServerReadinessProbe serverReadiness;
  private final LogEvidenceProvider logEvidence;
  private final CommandProbe commandProbe;
  private final HttpProbe httpProbe;

  public VerificationProbes(
      PluginInspector pluginInspector,
      ServerReadinessProbe serverReadiness,
      LogEvidenceProvider logEvidence,
      CommandProbe commandProbe,
      HttpProbe httpProbe) {
    this.pluginInspector = pluginInspector;
    this.serverReadiness = serverReadiness;
    this.logEvidence = logEvidence;
    this.commandProbe = commandProbe;
    this.httpProbe = httpProbe;
  }

  public static VerificationProbes empty() {
    return new VerificationProbes(null, null, null, null, null);
  }

  public PluginInspector pluginInspector() {
    return pluginInspector;
  }

  public ServerReadinessProbe serverReadiness() {
    return serverReadiness;
  }

  public LogEvidenceProvider logEvidence() {
    return logEvidence;
  }

  public CommandProbe commandProbe() {
    return commandProbe;
  }

  public HttpProbe httpProbe() {
    return httpProbe;
  }

  public VerificationProbes withPluginInspector(PluginInspector value) {
    return new VerificationProbes(value, serverReadiness, logEvidence, commandProbe, httpProbe);
  }

  public VerificationProbes withServerReadiness(ServerReadinessProbe value) {
    return new VerificationProbes(pluginInspector, value, logEvidence, commandProbe, httpProbe);
  }

  public VerificationProbes withLogEvidence(LogEvidenceProvider value) {
    return new VerificationProbes(pluginInspector, serverReadiness, value, commandProbe, httpProbe);
  }

  public VerificationProbes withCommandProbe(CommandProbe value) {
    return new VerificationProbes(pluginInspector, serverReadiness, logEvidence, value, httpProbe);
  }

  public VerificationProbes withHttpProbe(HttpProbe value) {
    return new VerificationProbes(
        pluginInspector, serverReadiness, logEvidence, commandProbe, value);
  }
}
