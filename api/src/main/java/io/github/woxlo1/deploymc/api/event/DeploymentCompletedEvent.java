package io.github.woxlo1.deploymc.api.event;

import io.github.woxlo1.deploymc.api.DeploymentOutcomeState;
import io.github.woxlo1.deploymc.api.internal.Checks;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Event carrying the terminal state of a completed deployment.
 *
 * @since 1.0.0
 */
public interface DeploymentCompletedEvent extends ApiEvent {

  /** Maximum number of changed paths carried by one event. */
  int MAX_CHANGED_PATHS = 4096;

  @Override
  default String type() {
    return ApiEventType.DEPLOYMENT_COMPLETED.code();
  }

  /**
   * Returns the opaque deployment id.
   *
   * @return the id, never {@code null}
   * @since 1.0.0
   */
  String deploymentId();

  /**
   * Returns the terminal outcome.
   *
   * @return the closed terminal state, never {@code null}
   * @since 1.0.0
   */
  DeploymentOutcomeState state();

  /**
   * Returns sandbox-relative changed paths.
   *
   * @return an unmodifiable list, never {@code null}
   * @since 1.0.0
   */
  List<String> changedPaths();

  /**
   * Creates an immutable event.
   *
   * @param deploymentId opaque deployment id, at most 128 characters
   * @param state terminal outcome, not {@code null}
   * @param changedPaths sandbox-relative paths, at most {@value #MAX_CHANGED_PATHS}
   * @param occurredAtEpochMillis UTC epoch milliseconds, not negative
   * @return the event, never {@code null}
   * @since 1.0.0
   */
  static DeploymentCompletedEvent of(
      String deploymentId,
      DeploymentOutcomeState state,
      List<String> changedPaths,
      long occurredAtEpochMillis) {
    return new DeploymentCompletedEventValue(
        deploymentId, state, changedPaths, occurredAtEpochMillis);
  }
}

final class DeploymentCompletedEventValue implements DeploymentCompletedEvent {

  private final String deploymentId;
  private final DeploymentOutcomeState state;
  private final List<String> changedPaths;
  private final long occurredAtEpochMillis;

  DeploymentCompletedEventValue(
      String deploymentId,
      DeploymentOutcomeState state,
      List<String> changedPaths,
      long occurredAtEpochMillis) {
    this.deploymentId = Checks.requireText(deploymentId, "deploymentId", 128);
    this.state = Objects.requireNonNull(state, "state");
    Objects.requireNonNull(changedPaths, "changedPaths");
    if (changedPaths.size() > MAX_CHANGED_PATHS) {
      throw new IllegalArgumentException(
          "changedPaths must contain at most " + MAX_CHANGED_PATHS + " entries");
    }
    List<String> copy = new ArrayList<String>(changedPaths.size());
    for (String path : changedPaths) {
      copy.add(Checks.requireSandboxPath(path, "changed path", 1024));
    }
    this.changedPaths = Collections.unmodifiableList(copy);
    this.occurredAtEpochMillis = EventTimes.require(occurredAtEpochMillis);
  }

  @Override
  public String deploymentId() {
    return deploymentId;
  }

  @Override
  public DeploymentOutcomeState state() {
    return state;
  }

  @Override
  public List<String> changedPaths() {
    return changedPaths;
  }

  @Override
  public long occurredAtEpochMillis() {
    return occurredAtEpochMillis;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof DeploymentCompletedEventValue)) {
      return false;
    }
    DeploymentCompletedEventValue that = (DeploymentCompletedEventValue) other;
    return occurredAtEpochMillis == that.occurredAtEpochMillis
        && deploymentId.equals(that.deploymentId)
        && state == that.state
        && changedPaths.equals(that.changedPaths);
  }

  @Override
  public int hashCode() {
    return Objects.hash(deploymentId, state, changedPaths, Long.valueOf(occurredAtEpochMillis));
  }

  @Override
  public String toString() {
    return "DeploymentCompletedEvent{deploymentId='"
        + deploymentId
        + "', state="
        + state
        + ", changedPaths="
        + changedPaths.size()
        + ", occurredAtEpochMillis="
        + occurredAtEpochMillis
        + '}';
  }
}
