package io.github.woxlo1.deploymc.api.internal;

import io.github.woxlo1.deploymc.api.event.ApiEvent;
import java.util.Objects;

/**
 * Synthetic signal delivered after one subscription dropped queued events.
 *
 * <p>The notice bypasses the subscription filter because it describes the subscription itself, not
 * a deployment event. Its type, {@value #TYPE}, is intentionally not part of the closed v1 payload
 * registry: it is a delivery-control signal, not a publishable event. Consumers must check {@link
 * #type()} before casting.
 *
 * <p>This type is an implementation detail and is excluded from the public API surface.
 */
public final class GapNotice implements ApiEvent {

  /** Type code of the gap signal. */
  public static final String TYPE = "api.events-dropped";

  private final long occurredAtEpochMillis;
  private final long droppedCount;
  private final long firstDroppedSequence;
  private final long lastDroppedSequence;

  GapNotice(
      long occurredAtEpochMillis,
      long droppedCount,
      long firstDroppedSequence,
      long lastDroppedSequence) {
    if (occurredAtEpochMillis < 0L) {
      throw new IllegalArgumentException("occurredAtEpochMillis must not be negative");
    }
    if (droppedCount <= 0L) {
      throw new IllegalArgumentException("droppedCount must be positive");
    }
    if (firstDroppedSequence <= 0L || lastDroppedSequence < firstDroppedSequence) {
      throw new IllegalArgumentException("dropped sequence range is invalid");
    }
    this.occurredAtEpochMillis = occurredAtEpochMillis;
    this.droppedCount = droppedCount;
    this.firstDroppedSequence = firstDroppedSequence;
    this.lastDroppedSequence = lastDroppedSequence;
  }

  @Override
  public String type() {
    return TYPE;
  }

  @Override
  public long occurredAtEpochMillis() {
    return occurredAtEpochMillis;
  }

  /**
   * Returns how many queued events were dropped.
   *
   * @return a positive count
   */
  public long droppedCount() {
    return droppedCount;
  }

  /**
   * Returns the sequence of the oldest dropped event.
   *
   * @return a positive sequence
   */
  public long firstDroppedSequence() {
    return firstDroppedSequence;
  }

  /**
   * Returns the sequence of the newest dropped event.
   *
   * @return a positive sequence, not smaller than {@link #firstDroppedSequence()}
   */
  public long lastDroppedSequence() {
    return lastDroppedSequence;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof GapNotice)) {
      return false;
    }
    GapNotice that = (GapNotice) other;
    return occurredAtEpochMillis == that.occurredAtEpochMillis
        && droppedCount == that.droppedCount
        && firstDroppedSequence == that.firstDroppedSequence
        && lastDroppedSequence == that.lastDroppedSequence;
  }

  @Override
  public int hashCode() {
    return Objects.hash(
        Long.valueOf(occurredAtEpochMillis),
        Long.valueOf(droppedCount),
        Long.valueOf(firstDroppedSequence),
        Long.valueOf(lastDroppedSequence));
  }

  @Override
  public String toString() {
    return "GapNotice{droppedCount="
        + droppedCount
        + ", firstDroppedSequence="
        + firstDroppedSequence
        + ", lastDroppedSequence="
        + lastDroppedSequence
        + '}';
  }
}
