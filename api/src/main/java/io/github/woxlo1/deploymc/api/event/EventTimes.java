package io.github.woxlo1.deploymc.api.event;

/** Shared timestamp validation for event payloads. */
final class EventTimes {

  private EventTimes() {}

  static long require(long occurredAtEpochMillis) {
    if (occurredAtEpochMillis < 0L) {
      throw new IllegalArgumentException("occurredAtEpochMillis must not be negative");
    }
    return occurredAtEpochMillis;
  }
}
