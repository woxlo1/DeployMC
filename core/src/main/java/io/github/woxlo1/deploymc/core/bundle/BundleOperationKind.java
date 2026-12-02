package io.github.woxlo1.deploymc.core.bundle;

/** Closed operation kinds from the WP-5.4 manifest contract. */
public enum BundleOperationKind {
  CREATE_FILE("CREATE_FILE", "create-file", true, true, false),
  REPLACE_FILE("REPLACE_FILE", "replace-file", true, true, false),
  UPDATE_FOLDER_PLUGIN("UPDATE_FOLDER_PLUGIN", "update-folder-plugin", false, true, true),
  DELETE_FILE("DELETE_FILE", "delete-file", true, false, false);

  private final String wire;
  private final String deploymentKind;
  private final boolean directWrite;
  private final boolean requiresStaging;
  private final boolean requiresRestart;

  BundleOperationKind(
      String wire,
      String deploymentKind,
      boolean directWrite,
      boolean requiresStaging,
      boolean requiresRestart) {
    this.wire = wire;
    this.deploymentKind = deploymentKind;
    this.directWrite = directWrite;
    this.requiresStaging = requiresStaging;
    this.requiresRestart = requiresRestart;
  }

  public String wire() {
    return wire;
  }

  public String deploymentKind() {
    return deploymentKind;
  }

  public boolean directWrite() {
    return directWrite;
  }

  public boolean requiresStaging() {
    return requiresStaging;
  }

  public boolean requiresRestart() {
    return requiresRestart;
  }

  public static BundleOperationKind parse(String value) {
    for (BundleOperationKind kind : values()) {
      if (kind.wire.equals(value)) {
        return kind;
      }
    }
    return null;
  }
}
