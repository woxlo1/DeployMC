package io.github.woxlo1.deploymc.api;

import io.github.woxlo1.deploymc.api.internal.Checks;
import java.util.Arrays;
import java.util.Objects;

/**
 * Immutable candidate file supplied to a {@link PreDeploymentValidator}.
 *
 * <p>The path is sandbox-relative and {@code /}-separated. No absolute path, {@link java.io.File},
 * or {@link java.nio.file.Path} is exposed. The revision is the full-byte SHA-256 in the same
 * {@code sha256:<64 lowercase hex>} format as the file service.
 *
 * @since 1.0.0
 */
public final class CandidateFile {

  /** Maximum length of a sandbox-relative path in characters. */
  public static final int MAX_PATH_LENGTH = 1024;

  /** Maximum content size in bytes. */
  public static final int MAX_CONTENT_BYTES = 64 * 1024 * 1024;

  private final String relativePath;
  private final byte[] content;
  private final String revision;

  /**
   * Creates a candidate file.
   *
   * @param relativePath sandbox-relative, {@code /}-separated path
   * @param content file bytes; copied defensively
   * @param revision full-byte SHA-256 in {@code sha256:<64 lowercase hex>} format
   * @throws NullPointerException if an argument is {@code null}
   * @throws IllegalArgumentException if the path is not sandbox-relative, the content is too large,
   *     or the revision is malformed
   * @since 1.0.0
   */
  public CandidateFile(String relativePath, byte[] content, String revision) {
    this.relativePath = Checks.requireSandboxPath(relativePath, "relativePath", MAX_PATH_LENGTH);
    Objects.requireNonNull(content, "content");
    if (content.length > MAX_CONTENT_BYTES) {
      throw new IllegalArgumentException("content must be at most " + MAX_CONTENT_BYTES + " bytes");
    }
    this.content = Arrays.copyOf(content, content.length);
    this.revision = Checks.requireRevision(revision, "revision");
  }

  /**
   * Returns the sandbox-relative path.
   *
   * @return the path, never {@code null}
   * @since 1.0.0
   */
  public String relativePath() {
    return relativePath;
  }

  /**
   * Returns a defensive copy of the content.
   *
   * @return a new byte array, never {@code null}
   * @since 1.0.0
   */
  public byte[] content() {
    return Arrays.copyOf(content, content.length);
  }

  /**
   * Returns the full-byte revision.
   *
   * @return the revision, never {@code null}
   * @since 1.0.0
   */
  public String revision() {
    return revision;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof CandidateFile)) {
      return false;
    }
    CandidateFile that = (CandidateFile) other;
    return relativePath.equals(that.relativePath)
        && revision.equals(that.revision)
        && Arrays.equals(content, that.content);
  }

  @Override
  public int hashCode() {
    return 31 * Objects.hash(relativePath, revision) + Arrays.hashCode(content);
  }

  @Override
  public String toString() {
    return "CandidateFile{relativePath='"
        + relativePath
        + "', size="
        + content.length
        + ", revision='"
        + revision
        + "'}";
  }
}
