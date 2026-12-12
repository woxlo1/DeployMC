package io.github.woxlo1.deploymc.example;

import io.github.woxlo1.deploymc.api.ApiRegistration;
import io.github.woxlo1.deploymc.api.CandidateFile;
import io.github.woxlo1.deploymc.api.DeployMCService;
import io.github.woxlo1.deploymc.api.DeploymentOutcome;
import io.github.woxlo1.deploymc.api.EventFilter;
import io.github.woxlo1.deploymc.api.ValidationContext;
import io.github.woxlo1.deploymc.api.ValidationFinding;
import io.github.woxlo1.deploymc.api.ValidationResult;
import io.github.woxlo1.deploymc.api.ValidationSeverity;
import io.github.woxlo1.deploymc.api.event.ApiEvent;
import io.github.woxlo1.deploymc.api.event.ApiEventType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Minimal third-party extension that uses the DeployMC Java API.
 *
 * <p>It registers one pre-deployment validator, one post-deployment hook, and one event
 * subscription, and closes all of them in {@link #close()}. The class is a sample: it shows the
 * registry-first lookup through {@link ServiceRegistry}, absent-service handling, registration, and
 * unregistration. It performs no platform work and never blocks a callback.
 *
 * @since 1.0.0
 */
public final class SampleApiPlugin implements AutoCloseable {

  /** Registration id of the header validator. */
  public static final String VALIDATOR_ID = "example_plugin_header_validator";

  /** Registration id of the outcome recorder hook. */
  public static final String HOOK_ID = "example_plugin_outcome_recorder";

  /** Registration id of the completed-event subscription. */
  public static final String SUBSCRIPTION_ID = "example_plugin_completed_events";

  /** Stable finding code raised when a YAML candidate has no header comment. */
  public static final String HEADER_MISSING_CODE = "example_plugin.header-missing";

  private final DeployMCService service;
  private final List<ApiRegistration> registrations = new ArrayList<ApiRegistration>();
  private final AtomicReference<DeploymentOutcome> lastOutcome =
      new AtomicReference<DeploymentOutcome>();
  private final AtomicInteger completedEvents = new AtomicInteger();
  private boolean enabled;

  /**
   * Creates the sample around a service obtained from the platform registry.
   *
   * @param service registered service, not {@code null}
   * @throws NullPointerException if {@code service} is {@code null}
   * @since 1.0.0
   */
  public SampleApiPlugin(DeployMCService service) {
    this.service = Objects.requireNonNull(service, "service");
  }

  /**
   * Looks up DeployMC and enables the sample when it is available.
   *
   * <p>The returned optional is empty when the registry has no service. That is the documented
   * absent-service path: the caller does nothing and never retries in a loop.
   *
   * @param registry platform registry adapter, not {@code null}
   * @return the enabled sample, or empty when DeployMC is unavailable
   * @since 1.0.0
   */
  public static Optional<SampleApiPlugin> attachIfAvailable(ServiceRegistry registry) {
    Objects.requireNonNull(registry, "registry");
    DeployMCService service = registry.findService();
    if (service == null) {
      return Optional.<SampleApiPlugin>empty();
    }
    SampleApiPlugin plugin = new SampleApiPlugin(service);
    plugin.enable();
    return Optional.of(plugin);
  }

  /**
   * Registers every extension exactly once.
   *
   * <p>Registration may happen during plugin enable. Repeated calls are ignored until {@link
   * #close()} runs.
   *
   * @since 1.0.0
   */
  public synchronized void enable() {
    if (enabled) {
      return;
    }
    registrations.add(service.registerPreDeploymentValidator(VALIDATOR_ID, this::validateHeaders));
    registrations.add(service.registerPostDeploymentHook(HOOK_ID, lastOutcome::set));
    registrations.add(
        service.subscribe(
            SUBSCRIPTION_ID,
            EventFilter.ofTypes(ApiEventType.DEPLOYMENT_COMPLETED.code()),
            this::countCompletedEvent));
    enabled = true;
  }

  /**
   * Closes every registration in reverse order and clears local state.
   *
   * <p>Closing is idempotent. A plugin calls this from its disable method; DeployMC also closes
   * remaining registrations at shutdown.
   *
   * @since 1.0.0
   */
  @Override
  public synchronized void close() {
    for (int index = registrations.size() - 1; index >= 0; index--) {
      registrations.get(index).close();
    }
    registrations.clear();
    enabled = false;
  }

  /**
   * Returns whether the extensions are registered.
   *
   * @return {@code true} between {@link #enable()} and {@link #close()}
   */
  public synchronized boolean isEnabled() {
    return enabled;
  }

  /**
   * Returns the active registrations.
   *
   * @return an unmodifiable snapshot, never {@code null}
   */
  public synchronized List<ApiRegistration> registrations() {
    return Collections.unmodifiableList(new ArrayList<ApiRegistration>(registrations));
  }

  /**
   * Returns the last outcome observed by the hook.
   *
   * @return the outcome, or {@code null} when no hook ran yet
   */
  public DeploymentOutcome lastOutcome() {
    return lastOutcome.get();
  }

  /**
   * Returns how many completed events the subscription received.
   *
   * @return the count, never negative
   */
  public int completedEvents() {
    return completedEvents.get();
  }

  /**
   * Validates that every YAML candidate starts with a comment header.
   *
   * <p>The validator runs on a bounded worker. It reads only the sandbox-relative path and the
   * defensive content copy, returns promptly, and never touches the file system. Any exception is
   * treated by DeployMC as a blocking error.
   *
   * @param context immutable candidate snapshot, not {@code null}
   * @return findings; empty when every YAML file has a header
   * @since 1.0.0
   */
  ValidationResult validateHeaders(ValidationContext context) {
    List<ValidationFinding> findings = new ArrayList<ValidationFinding>();
    for (CandidateFile file : context.files()) {
      String path = file.relativePath();
      if (!path.endsWith(".yml") && !path.endsWith(".yaml")) {
        continue;
      }
      byte[] content = file.content();
      if (content.length == 0 || content[0] != '#') {
        findings.add(
            new ValidationFinding(
                ValidationSeverity.ERROR,
                HEADER_MISSING_CODE,
                "YAML files must start with a header comment.",
                path));
      }
    }
    return findings.isEmpty() ? ValidationResult.ok() : new ValidationResult(findings);
  }

  /**
   * Counts one completed event.
   *
   * <p>The consumer runs asynchronously and must tolerate duplicate delivery after a restart.
   *
   * @param event delivered event, never {@code null}
   * @since 1.0.0
   */
  void countCompletedEvent(ApiEvent event) {
    if (ApiEventType.DEPLOYMENT_COMPLETED.code().equals(event.type())) {
      completedEvents.incrementAndGet();
    }
  }
}
