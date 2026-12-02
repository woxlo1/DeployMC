package io.github.woxlo1.deploymc.core.bundle;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.files.FileInfo;
import io.github.woxlo1.deploymc.core.files.FileOperationException;
import io.github.woxlo1.deploymc.core.files.FileOperationsService;
import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxPath;
import io.github.woxlo1.deploymc.core.sandbox.SandboxRejectionException;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Resolves every bundle target before any snapshot or target write. */
public final class BundlePlanner {

  private BundlePlanner() {}

  public static BundlePlan plan(
      BundleRequest request, SandboxResolver targetResolver, FileOperationsService files)
      throws DeploymentException {
    if (request == null || targetResolver == null || files == null) {
      throw BundleLimits.invalid("bundle planning input");
    }
    Map<Integer, byte[]> artifacts =
        BundleVerifier.verifyArtifacts(request.manifest(), request.artifacts());
    Object identity = targetResolver.rootIdentity();
    List<SandboxPath> dataFolders = new ArrayList<SandboxPath>();
    for (SandboxPath folder : request.dataFolders()) {
      if (!folder.belongsTo(identity)) {
        throw BundleLimits.conflict("data folder resolver identity");
      }
      dataFolders.add(folder);
    }

    Set<String> seen = new HashSet<String>();
    List<BundlePlannedOperation> planned = new ArrayList<BundlePlannedOperation>();
    for (BundleOperation operation : request.manifest().operations()) {
      SandboxPath target;
      try {
        target = targetResolver.resolve(operation.target(), SandboxAccessMode.WRITE);
      } catch (SandboxRejectionException rejected) {
        throw new DeploymentException(
            DeploymentException.Reason.BUNDLE_CONFLICT, rejected, operation.target());
      }
      if (!seen.add(target.relativePath())) {
        throw BundleLimits.conflict("duplicate target " + target.relativePath());
      }
      for (SandboxPath folder : dataFolders) {
        if (overlaps(target.absolutePath(), folder.absolutePath())) {
          throw BundleLimits.conflict("data folder target " + target.relativePath());
        }
      }
      checkTarget(operation, target, files);
      byte[] content =
          operation.kind().requiresStaging()
              ? artifacts.get(Integer.valueOf(operation.index()))
              : null;
      planned.add(new BundlePlannedOperation(operation, target, content));
    }
    return new BundlePlan(request.manifest(), planned);
  }

  private static void checkTarget(
      BundleOperation operation, SandboxPath target, FileOperationsService files)
      throws DeploymentException {
    FileInfo info;
    try {
      info = files.stat(target.relativePath());
    } catch (FileOperationException failure) {
      if (failure.reason() != FileOperationException.Reason.NOT_FOUND) {
        throw new DeploymentException(
            DeploymentException.Reason.BUNDLE_CONFLICT, failure, target.relativePath());
      }
      info = null;
    }
    if (info != null && info.directory()) {
      throw BundleLimits.conflict("directory target " + target.relativePath());
    }
    if (operation.kind() == BundleOperationKind.CREATE_FILE) {
      if (info != null) {
        throw BundleLimits.conflict("create target exists " + target.relativePath());
      }
      return;
    }
    if (operation.kind() == BundleOperationKind.REPLACE_FILE
        || operation.kind() == BundleOperationKind.DELETE_FILE) {
      if (info == null) {
        throw BundleLimits.conflict("missing target " + target.relativePath());
      }
    }
    if (operation.expectedRevision() != null && info != null) {
      if (info.revision() == null || !operation.expectedRevision().equals(info.revision())) {
        throw BundleLimits.conflict("expected revision " + target.relativePath());
      }
    }
  }

  private static boolean overlaps(Path target, Path folder) {
    return target.equals(folder) || target.startsWith(folder) || folder.startsWith(target);
  }
}
