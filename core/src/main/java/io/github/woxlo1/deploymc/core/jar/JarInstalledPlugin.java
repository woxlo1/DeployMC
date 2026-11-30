package io.github.woxlo1.deploymc.core.jar;

import io.github.woxlo1.deploymc.core.files.FileRevision;
import java.util.Objects;

/** Trusted host-supplied summary of the plugin currently installed for a target. */
public final class JarInstalledPlugin {

  private final String name;
  private final String version;
  private final String sha256;

  public JarInstalledPlugin(String name, String version, String sha256) {
    this.name = requireText(name, "name");
    this.version = requireText(version, "version");
    this.sha256 = Objects.requireNonNull(sha256, "sha256");
    if (!FileRevision.isValid(sha256)) {
      throw new IllegalArgumentException("sha256 must be a lowercase sha256:<hex> revision");
    }
  }

  public String name() {
    return name;
  }

  public String version() {
    return version;
  }

  public String sha256() {
    return sha256;
  }

  private static String requireText(String value, String field) {
    Objects.requireNonNull(value, field);
    String trimmed = value.trim();
    if (trimmed.isEmpty()) {
      throw new IllegalArgumentException(field + " must not be blank");
    }
    return trimmed;
  }
}
