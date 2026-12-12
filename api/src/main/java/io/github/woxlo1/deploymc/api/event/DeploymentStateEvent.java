package io.github.woxlo1.deploymc.api.event;

import io.github.woxlo1.deploymc.api.internal.Checks;
import java.util.Objects;

/**
 * Event carrying the current state of a deployment.
 *
 * @since 1.0.0
 */
public interface DeploymentStateEvent extends ApiEvent {

  @Override
  default String type() {
    return ApiEventType.DEPLOYMENT_STATE.code();
  }

  /**
   * Returns the opaque deployment id.
   *
   * @return the id, never {@code null}
   * @since 1.0.0
   */
  String deploymentId();

  /**
   * Returns the current stable state name.
   *
   * <p>The value is machine-readable and opaque to consumers other than comparison and display.
   *
   * @return the state name, never {@code null}
   * @since 1.0.0
   */
  String state();

  /**
   * Creates an immutable event.
   *
   * @param deploymentId opaque deployment id, at most 128 characters
   * @param state current stable state name, at most 64 characters
   * @param occurredAtEpochMillis UTC epoch milliseconds, not negative
   * @return the event, never {@code null}
   * @since 1.0.0
   */
  static DeploymentStateEvent of(String deploymentId, String state, long occurredAtEpochMillis) {
    return new DeploymentStateEventValue(deploymentId, state, occurredAtEpochMillis);
  }
}

final class DeploymentStateEventValue implements DeploymentStateEvent {

  private final String deploymentId;
  private final String state;
  private final long occurredAtEpochMillis;

  DeploymentStateEventValue(String deploymentId, String state, long occurredAtEpochMillis) {
    this.deploymentId = Checks.requireText(deploymentId, "deploymentId", 128);
    this.state = Checks.requireText(state, "state", 64);
    this.occurredAtEpochMillis = EventTimes.require(occurredAtEpochMillis);
  }

  @Override
  public String deploymentId() {
    return deploymentId;
  }

  @Override
  public String state() {
    return state;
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
    if (!(other instanceof DeploymentStateEventValue)) {
      return false;
    }
    DeploymentStateEventValue that = (DeploymentStateEventValue) other;
    return occurredAtEpochMillis == that.occurredAtEpochMillis
        && deploymentId.equals(that.deploymentId)
        && state.equals(that.state);
  }

  @Override
  public int hashCode() {
    return Objects.hash(deploymentId, state, Long.valueOf(occurredAtEpochMillis));
  }

  @Override
  public String toString() {
    return "DeploymentStateEvent{deploymentId='"
        + deploymentId
        + "', state='"
        + state
        + "', occurredAtEpochMillis="
        + occurredAtEpochMillis
        + '}';
  }
}
