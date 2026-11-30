package io.github.woxlo1.deploymc.core.jar;

/** Closed set of host platforms known to the validator. */
public enum JarPlatform {
  PAPER,
  FOLIA,
  SPIGOT,
  CRAFTBUKKIT,
  BUNGEE,
  WATERFALL,
  VELOCITY,
  UNKNOWN;

  /** Returns whether a descriptor family can be authoritative on this platform. */
  public boolean supports(JarDescriptorFamily family) {
    if (family == null) {
      return false;
    }
    switch (this) {
      case PAPER:
      case FOLIA:
        return family == JarDescriptorFamily.PAPER || family == JarDescriptorFamily.BUKKIT;
      case SPIGOT:
      case CRAFTBUKKIT:
        return family == JarDescriptorFamily.BUKKIT;
      case BUNGEE:
      case WATERFALL:
        return family == JarDescriptorFamily.BUNGEE;
      case VELOCITY:
        return family == JarDescriptorFamily.VELOCITY;
      default:
        return false;
    }
  }
}
