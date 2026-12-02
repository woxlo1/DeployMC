package io.github.woxlo1.deploymc.core.bundle;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentHash;
import io.github.woxlo1.deploymc.core.files.DeleteRequest;
import io.github.woxlo1.deploymc.core.files.FileContent;
import io.github.woxlo1.deploymc.core.files.FileInfo;
import io.github.woxlo1.deploymc.core.files.FileOperationException;
import io.github.woxlo1.deploymc.core.files.FileOperationsService;
import io.github.woxlo1.deploymc.core.files.ReadRange;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Applies resolved operations in manifest order and records what was observed. */
public final class BundleApplicationHandler {

  private final FileOperationsService files;

  public BundleApplicationHandler(FileOperationsService files) {
    if (files == null) {
      throw new IllegalArgumentException("files");
    }
    this.files = files;
  }

  public BundleApplyResult apply(BundlePlan plan, Map<String, String> preApplyRevisions) {
    List<BundleObservation> observations = new ArrayList<BundleObservation>();
    if (plan == null || preApplyRevisions == null) {
      return new BundleApplyResult(observations, BundleLimits.notAtomic("bundle apply input"));
    }
    for (BundlePlannedOperation planned : plan.operations()) {
      try {
        observations.add(applyOne(planned, preApplyRevisions));
      } catch (DeploymentException failure) {
        return new BundleApplyResult(observations, failure);
      }
    }
    return new BundleApplyResult(observations, null);
  }

  private BundleObservation applyOne(
      BundlePlannedOperation planned, Map<String, String> preApplyRevisions)
      throws DeploymentException {
    BundleOperation operation = planned.operation();
    String path = planned.targetPath();
    switch (operation.kind()) {
      case CREATE_FILE:
        try {
          files.create(path, planned.artifact());
        } catch (FileOperationException failure) {
          throw mapFailure(failure, path);
        }
        return BundleObservation.applied(
            operation.index(), path, operation.kind(), readBack(path, operation.declaredSha256()));
      case REPLACE_FILE:
        try {
          files.write(path, planned.artifact(), expectedRevision(planned, preApplyRevisions));
        } catch (FileOperationException failure) {
          throw mapFailure(failure, path);
        }
        return BundleObservation.applied(
            operation.index(), path, operation.kind(), readBack(path, operation.declaredSha256()));
      case DELETE_FILE:
        try {
          files.delete(path, DeleteRequest.single(expectedRevision(planned, preApplyRevisions)));
          requireAbsent(path);
        } catch (FileOperationException failure) {
          throw mapFailure(failure, path);
        }
        return BundleObservation.deleted(operation.index(), path, operation.kind());
      case UPDATE_FOLDER_PLUGIN:
        return BundleObservation.staged(
            operation.index(), path, operation.kind(), operation.declaredSha256());
      default:
        throw BundleLimits.notAtomic("unknown bundle operation kind");
    }
  }

  private String expectedRevision(
      BundlePlannedOperation planned, Map<String, String> preApplyRevisions)
      throws DeploymentException {
    BundleOperation operation = planned.operation();
    String expected =
        operation.expectedRevision() == null
            ? preApplyRevisions.get(planned.targetPath())
            : operation.expectedRevision();
    if (expected == null) {
      throw BundleLimits.conflict("missing expected revision " + planned.targetPath());
    }
    return expected;
  }

  private String readBack(String path, String expectedSha256) throws DeploymentException {
    try {
      FileContent content = files.read(path, ReadRange.full());
      String observed = DeploymentHash.sha256Hex(content.content());
      if (!expectedSha256.equals(observed)) {
        throw BundleLimits.notAtomic("applied digest " + path);
      }
      return observed;
    } catch (FileOperationException failure) {
      throw mapFailure(failure, path);
    }
  }

  private void requireAbsent(String path) throws DeploymentException {
    try {
      FileInfo info = files.stat(path);
      if (info != null) {
        throw BundleLimits.notAtomic("deleted target still exists " + path);
      }
    } catch (FileOperationException failure) {
      if (failure.reason() != FileOperationException.Reason.NOT_FOUND) {
        throw mapFailure(failure, path);
      }
    }
  }

  private static DeploymentException mapFailure(FileOperationException failure, String path) {
    switch (failure.reason()) {
      case ALREADY_EXISTS:
      case NOT_FOUND:
      case PROTECTED:
      case PATH_REJECTED:
      case PRECONDITION_REQUIRED:
      case REVISION_CONFLICT:
        return new DeploymentException(DeploymentException.Reason.BUNDLE_CONFLICT, failure, path);
      default:
        return new DeploymentException(DeploymentException.Reason.BUNDLE_NOT_ATOMIC, failure, path);
    }
  }
}
