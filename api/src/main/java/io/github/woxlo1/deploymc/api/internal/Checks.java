package io.github.woxlo1.deploymc.api.internal;

import java.util.Objects;

/**
 * Shared argument validation for the public API value objects.
 *
 * <p>This class is an implementation detail. It is not part of the supported Java API surface and
 * is excluded from Javadoc and from the binary-compatibility gate.
 */
public final class Checks {

  private static final String REVISION_PREFIX = "sha256:";
  private static final int REVISION_HEX_LENGTH = 64;

  private Checks() {}

  /** Requires non-null text that is not blank and is at most {@code maxLength} characters. */
  public static String requireText(String value, String name, int maxLength) {
    Objects.requireNonNull(value, name);
    if (value.trim().isEmpty()) {
      throw new IllegalArgumentException(name + " must not be empty");
    }
    if (value.length() > maxLength) {
      throw new IllegalArgumentException(name + " must be at most " + maxLength + " characters");
    }
    return value;
  }

  /** Requires non-null text that may be empty and is at most {@code maxLength} characters. */
  public static String requireBoundedText(String value, String name, int maxLength) {
    Objects.requireNonNull(value, name);
    if (value.length() > maxLength) {
      throw new IllegalArgumentException(name + " must be at most " + maxLength + " characters");
    }
    return value;
  }

  /**
   * Requires a sandbox-relative, {@code /}-separated path with no absolute prefix, drive letter,
   * backslash, empty segment, {@code .} segment, or {@code ..} segment.
   */
  public static String requireSandboxPath(String value, String name, int maxLength) {
    requireText(value, name, maxLength);
    if (value.charAt(0) == '/') {
      throw new IllegalArgumentException(name + " must be sandbox-relative");
    }
    if (value.indexOf('\\') >= 0 || value.indexOf(':') >= 0) {
      throw new IllegalArgumentException(name + " must use '/' separators and no drive prefix");
    }
    for (int index = 0; index < value.length(); index++) {
      char character = value.charAt(index);
      if (character < 0x20 || character == 0x7f) {
        throw new IllegalArgumentException(name + " must not contain control characters");
      }
    }
    String[] segments = value.split("/", -1);
    for (String segment : segments) {
      if (segment.isEmpty() || ".".equals(segment) || "..".equals(segment)) {
        throw new IllegalArgumentException(name + " must not contain empty, '.' or '..' segments");
      }
    }
    return value;
  }

  /** Requires a {@code sha256:<64 lowercase hex>} full-byte revision. */
  public static String requireRevision(String value, String name) {
    Objects.requireNonNull(value, name);
    if (!value.startsWith(REVISION_PREFIX)
        || value.length() != REVISION_PREFIX.length() + REVISION_HEX_LENGTH) {
      throw new IllegalArgumentException(name + " must be sha256:<64 lowercase hex>");
    }
    for (int index = REVISION_PREFIX.length(); index < value.length(); index++) {
      char character = value.charAt(index);
      boolean hex =
          (character >= '0' && character <= '9') || (character >= 'a' && character <= 'f');
      if (!hex) {
        throw new IllegalArgumentException(name + " must be sha256:<64 lowercase hex>");
      }
    }
    return value;
  }

  /** Requires a namespaced, lowercase stable code such as {@code example_plugin.header-missing}. */
  public static String requireCode(String value, String name, int maxLength) {
    requireText(value, name, maxLength);
    if (value.indexOf('.') < 0) {
      throw new IllegalArgumentException(name + " must be namespaced with a dot");
    }
    for (int index = 0; index < value.length(); index++) {
      char character = value.charAt(index);
      boolean allowed =
          (character >= 'a' && character <= 'z')
              || (character >= '0' && character <= '9')
              || character == '.'
              || character == '_'
              || character == '-';
      if (!allowed) {
        throw new IllegalArgumentException(
            name + " must use lowercase letters, digits, '.', '_' or '-'");
      }
    }
    return value;
  }
}
