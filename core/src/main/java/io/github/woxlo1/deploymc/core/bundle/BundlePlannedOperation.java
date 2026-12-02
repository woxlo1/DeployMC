package io.github.woxlo1.deploymc.core.bundle;

import io.github.woxlo1.deploymc.core.sandbox.SandboxPath;

/** One operation whose target has already passed host sandbox resolution. */
public final class BundlePlannedOperation {

  private final BundleOperation operation;
  private final SandboxPath target;
  private final byte[] artifact;

  BundlePlannedOperation(BundleOperation operation, SandboxPath target, byte[] artifact) {
    this.operation = operation;
    this.target = target;
    this.artifact = artifact == null ? null : artifact.clone();
  }

  public BundleOperation operation() {
    return operation;
  }

  public SandboxPath target() {
    return target;
  }

  public byte[] artifact() {
    return artifact == null ? null : artifact.clone();
  }

  public String targetPath() {
    return target.relativePath();
  }
}
