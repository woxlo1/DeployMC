package io.github.woxlo1.deploymc.api.event;

import io.github.woxlo1.deploymc.api.internal.Checks;
import java.util.Objects;

/**
 * Event carrying one non-secret server notice.
 *
 * @since 1.0.0
 */
public interface ServerNoticeEvent extends ApiEvent {

  @Override
  default String type() {
    return ApiEventType.SERVER_NOTICE.code();
  }

  /**
   * Returns the stable notice code.
   *
   * @return the code, never {@code null}
   * @since 1.0.0
   */
  String code();

  /**
   * Returns bounded English prose for humans.
   *
   * @return the message, never {@code null}
   * @since 1.0.0
   */
  String message();

  /**
   * Creates an immutable event.
   *
   * @param code stable code, at most 128 characters with a namespacing dot
   * @param message non-secret prose, at most 1024 characters
   * @param occurredAtEpochMillis UTC epoch milliseconds, not negative
   * @return the event, never {@code null}
   * @since 1.0.0
   */
  static ServerNoticeEvent of(String code, String message, long occurredAtEpochMillis) {
    return new ServerNoticeEventValue(code, message, occurredAtEpochMillis);
  }
}

final class ServerNoticeEventValue implements ServerNoticeEvent {

  private final String code;
  private final String message;
  private final long occurredAtEpochMillis;

  ServerNoticeEventValue(String code, String message, long occurredAtEpochMillis) {
    this.code = Checks.requireCode(code, "code", 128);
    this.message = Checks.requireText(message, "message", 1024);
    this.occurredAtEpochMillis = EventTimes.require(occurredAtEpochMillis);
  }

  @Override
  public String code() {
    return code;
  }

  @Override
  public String message() {
    return message;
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
    if (!(other instanceof ServerNoticeEventValue)) {
      return false;
    }
    ServerNoticeEventValue that = (ServerNoticeEventValue) other;
    return occurredAtEpochMillis == that.occurredAtEpochMillis
        && code.equals(that.code)
        && message.equals(that.message);
  }

  @Override
  public int hashCode() {
    return Objects.hash(code, message, Long.valueOf(occurredAtEpochMillis));
  }

  @Override
  public String toString() {
    return "ServerNoticeEvent{code='"
        + code
        + "', message='"
        + message
        + "', occurredAtEpochMillis="
        + occurredAtEpochMillis
        + '}';
  }
}
