package io.github.woxlo1.deploymc.core.staging;

import io.github.woxlo1.deploymc.core.audit.AuditJson;
import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentJson;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Strict canonical JSON manifest for one staging transaction. */
public final class StagingManifest {

  private static final Set<String> TOP_KEYS =
      keys("artifacts", "createdAt", "deploymentId", "version");
  private static final Set<String> ARTIFACT_KEYS =
      keys("byteCount", "declaredSha256", "index", "stagedSha256", "target");

  private final String deploymentId;
  private final Instant createdAt;
  private final List<StagingArtifact> artifacts;

  private StagingManifest(String deploymentId, Instant createdAt, List<StagingArtifact> artifacts) {
    this.deploymentId = deploymentId;
    this.createdAt = createdAt;
    this.artifacts = Collections.unmodifiableList(new ArrayList<StagingArtifact>(artifacts));
  }

  public static StagingManifest create(
      String deploymentId, Instant createdAt, List<StagingArtifact> artifacts)
      throws DeploymentException {
    if (createdAt == null || artifacts == null) {
      throw new DeploymentException(DeploymentException.Reason.STAGING_INVALID, "manifest");
    }
    String id = StagingLimits.validateDeploymentId(deploymentId);
    List<StagingArtifact> ordered = orderedArtifacts(artifacts);
    StagingManifest manifest = new StagingManifest(id, createdAt, ordered);
    StagingLimits.validateManifestSize(manifest.toJsonBytes().length);
    return manifest;
  }

