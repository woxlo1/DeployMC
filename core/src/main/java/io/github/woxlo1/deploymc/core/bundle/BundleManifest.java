package io.github.woxlo1.deploymc.core.bundle;

import io.github.woxlo1.deploymc.core.audit.AuditJson;
import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Strict canonical {@code deploymc-bundle.json} parser. */
public final class BundleManifest {

  public static final String FILE_NAME = "deploymc-bundle.json";

  private static final Set<String> TOP_KEYS =
      keys("version", "deploymentId", "createdAt", "operations", "healthChecks");

  private final long version;
  private final String deploymentId;
  private final Instant createdAt;
  private final List<BundleOperation> operations;
  private final List<BundleHealthCheck> healthChecks;

  private BundleManifest(
      long version,
      String deploymentId,
      Instant createdAt,
      List<BundleOperation> operations,
      List<BundleHealthCheck> healthChecks) {
    this.version = version;
    this.deploymentId = deploymentId;
    this.createdAt = createdAt;
    this.operations = operations;
    this.healthChecks = healthChecks;
  }

  public static BundleManifest parse(byte[] canonicalJson) throws DeploymentException {
    if (canonicalJson == null) {
      throw BundleLimits.invalid("manifest is missing");
    }
    BundleLimits.validateManifestSize(canonicalJson.length);
    String source;
    try {
      source = strictDecode(canonicalJson);
    } catch (CharacterCodingException invalid) {
      throw BundleLimits.invalid("manifest is not valid UTF-8");
    }
    try {
      Map<String, Object> values = AuditJson.parseObject(source);
      BundleManifest manifest = fromValues(values);
      if (!source.equals(AuditJson.canonical(values))) {
        throw new IllegalArgumentException("manifest is not canonical");
      }
      return manifest;
    } catch (DeploymentException failure) {
      throw failure;
    } catch (RuntimeException invalid) {
      throw new DeploymentException(DeploymentException.Reason.BUNDLE_INVALID, invalid, "manifest");
    }
  }

  public long version() {
    return version;
  }

  public String deploymentId() {
    return deploymentId;
  }

  public Instant createdAt() {
    return createdAt;
  }

  public List<BundleOperation> operations() {
    return operations;
  }

  public List<BundleHealthCheck> healthChecks() {
    return healthChecks;
  }

  private static BundleManifest fromValues(Map<String, Object> values) throws DeploymentException {
    if (!TOP_KEYS.equals(values.keySet())) {
      throw BundleLimits.invalid("manifest keys");
    }
    Object rawVersion = values.get("version");
    if (!(rawVersion instanceof Long) || ((Long) rawVersion).longValue() != 1L) {
      throw BundleLimits.invalid("manifest version");
    }
    String deploymentId = BundleLimits.validateDeploymentId(string(values, "deploymentId"));
    Instant createdAt = timestamp(values.get("createdAt"));
    List<BundleOperation> operations = operations(values.get("operations"));
    List<BundleHealthCheck> healthChecks = healthChecks(values.get("healthChecks"));
    return new BundleManifest(1L, deploymentId, createdAt, operations, healthChecks);
  }

