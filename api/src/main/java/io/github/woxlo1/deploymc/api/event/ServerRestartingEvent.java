package io.github.woxlo1.deploymc.api.event;

import io.github.woxlo1.deploymc.api.internal.Checks;
import java.util.Objects;

/**
 * Event announcing an imminent server restart.
 *
 * @since 1.0.0
 */
public interface ServerRestartingEvent extends ApiEvent {

  @Override
  default String type() {
    return ApiEventType.SERVER_RESTARTING.code();
  }

  /**
   * Returns the stable reason code.
   *
   * @return the reason code, never {@code null}
   * @since 1.0.0
   */
  String reasonCode();

  /**
   * Creates an immutable event.
   *
   * @param reasonCode stable non-secret reason code, at most 128 characters
   * @param occurredAtEpochMillis UTC epoch milliseconds, not negative
   * @return the event, never {@code null}
   * @since 1.0.0
   */
  static ServerRestartingEvent of(String reasonCode, long occurredAtEpochMillis) {
    return new ServerRestartingEventValue(reasonCode, occurredAtEpochMillis);
  }
}

final class ServerRestartingEventValue implements ServerRestartingEvent {

  private final String reasonCode;
  private final long occurredAtEpochMillis;

  ServerRestartingEventValue(String reasonCode, long occurredAtEpochMillis) {
    this.reasonCode = Checks.requireText(reasonCode, "reasonCode", 128);
    this.occurredAtEpochMillis = EventTimes.require(occurredAtEpochMillis);
  }

  @Override
  public String reasonCode() {
    return reasonCode;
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
    if (!(other instanceof ServerRestartingEventValue)) {
      return false;
    }
    ServerRestartingEventValue that = (ServerRestartingEventValue) other;
    return occurredAtEpochMillis == that.occurredAtEpochMillis
        && reasonCode.equals(that.reasonCode);
  }

  @Override
  public int hashCode() {
    return Objects.hash(reasonCode, Long.valueOf(occurredAtEpochMillis));
  }

  @Override
  public String toString() {
    return "ServerRestartingEvent{reasonCode='"
        + reasonCode
        + "', occurredAtEpochMillis="
        + occurredAtEpochMillis
        + '}';
  }
}