  public static StagingManifest parse(byte[] bytes) throws DeploymentException {
    if (bytes == null || bytes.length > StagingLimits.MAX_MANIFEST_BYTES) {
      throw new DeploymentException(DeploymentException.Reason.STAGING_INVALID, "manifest bytes");
    }
    String source;
    try {
      source =
          StandardCharsets.UTF_8
              .newDecoder()
              .onMalformedInput(CodingErrorAction.REPORT)
              .onUnmappableCharacter(CodingErrorAction.REPORT)
              .decode(ByteBuffer.wrap(bytes))
              .toString();
    } catch (CharacterCodingException invalid) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, invalid, "manifest encoding");
    }
    try {
      Map<String, Object> parsed = AuditJson.parseObject(source);
      if (!parsed.keySet().equals(TOP_KEYS)) {
        throw new IllegalArgumentException("unexpected manifest keys");
      }
      if (!source.equals(DeploymentJson.canonical(parsed))) {
        throw new IllegalArgumentException("non-canonical manifest");
      }
      if (!(parsed.get("version") instanceof Long)
          || ((Long) parsed.get("version")).longValue() != 1L) {
        throw new IllegalArgumentException("unsupported manifest version");
      }
      String deploymentId = string(parsed.get("deploymentId"));
      StagingLimits.validateDeploymentId(deploymentId);
      String createdValue = string(parsed.get("createdAt"));
      if (!createdValue.endsWith("Z")) {
        throw new IllegalArgumentException("manifest createdAt is not UTC");
      }
      Instant createdAt;
      try {
        createdAt = Instant.parse(createdValue);
      } catch (DateTimeParseException invalid) {
        throw new IllegalArgumentException("invalid manifest createdAt", invalid);
      }
      Object artifactsValue = parsed.get("artifacts");
      if (!(artifactsValue instanceof List)) {
        throw new IllegalArgumentException("manifest artifacts is not a list");
      }
      List<?> values = (List<?>) artifactsValue;
      StagingLimits.validateArtifactCount(values.size());
      List<StagingArtifact> artifacts = new ArrayList<StagingArtifact>();
      for (Object value : values) {
        artifacts.add(parseArtifact(value));
      }
      return new StagingManifest(deploymentId, createdAt, orderedArtifacts(artifacts));
    } catch (DeploymentException failure) {
      throw failure;
    } catch (RuntimeException invalid) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, invalid, "manifest");
    }
  }

  public String deploymentId() {
    return deploymentId;
  }

  public Instant createdAt() {
    return createdAt;
  }

  public List<StagingArtifact> artifacts() {
    return artifacts;
  }

  public StagingArtifact artifact(int index) {
    for (StagingArtifact artifact : artifacts) {
      if (artifact.index() == index) {
        return artifact;
      }
    }
    return null;
  }

  public StagingManifest withArtifact(StagingArtifact artifact) throws DeploymentException {
    if (artifact == null) {
      throw new DeploymentException(DeploymentException.Reason.STAGING_INVALID, "artifact");
    }
    if (artifact(artifact.index()) != null) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID,
          "duplicate artifact index " + artifact.index());
    }
    List<StagingArtifact> updated = new ArrayList<StagingArtifact>(artifacts);
    updated.add(artifact);
    return create(deploymentId, createdAt, updated);
  }

  public String toJson() {
    return DeploymentJson.canonical(values());
  }

  public byte[] toJsonBytes() {
    return toJson().getBytes(StandardCharsets.UTF_8);
  }

  private Map<String, Object> values() {
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    values.put("artifacts", artifactValues());
    values.put("createdAt", createdAt.toString());
    values.put("deploymentId", deploymentId);
    values.put("version", Long.valueOf(1));
    return values;
  }

  private List<Map<String, Object>> artifactValues() {
    List<Map<String, Object>> values = new ArrayList<Map<String, Object>>();
    for (StagingArtifact artifact : artifacts) {
      values.add(artifact.values());
    }
    return values;
  }

  private static StagingArtifact parseArtifact(Object value) throws DeploymentException {
    if (!(value instanceof Map)) {
      throw new DeploymentException(DeploymentException.Reason.STAGING_INVALID, "artifact entry");
    }
    Map<?, ?> map = (Map<?, ?>) value;
    if (map.size() != ARTIFACT_KEYS.size()) {
      throw new DeploymentException(DeploymentException.Reason.STAGING_INVALID, "artifact keys");
    }
    for (Object key : map.keySet()) {
      if (!(key instanceof String) || !ARTIFACT_KEYS.contains(key)) {
        throw new DeploymentException(DeploymentException.Reason.STAGING_INVALID, "artifact keys");
      }
    }
    int index = integer(map.get("index"), "artifact index");
    String target = string(map.get("target"));
    String declared = string(map.get("declaredSha256"));
    String staged = string(map.get("stagedSha256"));
    long byteCount = integer(map.get("byteCount"), "artifact byte count");
    return StagingArtifact.of(index, target, declared, staged, byteCount);
  }

  private static int integer(Object value, String name) throws DeploymentException {
    if (!(value instanceof Long)) {
      throw new DeploymentException(DeploymentException.Reason.STAGING_INVALID, name);
    }
    long number = ((Long) value).longValue();
    if (number < Integer.MIN_VALUE || number > Integer.MAX_VALUE) {
      throw new DeploymentException(DeploymentException.Reason.STAGING_INVALID, name);
    }
    return (int) number;
  }

  private static String string(Object value) throws DeploymentException {
    if (!(value instanceof String)) {
      throw new DeploymentException(DeploymentException.Reason.STAGING_INVALID, "manifest string");
    }
    return (String) value;
  }

  private static List<StagingArtifact> orderedArtifacts(List<StagingArtifact> artifacts)
      throws DeploymentException {
    StagingLimits.validateArtifactCount(artifacts.size());
    List<StagingArtifact> ordered = new ArrayList<StagingArtifact>(artifacts);
    Set<Integer> indexes = new HashSet<Integer>();
    for (StagingArtifact artifact : ordered) {
      if (artifact == null || !indexes.add(Integer.valueOf(artifact.index()))) {
        throw new DeploymentException(DeploymentException.Reason.STAGING_INVALID, "artifact index");
      }
    }
    Collections.sort(ordered, (left, right) -> Integer.compare(left.index(), right.index()));
    return ordered;
  }

  private static Set<String> keys(String... values) {
    return Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(values)));
  }
}
