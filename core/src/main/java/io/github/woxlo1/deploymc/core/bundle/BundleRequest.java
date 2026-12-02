package io.github.woxlo1.deploymc.core.bundle;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentHash;
import io.github.woxlo1.deploymc.core.deploy.DeploymentSource;
import io.github.woxlo1.deploymc.core.sandbox.SandboxPath;
import io.github.woxlo1.deploymc.core.staging.ApplicationObservation;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Host-created bundle request. Manifest text is never converted into a path here. */
public final class BundleRequest {

  private final BundleManifest manifest;
  private final Map<Integer, byte[]> artifacts;
  private final List<SandboxPath> dataFolders;
  private final ApplicationObservation application;
  private final String idempotencyKey;
  private final String idempotencyFingerprint;
  private final String requester;
  private final DeploymentSource source;

  private BundleRequest(Builder builder) throws DeploymentException {
    if (builder.manifest == null) {
      throw BundleLimits.invalid("bundle request");
    }
    this.manifest = builder.manifest;
    Map<Integer, byte[]> copied = new LinkedHashMap<Integer, byte[]>();
    List<BundleArtifact> artifacts =
        builder.artifacts == null ? Collections.<BundleArtifact>emptyList() : builder.artifacts;
    for (BundleArtifact artifact : artifacts) {
      if (artifact == null || copied.containsKey(Integer.valueOf(artifact.index()))) {
        throw BundleLimits.invalid("bundle artifact index");
      }
      copied.put(Integer.valueOf(artifact.index()), artifact.content());
    }
    this.artifacts = Collections.unmodifiableMap(copied);
    List<SandboxPath> folders = new ArrayList<SandboxPath>();
    if (builder.dataFolders != null) {
      for (SandboxPath folder : builder.dataFolders) {
        if (folder == null) {
          throw BundleLimits.invalid("bundle data folder");
        }
        folders.add(folder);
      }
    }
    this.dataFolders = Collections.unmodifiableList(folders);
    this.application = builder.application;
    if (builder.idempotencyKey == null
        || builder.idempotencyKey.isEmpty()
        || builder.idempotencyKey.length() > 128
        || !builder.idempotencyKey.matches("[A-Za-z0-9._:-]+")) {
      throw BundleLimits.invalid("bundle idempotency key");
    }
    if (!DeploymentHash.isLowerHex64(builder.idempotencyFingerprint)) {
      throw BundleLimits.invalid("bundle idempotency fingerprint");
    }
    if (builder.requester == null
        || builder.requester.isEmpty()
        || builder.requester.length() > 256) {
      throw BundleLimits.invalid("bundle requester");
    }
    if (builder.source != DeploymentSource.CLI && builder.source != DeploymentSource.ACTION) {
      throw BundleLimits.invalid("bundle source");
    }
    this.idempotencyKey = builder.idempotencyKey;
    this.idempotencyFingerprint = builder.idempotencyFingerprint;
    this.requester = builder.requester;
    this.source = builder.source;
  }

  public static Builder builder() {
    return new Builder();
  }

  public BundleManifest manifest() {
    return manifest;
  }

  public Map<Integer, byte[]> artifacts() {
    return artifacts;
  }

  public List<SandboxPath> dataFolders() {
    return dataFolders;
  }

  public ApplicationObservation application() {
    return application;
  }

  public String idempotencyKey() {
    return idempotencyKey;
  }

  public String idempotencyFingerprint() {
    return idempotencyFingerprint;
  }

  public String requester() {
    return requester;
  }

  public DeploymentSource source() {
    return source;
  }

  /** Builder for a host-created bundle request. */
  public static final class Builder {
    private BundleManifest manifest;
    private List<BundleArtifact> artifacts;
    private Collection<SandboxPath> dataFolders;
    private ApplicationObservation application;
    private String idempotencyKey;
    private String idempotencyFingerprint;
    private String requester;
    private DeploymentSource source;

    private Builder() {}

    public Builder manifest(BundleManifest value) {
      this.manifest = value;
      return this;
    }

    public Builder artifacts(Collection<BundleArtifact> value) {
      this.artifacts = value == null ? null : new ArrayList<BundleArtifact>(value);
      return this;
    }

    public Builder dataFolders(Collection<SandboxPath> value) {
      this.dataFolders = value;
      return this;
    }

    public Builder application(ApplicationObservation value) {
      this.application = value;
      return this;
    }

    public Builder idempotencyKey(String value) {
      this.idempotencyKey = value;
      return this;
    }

    public Builder idempotencyFingerprint(String value) {
      this.idempotencyFingerprint = value;
      return this;
    }

    public Builder requester(String value) {
      this.requester = value;
      return this;
    }

    public Builder source(DeploymentSource value) {
      this.source = value;
      return this;
    }

    public BundleRequest build() throws DeploymentException {
      return new BundleRequest(this);
    }
  }
}
