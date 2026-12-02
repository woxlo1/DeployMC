package io.github.woxlo1.deploymc.core.bundle;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;

/** One uploaded artifact addressed by its manifest index. */
public final class BundleArtifact {

  private final int index;
  private final byte[] content;

  private BundleArtifact(int index, byte[] content) {
    this.index = index;
    this.content = content.clone();
  }

  public static BundleArtifact of(int index, byte[] content) throws DeploymentException {
    if (index < 0 || index >= BundleLimits.MAX_OPERATIONS || content == null) {
      throw BundleLimits.invalid("artifact index or bytes");
    }
    if (content.length > BundleLimits.MAX_ARTIFACT_BYTES) {
      throw BundleLimits.invalid("artifact byte count " + content.length);
    }
    return new BundleArtifact(index, content);
  }

  public int index() {
    return index;
  }

  public byte[] content() {
    return content.clone();
  }
}
