package io.github.woxlo1.deploymc.core.deploy;

import io.github.woxlo1.deploymc.core.sandbox.SandboxPath;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One bounded manifest operation whose path was validated by the sandbox resolver. */
public final class DeploymentOperation {

  private final String path;
  private final String kind;
  private final String artifactId;
  private final String expectedSha256;
  private final boolean idempotent;
  private final Object sandboxIdentity;

  private DeploymentOperation(
      String path,
      String kind,
      String artifactId,
      String expectedSha256,
      boolean idempotent,
      Object sandboxIdentity) {
    this.path = path;
    this.kind = kind;
    this.artifactId = artifactId;
    this.expectedSha256 = expectedSha256;
    this.idempotent = idempotent;
    this.sandboxIdentity = sandboxIdentity;
  }

  public static DeploymentOperation of(
      SandboxPath path,
      Object resolverIdentity,
      String kind,
      String artifactId,
      String expectedSha256,
      boolean idempotent) {
    if (path == null || resolverIdentity == null || !path.belongsTo(resolverIdentity)) {
      throw new IllegalArgumentException("manifest path was not issued by this resolver");
    }
    String relative = path.relativePath();
    requireRelativePath(relative);
    requireKind(kind);
    requireBounded(artifactId, 1, 256, "artifactId");
    if (!DeploymentHash.isLowerHex64(expectedSha256)) {
      throw new IllegalArgumentException("invalid manifest artifact digest");
    }
    return new DeploymentOperation(
        relative, kind, artifactId, expectedSha256, idempotent, resolverIdentity);
  }

  static Map<String, Object> toJsonObject(DeploymentOperation operation) {
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    values.put("path", operation.path);
    values.put("kind", operation.kind);
    values.put("artifactId", operation.artifactId);
    values.put("expectedSha256", operation.expectedSha256);
    values.put("idempotent", Boolean.valueOf(operation.idempotent));
    return values;
  }

  static DeploymentOperation fromJsonObject(Object raw) {
    Map<String, Object> values = requireObject(raw);
    if (values.size() != 5) {
      throw new IllegalArgumentException("invalid manifest operation keys");
    }
    String path = requireString(values, "path", 1, 4096);
    requireRelativePath(path);
    String kind = requireString(values, "kind", 1, 64);
    requireKind(kind);
    String artifactId = requireString(values, "artifactId", 1, 256);
    String digest = requireString(values, "expectedSha256", 64, 64);
    if (!DeploymentHash.isLowerHex64(digest)) {
      throw new IllegalArgumentException("invalid manifest artifact digest");
    }
    if (!(values.get("idempotent") instanceof Boolean)) {
      throw new IllegalArgumentException("invalid manifest idempotency flag");
    }
    return new DeploymentOperation(
        path, kind, artifactId, digest, ((Boolean) values.get("idempotent")).booleanValue(), null);
  }

  static List<Map<String, Object>> toJsonObjects(List<DeploymentOperation> operations) {
    List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
    for (DeploymentOperation operation : operations) {
      result.add(toJsonObject(operation));
    }
    return result;
  }

  public static List<DeploymentOperation> fromJsonObjects(Object raw) {
    if (!(raw instanceof List)) {
      throw new IllegalArgumentException("manifest is not an array");
    }
    List<?> entries = (List<?>) raw;
    if (entries.isEmpty() || entries.size() > 1000) {
      throw new IllegalArgumentException("manifest size is out of bounds");
    }
    List<DeploymentOperation> result = new ArrayList<DeploymentOperation>();
    for (Object entry : entries) {
      result.add(fromJsonObject(entry));
    }
    return Collections.unmodifiableList(result);
  }

  public String path() {
    return path;
  }

  public String kind() {
    return kind;
  }

  public String artifactId() {
    return artifactId;
  }

  public String expectedSha256() {
    return expectedSha256;
  }

  public boolean idempotent() {
    return idempotent;
  }

  boolean belongsTo(Object identity) {
    return sandboxIdentity == identity;
  }

  static void requireRelativePath(String path) {
    requireBounded(path, 1, 4096, "path");
    if (path.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 4096) {
      throw new IllegalArgumentException("invalid sandbox-relative path");
    }
    if (path.charAt(0) == '/'
        || path.indexOf('\\') >= 0
        || !Normalizer.isNormalized(path, Normalizer.Form.NFC)) {
      throw new IllegalArgumentException("invalid sandbox-relative path");
    }
    for (int index = 0; index < path.length(); index++) {
      char character = path.charAt(index);
      if (character <= 0x20 || character == 0x7f) {
        throw new IllegalArgumentException("invalid sandbox-relative path");
      }
    }
    for (String segment : path.split("/")) {
      if (segment.equals("..") || segment.equals(".") || segment.isEmpty()) {
        throw new IllegalArgumentException("invalid sandbox-relative path");
      }
    }
  }

  private static void requireKind(String kind) {
    requireBounded(kind, 1, 64, "kind");
    char first = kind.charAt(0);
    if (first < 'a' || first > 'z') {
      throw new IllegalArgumentException("invalid manifest kind");
    }
    for (int index = 1; index < kind.length(); index++) {
      char character = kind.charAt(index);
      boolean valid =
          (character >= 'a' && character <= 'z')
              || (character >= '0' && character <= '9')
              || character == '-';
      if (!valid) {
        throw new IllegalArgumentException("invalid manifest kind");
      }
    }
  }

  private static String requireString(
      Map<String, Object> values, String key, int minimum, int maximum) {
    Object value = values.get(key);
    if (!(value instanceof String)) {
      throw new IllegalArgumentException("invalid manifest " + key);
    }
    String text = (String) value;
    requireBounded(text, minimum, maximum, key);
    return text;
  }

  private static void requireBounded(String value, int minimum, int maximum, String name) {
    if (value == null || value.length() < minimum || value.length() > maximum) {
      throw new IllegalArgumentException("invalid manifest " + name);
    }
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> requireObject(Object raw) {
    if (!(raw instanceof Map)) {
      throw new IllegalArgumentException("manifest operation is not an object");
    }
    return (Map<String, Object>) raw;
  }
}
