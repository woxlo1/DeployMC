package io.github.woxlo1.deploymc.core.bundle;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentHash;
import io.github.woxlo1.deploymc.core.deploy.DeploymentOperation;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Fully resolved bundle with no target write performed. */
public final class BundlePlan {

  private final BundleManifest manifest;
  private final List<BundlePlannedOperation> operations;

  BundlePlan(BundleManifest manifest, List<BundlePlannedOperation> operations) {
    this.manifest = manifest;
    this.operations =
        Collections.unmodifiableList(new ArrayList<BundlePlannedOperation>(operations));
  }

  public BundleManifest manifest() {
    return manifest;
  }

  public List<BundlePlannedOperation> operations() {
    return operations;
  }

  public boolean requiresRestart() {
    for (BundlePlannedOperation operation : operations) {
      if (operation.operation().kind().requiresRestart()) {
        return true;
      }
    }
    return false;
  }

  public boolean hasDirectWrites() {
    for (BundlePlannedOperation operation : operations) {
      if (operation.operation().kind().directWrite()) {
        return true;
      }
    }
    return false;
  }

  public List<DeploymentOperation> deploymentManifest(Object resolverIdentity)
      throws DeploymentException {
    List<DeploymentOperation> result = new ArrayList<DeploymentOperation>();
    for (BundlePlannedOperation planned : operations) {
      BundleOperation operation = planned.operation();
      String digest =
          operation.declaredSha256() == null
              ? DeploymentHash.sha256Hex(new byte[0])
              : operation.declaredSha256();
      result.add(
          DeploymentOperation.of(
              planned.target(),
              resolverIdentity,
              operation.kind().deploymentKind(),
              "bundle-" + operation.index(),
              digest,
              true));
    }
    return result;
  }
}
