package io.github.woxlo1.deploymc.core.deploy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Host-created deployment request with only pre-validated inputs. */
public final class DeploymentBeginRequest {

  private final String idempotencyKey;
  private final String idempotencyFingerprint;
  private final String requester;
  private final DeploymentSource source;
  private final List<DeploymentOperation> manifest;

  private DeploymentBeginRequest(Builder builder) throws DeploymentException {
    this.idempotencyKey = requireKey(builder.idempotencyKey);
    this.idempotencyFingerprint = requireFingerprint(builder.idempotencyFingerprint);
    this.requester = requireText(builder.requester, 1, 256, "requester");
    if (builder.source == null) {
      throw new DeploymentException(
          DeploymentException.Reason.INVALID_REQUEST, "deployment source is null");
    }
    this.source = builder.source;
    if (builder.manifest == null || builder.manifest.isEmpty() || builder.manifest.size() > 1000) {
      throw new DeploymentException(
          DeploymentException.Reason.INVALID_REQUEST, "deployment manifest size");
    }
    List<DeploymentOperation> copied = new ArrayList<DeploymentOperation>();
    for (DeploymentOperation operation : builder.manifest) {
      if (operation == null) {
        throw new DeploymentException(
            DeploymentException.Reason.INVALID_REQUEST, "deployment manifest operation");
      }
      copied.add(operation);
    }
    this.manifest = Collections.unmodifiableList(copied);
  }

  public static Builder builder() {
    return new Builder();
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

  public List<DeploymentOperation> manifest() {
    return manifest;
  }

  private static String requireKey(String key) throws DeploymentException {
    if (key == null || key.isEmpty() || key.length() > 128 || !key.matches("[A-Za-z0-9._:-]+")) {
      throw new DeploymentException(DeploymentException.Reason.IDEMPOTENCY_CONFLICT);
    }
    return key;
  }

  private static String requireFingerprint(String fingerprint) throws DeploymentException {
    if (!DeploymentHash.isLowerHex64(fingerprint)) {
      throw new DeploymentException(DeploymentException.Reason.IDEMPOTENCY_CONFLICT);
    }
    return fingerprint;
  }

  private static String requireText(String value, int minimum, int maximum, String name)
      throws DeploymentException {
    if (value == null || value.length() < minimum || value.length() > maximum) {
      throw new DeploymentException(
          DeploymentException.Reason.INVALID_REQUEST, "deployment " + name + " is out of bounds");
    }
    for (int index = 0; index < value.length(); index++) {
      char character = value.charAt(index);
      if ((character < 0x20 && character != '\t') || character == 0x7f) {
        throw new DeploymentException(
            DeploymentException.Reason.INVALID_REQUEST, "deployment " + name + " has a control");
      }
    }
    return value;
  }

  /** Builder for a host-created deployment request. */
  public static final class Builder {
    private String idempotencyKey;
    private String idempotencyFingerprint;
    private String requester;
    private DeploymentSource source;
    private List<DeploymentOperation> manifest;

    private Builder() {}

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

    public Builder manifest(List<DeploymentOperation> value) {
      this.manifest = value;
      return this;
    }

    public DeploymentBeginRequest build() throws DeploymentException {
      return new DeploymentBeginRequest(this);
    }
  }
}
