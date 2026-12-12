package io.github.woxlo1.deploymc.api;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable server information returned by the public API and the Java API.
 *
 * <p>The deployment version and the HTTP API version are independent: {@link #apiVersion()} reports
 * the HTTP API version ({@code v1}) and is not the Java API artifact version. Collections are
 * copied defensively and returned unmodifiable. Instances are safe to share between threads.
 *
 * @since 1.0.0
 */
public final class ServerInfo {

  private final String deployMcVersion;
  private final String apiVersion;
  private final PlatformInfo platform;
  private final Map<String, CapabilityState> capabilities;

  /**
   * Creates server information.
   *
   * @param deployMcVersion DeployMC product version
   * @param apiVersion HTTP API version, for example {@code "v1"}
   * @param platform current platform description
   * @param capabilities capability states by name; copied defensively
   * @throws NullPointerException if an argument, key, or state is {@code null}
   * @throws IllegalArgumentException if a text value is empty or blank
   * @since 1.0.0
   */
  public ServerInfo(
      String deployMcVersion,
      String apiVersion,
      PlatformInfo platform,
      Map<String, CapabilityState> capabilities) {
    this.deployMcVersion = requireText(deployMcVersion, "deployMcVersion");
    this.apiVersion = requireText(apiVersion, "apiVersion");
    this.platform = Objects.requireNonNull(platform, "platform");
    Objects.requireNonNull(capabilities, "capabilities");

    Map<String, CapabilityState> copy = new LinkedHashMap<String, CapabilityState>();
    for (Map.Entry<String, CapabilityState> entry : capabilities.entrySet()) {
      String key = requireText(entry.getKey(), "capability key");
      CapabilityState state = Objects.requireNonNull(entry.getValue(), "capability state");
      copy.put(key, state);
    }
    this.capabilities = Collections.unmodifiableMap(copy);
  }

  /**
   * Returns the DeployMC product version.
   *
   * @return the version, never {@code null}
   * @since 1.0.0
   */
  public String deployMcVersion() {
    return deployMcVersion;
  }

  /**
   * Returns the HTTP API version.
   *
   * @return the version, never {@code null}
   * @since 1.0.0
   */
  public String apiVersion() {
    return apiVersion;
  }

  /**
   * Returns the platform description.
   *
   * @return the platform, never {@code null}
   * @since 1.0.0
   */
  public PlatformInfo platform() {
    return platform;
  }

  /**
   * Returns all reported capability states.
   *
   * @return an unmodifiable map, never {@code null}
   * @since 1.0.0
   */
  public Map<String, CapabilityState> capabilities() {
    return capabilities;
  }

  /**
   * Returns the capability state, or {@link CapabilityState#UNKNOWN} when it was not reported.
   *
   * @param key capability name, not {@code null}
   * @return the reported state, or {@link CapabilityState#UNKNOWN}
   * @throws NullPointerException if {@code key} is {@code null}
   * @since 1.0.0
   */
  public CapabilityState capability(String key) {
    CapabilityState state = capabilities.get(Objects.requireNonNull(key, "key"));
    return state == null ? CapabilityState.UNKNOWN : state;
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
    if (!(other instanceof ServerInfo)) {
      return false;
    }
    ServerInfo that = (ServerInfo) other;
    return deployMcVersion.equals(that.deployMcVersion)
        && apiVersion.equals(that.apiVersion)
        && platform.equals(that.platform)
        && capabilities.equals(that.capabilities);
  }

  @Override
  public int hashCode() {
    return Objects.hash(deployMcVersion, apiVersion, platform, capabilities);
  }

  @Override
  public String toString() {
    return "ServerInfo{deployMcVersion='"
        + deployMcVersion
        + "', apiVersion='"
        + apiVersion
        + "', platform="
        + platform
        + ", capabilities="
        + capabilities
        + "}";
  }
}
