package io.github.woxlo1.deploymc.core.staging;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import java.util.Objects;

/** Immutable host observation used by the closed application decision table. */
public final class ApplicationObservation {

  private final TargetLoadState loaded;
  private final CapabilityState updateFolder;
  private final CapabilityState restartTimeSwap;
  private final CapabilityState directReplace;

  private ApplicationObservation(
      TargetLoadState loaded,
      CapabilityState updateFolder,
      CapabilityState restartTimeSwap,
      CapabilityState directReplace) {
    this.loaded = loaded;
    this.updateFolder = updateFolder;
    this.restartTimeSwap = restartTimeSwap;
    this.directReplace = directReplace;
  }

  public static ApplicationObservation of(
      TargetLoadState loaded,
      CapabilityState updateFolder,
      CapabilityState restartTimeSwap,
      CapabilityState directReplace)
      throws DeploymentException {
    if (loaded == null
        || updateFolder == null
        || restartTimeSwap == null
        || directReplace == null) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, "application observation");
    }
    return new ApplicationObservation(loaded, updateFolder, restartTimeSwap, directReplace);
  }

  public TargetLoadState loaded() {
    return loaded;
  }

  public CapabilityState updateFolder() {
    return updateFolder;
  }

  public CapabilityState restartTimeSwap() {
    return restartTimeSwap;
  }

  public CapabilityState directReplace() {
    return directReplace;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof ApplicationObservation)) {
      return false;
    }
    ApplicationObservation that = (ApplicationObservation) other;
    return loaded == that.loaded
        && updateFolder == that.updateFolder
        && restartTimeSwap == that.restartTimeSwap
        && directReplace == that.directReplace;
  }

  @Override
  public int hashCode() {
    return Objects.hash(loaded, updateFolder, restartTimeSwap, directReplace);
  }

  @Override
  public String toString() {
    return "ApplicationObservation{loaded="
        + loaded.wire()
        + ", update-folder="
        + updateFolder.wire()
        + ", restart-time-swap="
        + restartTimeSwap.wire()
        + ", direct-replace="
        + directReplace.wire()
        + "}";
  }
}
