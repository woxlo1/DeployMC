package io.github.woxlo1.deploymc.api.event;

import io.github.woxlo1.deploymc.api.internal.Checks;
import java.util.Objects;

/**
 * Event announcing one sandbox file change.
 *
 * @since 1.0.0
 */
public interface FileChangedEvent extends ApiEvent {

  /** Closed kind of file change. */
  enum Kind {
    /** The file did not exist before. */
    CREATED,
    /** The file existed with different content. */
    MODIFIED,
    /** The file no longer exists. */
    DELETED,
    /** The file was moved to a different path. */
    MOVED
  }

  @Override
  default String type() {
    return ApiEventType.FILE_CHANGED.code();
  }

  /**
   * Returns the sandbox-relative path.
   *
   * @return the path, never {@code null}
   * @since 1.0.0
   */
  String path();

  /**
   * Returns the full-byte revision in {@code sha256:<64 lowercase hex>} format.
   *
   * @return the revision, never {@code null}
   * @since 1.0.0
   */
  String revision();

  /**
   * Returns the closed change kind.
   *
   * @return the kind, never {@code null}
   * @since 1.0.0
   */
  Kind kind();

  /**
   * Creates an immutable event.
   *
   * @param path sandbox-relative path, at most 1024 characters
   * @param revision full-byte SHA-256 revision
   * @param kind closed change kind, not {@code null}
   * @param occurredAtEpochMillis UTC epoch milliseconds, not negative
   * @return the event, never {@code null}
   * @since 1.0.0
   */
  static FileChangedEvent of(String path, String revision, Kind kind, long occurredAtEpochMillis) {
    return new FileChangedEventValue(path, revision, kind, occurredAtEpochMillis);
  }
}

final class FileChangedEventValue implements FileChangedEvent {

  private final String path;
  private final String revision;
  private final Kind kind;
  private final long occurredAtEpochMillis;

  FileChangedEventValue(String path, String revision, Kind kind, long occurredAtEpochMillis) {
    this.path = Checks.requireSandboxPath(path, "path", 1024);
    this.revision = Checks.requireRevision(revision, "revision");
    this.kind = Objects.requireNonNull(kind, "kind");
    this.occurredAtEpochMillis = EventTimes.require(occurredAtEpochMillis);
  }

  @Override
  public String path() {
    return path;
  }

  @Override
  public String revision() {
    return revision;
  }

  @Override
  public Kind kind() {
    return kind;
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
    if (!(other instanceof FileChangedEventValue)) {
      return false;
    }
    FileChangedEventValue that = (FileChangedEventValue) other;
    return occurredAtEpochMillis == that.occurredAtEpochMillis
        && path.equals(that.path)
        && revision.equals(that.revision)
        && kind == that.kind;
  }

  @Override
  public int hashCode() {
    return Objects.hash(path, revision, kind, Long.valueOf(occurredAtEpochMillis));
  }

  @Override
  public String toString() {
    return "FileChangedEvent{path='"
        + path
        + "', revision='"
        + revision
        + "', kind="
        + kind
        + ", occurredAtEpochMillis="
        + occurredAtEpochMillis
        + '}';
  }
}