  private static List<BundleOperation> operations(Object raw) throws DeploymentException {
    if (!(raw instanceof List)) {
      throw BundleLimits.invalid("manifest operations");
    }
    List<?> entries = (List<?>) raw;
    if (entries.isEmpty() || entries.size() > BundleLimits.MAX_OPERATIONS) {
      throw BundleLimits.invalid("manifest operation count");
    }
    Set<String> seen = new HashSet<String>();
    List<BundleOperation> result = new ArrayList<BundleOperation>();
    for (int position = 0; position < entries.size(); position++) {
      Object entry = entries.get(position);
      if (!(entry instanceof Map)) {
        throw BundleLimits.invalid("manifest operation");
      }
      @SuppressWarnings("unchecked")
      Map<String, Object> operation = (Map<String, Object>) entry;
      Set<String> allowed =
          new HashSet<String>(
              Arrays.asList(
                  "index", "kind", "target", "declaredSha256", "byteCount", "expectedRevision"));
      for (String key : operation.keySet()) {
        if (!allowed.contains(key)) {
          throw BundleLimits.invalid("manifest operation key");
        }
      }
      Object rawIndex = operation.get("index");
      if (!(rawIndex instanceof Long)
          || ((Long) rawIndex).longValue() != (long) position
          || ((Long) rawIndex).longValue() >= BundleLimits.MAX_OPERATIONS) {
        throw BundleLimits.invalid("manifest operation index");
      }
      String kindText = string(operation, "kind");
      BundleOperationKind kind = BundleOperationKind.parse(kindText);
      if (kind == null) {
        throw BundleLimits.invalid("manifest operation kind");
      }
      String target = string(operation, "target");
      String declaredSha256 = null;
      Long byteCount = null;
      if (kind.requiresStaging()) {
        declaredSha256 = string(operation, "declaredSha256");
        Object rawByteCount = operation.get("byteCount");
        if (!(rawByteCount instanceof Long)
            || ((Long) rawByteCount).longValue() < 0L
            || ((Long) rawByteCount).longValue() > BundleLimits.MAX_ARTIFACT_BYTES) {
          throw BundleLimits.invalid("manifest operation byteCount");
        }
        byteCount = (Long) rawByteCount;
      } else if (operation.containsKey("declaredSha256") || operation.containsKey("byteCount")) {
        throw BundleLimits.invalid("delete operation artifact metadata");
      }
      String expectedRevision = null;
      if (operation.containsKey("expectedRevision")) {
        expectedRevision = string(operation, "expectedRevision");
      }
      if (!seen.add(target)) {
        throw BundleLimits.conflict("duplicate target " + target);
      }
      result.add(
          BundleOperation.of(position, kind, target, declaredSha256, byteCount, expectedRevision));
    }
    return Collections.unmodifiableList(result);
  }

  private static List<BundleHealthCheck> healthChecks(Object raw) throws DeploymentException {
    if (!(raw instanceof List)) {
      throw BundleLimits.invalid("manifest health checks");
    }
    List<?> entries = (List<?>) raw;
    if (entries.size() > BundleLimits.MAX_HEALTH_CHECKS) {
      throw BundleLimits.invalid("manifest health check count");
    }
    List<BundleHealthCheck> result = new ArrayList<BundleHealthCheck>();
    for (Object entry : entries) {
      if (!(entry instanceof Map)) {
        throw BundleLimits.invalid("manifest health check");
      }
      @SuppressWarnings("unchecked")
      Map<String, Object> check = (Map<String, Object>) entry;
      if (!keys("kind", "timeoutSeconds").equals(check.keySet())) {
        throw BundleLimits.invalid("manifest health check keys");
      }
      BundleHealthCheckKind kind = BundleHealthCheckKind.parse(string(check, "kind"));
      if (kind == null) {
        throw BundleLimits.invalid("manifest health check kind");
      }
      Object timeout = check.get("timeoutSeconds");
      if (!(timeout instanceof Long)
          || ((Long) timeout).longValue() < 0L
          || ((Long) timeout).longValue() > BundleLimits.MAX_HEALTH_CHECK_TIMEOUT_SECONDS) {
        throw BundleLimits.invalid("manifest health check timeout");
      }
      result.add(BundleHealthCheck.of(kind, ((Long) timeout).longValue()));
    }
    return Collections.unmodifiableList(result);
  }

  private static String string(Map<String, Object> values, String key) throws DeploymentException {
    Object value = values.get(key);
    if (!(value instanceof String)) {
      throw BundleLimits.invalid("manifest " + key);
    }
    return (String) value;
  }

  private static Instant timestamp(Object raw) throws DeploymentException {
    if (!(raw instanceof String) || !((String) raw).endsWith("Z") || ((String) raw).length() > 64) {
      throw BundleLimits.invalid("manifest createdAt");
    }
    try {
      return Instant.parse((String) raw);
    } catch (DateTimeParseException invalid) {
      throw new DeploymentException(
          DeploymentException.Reason.BUNDLE_INVALID, invalid, "manifest createdAt");
    }
  }

  private static String strictDecode(byte[] bytes) throws CharacterCodingException {
    CharsetDecoder decoder =
        StandardCharsets.UTF_8
            .newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT);
    return decoder.decode(ByteBuffer.wrap(bytes)).toString();
  }

  private static Set<String> keys(String... names) {
    return new HashSet<String>(Arrays.asList(names));
  }
}
