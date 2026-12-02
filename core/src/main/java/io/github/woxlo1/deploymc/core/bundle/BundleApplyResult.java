package io.github.woxlo1.deploymc.core.bundle;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Partial or complete apply observations plus the first fail-closed failure. */
public final class BundleApplyResult {

  private final List<BundleObservation> observations;
  private final DeploymentException failure;

  BundleApplyResult(List<BundleObservation> observations, DeploymentException failure) {
    this.observations =
        Collections.unmodifiableList(new ArrayList<BundleObservation>(observations));
    this.failure = failure;
  }

  public List<BundleObservation> observations() {
    return observations;
  }

  public DeploymentException failure() {
    return failure;
  }
}
