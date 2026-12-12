package io.github.woxlo1.deploymc.api.event;

import io.github.woxlo1.deploymc.api.internal.Checks;
import java.util.Objects;
import java.util.Optional;

/**
 * Event announcing that a snapshot was created.
 *
 * @since 1.0.0
 */
public interface SnapshotCreatedEvent extends ApiEvent {

  @Override
  default String type() {
    return ApiEventType.SNAPSHOT_CREATED.code();
  }

  /**
   * Returns the opaque snapshot id.
   *
   * @return the id, never {@code null}
   * @since 1.0.0
   */
  String snapshotId();

  /**
   * Returns the sandbox-relative path the snapshot covers, when the event is path-specific.
   *
   * @return an unmodifiable optional path, never {@code null}
   * @since 1.0.0
   */
  Optional<String> path();

  /**
   * Creates an immutable event.
   *
   * @param snapshotId opaque snapshot id, at most 128 characters
   * @param path sandbox-relative path, or {@code null} when the snapshot is not path-specific
   * @param occurredAtEpochMillis UTC epoch milliseconds, not negative
   * @return the event, never {@code null}
   * @since 1.0.0
   */
  static SnapshotCreatedEvent of(String snapshotId, String path, long occurredAtEpochMillis) {
    return new SnapshotCreatedEventValue(snapshotId, path, occurredAtEpochMillis);
  }
}

final class SnapshotCreatedEventValue implements SnapshotCreatedEvent {

  private final String snapshotId;
  private final Optional<String> path;
  private final long occurredAtEpochMillis;

  SnapshotCreatedEventValue(String snapshotId, String path, long occurredAtEpochMillis) {
    this.snapshotId = Checks.requireText(snapshotId, "snapshotId", 128);
    this.path =
        path == null
            ? Optional.<String>empty()
            : Optional.of(Checks.requireSandboxPath(path, "path", 1024));
    this.occurredAtEpochMillis = EventTimes.require(occurredAtEpochMillis);
  }

  @Override
  public String snapshotId() {
    return snapshotId;
  }

  @Override
  public Optional<String> path() {
    return path;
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
    if (!(other instanceof SnapshotCreatedEventValue)) {
      return false;
    }
    SnapshotCreatedEventValue that = (SnapshotCreatedEventValue) other;
    return occurredAtEpochMillis == that.occurredAtEpochMillis
        && snapshotId.equals(that.snapshotId)
        && path.equals(that.path);
  }

  @Override
  public int hashCode() {
    return Objects.hash(snapshotId, path, Long.valueOf(occurredAtEpochMillis));
  }

  @Override
  public String toString() {
    return "SnapshotCreatedEvent{snapshotId='"
        + snapshotId
        + "', path="
        + path
        + ", occurredAtEpochMillis="
        + occurredAtEpochMillis
        + '}';
  }
}
