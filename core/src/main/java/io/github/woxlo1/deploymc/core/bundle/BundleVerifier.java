package io.github.woxlo1.deploymc.core.bundle;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentHash;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Digest, byte-count, and applied-observation checks for a bundle. */
public final class BundleVerifier {

  private BundleVerifier() {}

  public static Map<Integer, byte[]> verifyArtifacts(
      BundleManifest manifest, Map<Integer, byte[]> artifacts) throws DeploymentException {
    if (manifest == null || artifacts == null) {
      throw BundleLimits.invalid("bundle artifact verification");
    }
    Set<Integer> expected = new HashSet<Integer>();
    for (BundleOperation operation : manifest.operations()) {
      if (operation.kind().requiresStaging()) {
        expected.add(Integer.valueOf(operation.index()));
      }
    }
    if (!expected.equals(artifacts.keySet())) {
      throw BundleLimits.invalid("bundle artifact set");
    }
    Map<Integer, byte[]> verified = new LinkedHashMap<Integer, byte[]>();
    for (BundleOperation operation : manifest.operations()) {
      if (!operation.kind().requiresStaging()) {
        continue;
      }
      byte[] content = artifacts.get(Integer.valueOf(operation.index()));
      if (content == null || content.length != operation.byteCount().longValue()) {
        throw BundleLimits.invalid("bundle artifact byte count");
      }
      String digest = DeploymentHash.sha256Hex(content);
      if (!digest.equals(operation.declaredSha256())) {
        throw new DeploymentException(DeploymentException.Reason.HASH_MISMATCH, "bundle upload");
      }
      verified.put(Integer.valueOf(operation.index()), content.clone());
    }
    return Collections.unmodifiableMap(verified);
  }

  public static void verifyApplied(BundlePlan plan, List<BundleObservation> observations)
      throws DeploymentException {
    if (plan == null || observations == null || observations.size() != plan.operations().size()) {
      throw BundleLimits.notAtomic("bundle observation count");
    }
    Map<Integer, BundleObservation> byIndex = new HashMap<Integer, BundleObservation>();
    for (BundleObservation observation : observations) {
      if (observation == null
          || byIndex.put(Integer.valueOf(observation.index()), observation) != null) {
        throw BundleLimits.notAtomic("bundle observation index");
      }
    }
    for (BundlePlannedOperation planned : plan.operations()) {
      BundleOperation operation = planned.operation();
      BundleObservation observation = byIndex.get(Integer.valueOf(operation.index()));
      if (observation == null
          || !observation.path().equals(planned.targetPath())
          || observation.kind() != operation.kind()) {
        throw BundleLimits.notAtomic("bundle observation mismatch");
      }
      if (operation.kind() == BundleOperationKind.DELETE_FILE) {
        if (observation.status() != BundleObservation.Status.DELETED
            || observation.sha256() != null) {
          throw BundleLimits.notAtomic("bundle deletion marker");
        }
      } else if (operation.kind() == BundleOperationKind.UPDATE_FOLDER_PLUGIN) {
        if (observation.status() != BundleObservation.Status.STAGED
            || !operation.declaredSha256().equals(observation.sha256())) {
          throw BundleLimits.notAtomic("bundle restart handoff");
        }
      } else if (observation.status() != BundleObservation.Status.APPLIED
          || !operation.declaredSha256().equals(observation.sha256())) {
        throw BundleLimits.notAtomic("bundle applied digest");
      }
    }
  }
}
