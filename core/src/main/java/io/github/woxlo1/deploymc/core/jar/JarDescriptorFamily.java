package io.github.woxlo1.deploymc.core.jar;

/** Closed descriptor profiles accepted by WP-5.1. */
public enum JarDescriptorFamily {
  BUKKIT("plugin.yml", false),
  PAPER("paper-plugin.yml", false),
  BUNGEE("bungee.yml", false),
  VELOCITY("velocity-plugin.json", true);

  private final String descriptorName;
  private final boolean json;

  JarDescriptorFamily(String descriptorName, boolean json) {
    this.descriptorName = descriptorName;
    this.json = json;
  }

  public String descriptorName() {
    return descriptorName;
  }

  public boolean json() {
    return json;
  }

  public static JarDescriptorFamily forEntry(String entryName) {
    for (JarDescriptorFamily family : values()) {
      if (family.descriptorName.equals(entryName)) {
        return family;
      }
    }
    return null;
  }
}
