package io.github.woxlo1.deploymc.api;

import io.github.woxlo1.deploymc.api.internal.Checks;
import java.util.Objects;

/**
 * Immutable finding produced by a {@link PreDeploymentValidator}.
 *
 * @since 1.0.0
 */
public final class ValidationFinding {

  /** Maximum length of a stable finding code in characters. */
  public static final int MAX_CODE_LENGTH = 128;

  /** Maximum length of a human-readable message in characters. */
  public static final int MAX_MESSAGE_LENGTH = 1024;

  /** Maximum length of a sandbox-relative path in characters. */
  public static final int MAX_PATH_LENGTH = 1024;

  private final ValidationSeverity severity;
  private final String code;
  private final String message;
  private final String path;

  /**
   * Creates a finding.
   *
   * @param severity severity, not {@code null}
   * @param code namespaced stable code, for example {@code example_plugin.header-missing}
   * @param message diagnostic English prose, never localized and never branched on
   * @param path sandbox-relative location, or {@code null}
   * @throws NullPointerException if a required argument is {@code null}
   * @throws IllegalArgumentException if a text field is empty, too long, or malformed
   * @since 1.0.0
   */
  public ValidationFinding(ValidationSeverity severity, String code, String message, String path) {
    this.severity = Objects.requireNonNull(severity, "severity");
    this.code = Checks.requireCode(code, "code", MAX_CODE_LENGTH);
    this.message = Checks.requireText(message, "message", MAX_MESSAGE_LENGTH);
    this.path = path == null ? null : Checks.requireSandboxPath(path, "path", MAX_PATH_LENGTH);
  }

  /**
   * Returns the severity.
   *
   * @return the severity, never {@code null}
   * @since 1.0.0
   */
  public ValidationSeverity severity() {
    return severity;
  }

  /**
   * Returns the stable code.
   *
   * @return the code, never {@code null}
   * @since 1.0.0
   */
  public String code() {
    return code;
  }

  /**
   * Returns the diagnostic message.
   *
   * @return the message, never {@code null}
   * @since 1.0.0
   */
  public String message() {
    return message;
  }

  /**
   * Returns the optional sandbox-relative location.
   *
   * @return the path, or {@code null}
   * @since 1.0.0
   */
  public String path() {
    return path;
  }

  /**
   * Returns whether this finding blocks a deployment.
   *
   * @return {@code true} only for {@link ValidationSeverity#ERROR}
   * @since 1.0.0
   */
  public boolean blocksDeployment() {
    return severity.blocksDeployment();
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof ValidationFinding)) {
      return false;
    }
    ValidationFinding that = (ValidationFinding) other;
    return severity == that.severity
        && code.equals(that.code)
        && message.equals(that.message)
        && Objects.equals(path, that.path);
  }

  @Override
  public int hashCode() {
    return Objects.hash(severity, code, message, path);
  }

  @Override
  public String toString() {
    return "ValidationFinding{severity="
        + severity
        + ", code='"
        + code
        + "', message='"
        + message
        + "', path="
        + path
        + '}';
  }
}
