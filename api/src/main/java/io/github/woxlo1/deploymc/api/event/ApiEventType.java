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
  DEPLOYMENT_STATE("deployment.state"),
  DEPLOYMENT_COMPLETED("deployment.completed"),
  SNAPSHOT_CREATED("snapshot.created"),
  SNAPSHOT_RESTORED("snapshot.restored"),
  FILE_CHANGED("file.changed"),
  SERVER_NOTICE("server.notice"),
  SERVER_RESTARTING("server.restarting");

  private final String code;

  ApiEventType(String code) {
    this.code = code;
  }

  /**
   * Returns the stable dotted code delivered by {@link ApiEvent#type()}.
   *
   * @return the code, never {@code null}
   */
  public String code() {
    return code;
  }

  /**
   * Looks up a code in the closed registry.
   *
   * @param code candidate code, may be {@code null}
   * @return the matching type, or empty for an unknown or {@code null} code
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
