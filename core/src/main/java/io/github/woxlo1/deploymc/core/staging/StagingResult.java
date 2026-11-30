package io.github.woxlo1.deploymc.core.staging;

/** Outcome of a staging operation. This is never an applied-success claim. */
public final class StagingResult {

  private final StagingManifest manifest;
  private final StagingArtifact artifact;
  private final ApplicationStrategy strategy;

  StagingResult(StagingManifest manifest, StagingArtifact artifact, ApplicationStrategy strategy) {
    this.manifest = manifest;
    this.artifact = artifact;
    this.strategy = strategy;
  }

  public StagingManifest manifest() {
    return manifest;
  }

  public StagingArtifact artifact() {
    return artifact;
  }

  public ApplicationStrategy strategy() {
    return strategy;
  }
}
