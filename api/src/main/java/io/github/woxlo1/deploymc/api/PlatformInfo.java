package io.github.woxlo1.deploymc.api;

import java.util.Objects;

/**
 * Immutable description of the running server platform.
 *
 * <p>All values are non-empty human-readable strings. The type is safe to share between threads.
 *
 * @since 1.0.0
 */
public final class PlatformInfo {

  private final String softwareName;
  private final String softwareVersion;
  private final String minecraftVersion;
  private final String javaVersion;
  private final String operatingSystem;

  /**
   * Creates a platform description.
   *
   * @param softwareName server software name, for example {@code "Paper"}
   * @param softwareVersion server software version
   * @param minecraftVersion Minecraft version served by the platform
   * @param javaVersion Java runtime version
   * @param operatingSystem operating system description
   * @throws NullPointerException if an argument is {@code null}
   * @throws IllegalArgumentException if an argument is empty or blank
   * @since 1.0.0
   */
  public PlatformInfo(
      String softwareName,
      String softwareVersion,
      String minecraftVersion,
      String javaVersion,
      String operatingSystem) {
    this.softwareName = requireText(softwareName, "softwareName");
    this.softwareVersion = requireText(softwareVersion, "softwareVersion");
    this.minecraftVersion = requireText(minecraftVersion, "minecraftVersion");
    this.javaVersion = requireText(javaVersion, "javaVersion");
    this.operatingSystem = requireText(operatingSystem, "operatingSystem");
  }

  /**
   * Returns the server software name.
   *
   * @return the name, never {@code null}
   * @since 1.0.0
   */
  public String softwareName() {
    return softwareName;
  }

  /**
   * Returns the server software version.
   *
   * @return the version, never {@code null}
   * @since 1.0.0
   */
  public String softwareVersion() {
    return softwareVersion;
  }

  /**
   * Returns the served Minecraft version.
   *
   * @return the version, never {@code null}
   * @since 1.0.0
   */
  public String minecraftVersion() {
    return minecraftVersion;
  }

  /**
   * Returns the Java runtime version.
   *
   * @return the version, never {@code null}
   * @since 1.0.0
   */
  public String javaVersion() {
    return javaVersion;
  }

  /**
   * Returns the operating system description.
   *
   * @return the description, never {@code null}
   * @since 1.0.0
   */
  public String operatingSystem() {
    return operatingSystem;
  }

  private static String requireText(String value, String name) {
    Objects.requireNonNull(value, name);
    if (value.trim().isEmpty()) {
      throw new IllegalArgumentException(name + " must not be empty");
    }
    return value;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof PlatformInfo)) {
      return false;
    }
    PlatformInfo that = (PlatformInfo) other;
    return softwareName.equals(that.softwareName)
        && softwareVersion.equals(that.softwareVersion)
        && minecraftVersion.equals(that.minecraftVersion)
        && javaVersion.equals(that.javaVersion)
        && operatingSystem.equals(that.operatingSystem);
  }

  @Override
  public int hashCode() {
    return Objects.hash(
        softwareName, softwareVersion, minecraftVersion, javaVersion, operatingSystem);
  }

  @Override
  public String toString() {
    return "PlatformInfo{software='"
        + softwareName
        + "', softwareVersion='"
        + softwareVersion
        + "', minecraftVersion='"
        + minecraftVersion
        + "', javaVersion='"
        + javaVersion
        + "', operatingSystem='"
        + operatingSystem
        + "'}";
  }
}
