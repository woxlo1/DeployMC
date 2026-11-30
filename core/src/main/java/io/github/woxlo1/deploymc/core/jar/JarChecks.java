package io.github.woxlo1.deploymc.core.jar;

/** Per-check outcomes; false means not performed or failed. */
public final class JarChecks {

  private final boolean zip;
  private final boolean descriptor;
  private final boolean platform;
  private final boolean apiVersion;
  private final boolean version;
  private final boolean dependencies;
  private final boolean hash;
  private final boolean signature;

  public JarChecks(
      boolean zip,
      boolean descriptor,
      boolean platform,
      boolean apiVersion,
      boolean version,
      boolean dependencies,
      boolean hash,
      boolean signature) {
    this.zip = zip;
    this.descriptor = descriptor;
    this.platform = platform;
    this.apiVersion = apiVersion;
    this.version = version;
    this.dependencies = dependencies;
    this.hash = hash;
    this.signature = signature;
  }

  public boolean zip() {
    return zip;
  }

  public boolean descriptor() {
    return descriptor;
  }

  public boolean platform() {
    return platform;
  }

  public boolean apiVersion() {
    return apiVersion;
  }

  public boolean version() {
    return version;
  }

  public boolean dependencies() {
    return dependencies;
  }

  public boolean hash() {
    return hash;
  }

  public boolean signature() {
    return signature;
  }
}
