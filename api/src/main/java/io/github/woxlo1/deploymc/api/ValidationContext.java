package io.github.woxlo1.deploymc.api;

import io.github.woxlo1.deploymc.api.internal.Checks;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable snapshot of one candidate deployment passed to a {@link PreDeploymentValidator}.
 *
 * <p>The context is bounded and contains no absolute paths, no platform classes, no file-system
 * handles, and no secrets. Collections are copied defensively and returned unmodifiable.
 *
 * @since 1.0.0
 */
public final class ValidationContext {

  /** Maximum number of candidate files. */
  public static final int MAX_FILES = 4096;

  /** Maximum number of attributes. */
  public static final int MAX_ATTRIBUTES = 64;

  /** Maximum length of an attribute key in characters. */
  public static final int MAX_ATTRIBUTE_KEY_LENGTH = 128;

  /** Maximum length of an attribute value in characters. */
  public static final int MAX_ATTRIBUTE_VALUE_LENGTH = 1024;

  /** Maximum length of a deployment id in characters. */
  public static final int MAX_DEPLOYMENT_ID_LENGTH = 128;

  private final String deploymentId;
  private final PlatformInfo platform;
  private final List<CandidateFile> files;
  private final Map<String, String> attributes;

  /**
   * Creates a context.
   *
   * @param deploymentId opaque deployment id
   * @param platform current platform description
   * @param files bounded candidate files; copied defensively
   * @param attributes bounded non-secret metadata; copied defensively
   * @throws NullPointerException if an argument or an element is {@code null}
   * @throws IllegalArgumentException if a bound is exceeded or an id is malformed
   * @since 1.0.0
   */
  public ValidationContext(
      String deploymentId,
      PlatformInfo platform,
      List<CandidateFile> files,
      Map<String, String> attributes) {
    this.deploymentId = Checks.requireText(deploymentId, "deploymentId", MAX_DEPLOYMENT_ID_LENGTH);
    this.platform = Objects.requireNonNull(platform, "platform");

    Objects.requireNonNull(files, "files");
    if (files.size() > MAX_FILES) {
      throw new IllegalArgumentException("files must contain at most " + MAX_FILES + " entries");
    }
    List<CandidateFile> fileCopy = new ArrayList<CandidateFile>(files.size());
    for (CandidateFile file : files) {
      fileCopy.add(Objects.requireNonNull(file, "file"));
    }
    this.files = Collections.unmodifiableList(fileCopy);

    Objects.requireNonNull(attributes, "attributes");
    if (attributes.size() > MAX_ATTRIBUTES) {
      throw new IllegalArgumentException(
          "attributes must contain at most " + MAX_ATTRIBUTES + " entries");
    }
    Map<String, String> attributeCopy = new LinkedHashMap<String, String>();
    for (Map.Entry<String, String> entry : attributes.entrySet()) {
      String key = Checks.requireText(entry.getKey(), "attribute key", MAX_ATTRIBUTE_KEY_LENGTH);
      String value =
          Checks.requireBoundedText(
              entry.getValue(), "attribute value", MAX_ATTRIBUTE_VALUE_LENGTH);
      attributeCopy.put(key, value);
    }
    this.attributes = Collections.unmodifiableMap(attributeCopy);
  }

  /**
   * Returns the opaque deployment id.
   *
   * @return the id, never {@code null}
   * @since 1.0.0
   */
  public String deploymentId() {
    return deploymentId;
  }

  /**
   * Returns the current platform description.
   *
   * @return the platform, never {@code null}
   * @since 1.0.0
   */
  public PlatformInfo platform() {
    return platform;
  }

  /**
   * Returns the candidate files.
   *
   * @return an unmodifiable list, never {@code null}
   * @since 1.0.0
   */
  public List<CandidateFile> files() {
    return files;
  }

  /**
   * Returns the bounded non-secret metadata.
   *
   * @return an unmodifiable map, never {@code null}
   * @since 1.0.0
   */
  public Map<String, String> attributes() {
    return attributes;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof ValidationContext)) {
      return false;
    }
    ValidationContext that = (ValidationContext) other;
    return deploymentId.equals(that.deploymentId)
        && platform.equals(that.platform)
        && files.equals(that.files)
        && attributes.equals(that.attributes);
  }

  @Override
  public int hashCode() {
    return Objects.hash(deploymentId, platform, files, attributes);
  }

  @Override
  public String toString() {
    return "ValidationContext{deploymentId='"
        + deploymentId
        + "', platform="
        + platform
        + ", files="
        + files.size()
        + ", attributes="
        + attributes.keySet()
        + '}';
  }
}
