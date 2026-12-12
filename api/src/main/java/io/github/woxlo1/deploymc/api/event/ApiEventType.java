package io.github.woxlo1.deploymc.api.event;

import java.util.Optional;

/**
 * Closed v1 event registry.
 *
 * <p>Unknown event types are ignored, never delivered as a guessed payload. A new type is an
 * additive minor API change and is listed in the API changelog.
 *
 * @since 1.0.0
 */
public enum ApiEventType {
  /** A deployment entered a new state. */
  DEPLOYMENT_STATE("deployment.state"),
  /** A deployment reached a terminal state. */
  DEPLOYMENT_COMPLETED("deployment.completed"),
  /** A snapshot was created. */
  SNAPSHOT_CREATED("snapshot.created"),
  /** A snapshot was restored. */
  SNAPSHOT_RESTORED("snapshot.restored"),
  /** A sandbox file changed. */
  FILE_CHANGED("file.changed"),
  /** A non-secret server notice was published. */
  SERVER_NOTICE("server.notice"),
  /** The server is about to restart. */
  SERVER_RESTARTING("server.restarting");

  private final String code;

  ApiEventType(String code) {
    this.code = code;
  }

  /**
   * Returns the stable dotted code delivered by {@link ApiEvent#type()}.
   *
   * @return the code, never {@code null}
   * @since 1.0.0
   */
  public String code() {
    return code;
  }

  /**
   * Looks up a code in the closed registry.
   *
   * @param code candidate code, may be {@code null}
   * @return the matching type, or empty for an unknown or {@code null} code
   * @since 1.0.0
   */
  public static Optional<ApiEventType> fromCode(String code) {
    if (code == null) {
      return Optional.empty();
    }
    for (ApiEventType type : values()) {
      if (type.code.equals(code)) {
        return Optional.of(type);
      }
    }
    return Optional.empty();
  }
}
