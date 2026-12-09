package io.github.woxlo1.deploymc.core.deploy;

import io.github.woxlo1.deploymc.core.audit.AuditJson;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.CharacterCodingException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Maps an idempotency key to exactly one deployment without using the raw key as a path. */
public final class IdempotencyStore {

  /** Idempotency commit stages exposed to deterministic fault-injection tests. */
  enum EntryStage {
    TEMP_CREATE,
    WRITE,
    FORCE,
    MOVE,
    AFTER_MOVE,
    DELETE
  }

  /** Test hook; production uses {@link #NOOP}. */
  interface EntryHook {
    default void before(EntryStage stage) throws IOException {}

    default void after(EntryStage stage) throws IOException {}
  }

  static final EntryHook NOOP = new EntryHook() {};

  private static final Set<String> ENTRY_KEYS =
      new HashSet<String>(
          Arrays.asList(
              "schemaVersion",
              "keyHash",
              "idempotencyKey",
              "deploymentId",
              "idempotencyFingerprint",
              "createdAt"));

  private final Path entriesDir;
  private final SecureRandom random = new SecureRandom();
  private final EntryHook hook;

  public IdempotencyStore(Path dataRoot) throws DeploymentException {
    this(dataRoot, NOOP);
  }

  IdempotencyStore(Path dataRoot, EntryHook hook) throws DeploymentException {
    if (dataRoot == null) {
      throw new DeploymentException(DeploymentException.Reason.RECOVERY_BLOCKED);
    }
    this.entriesDir = dataRoot.resolve("transactions").resolve("idempotency");
    this.hook = hook == null ? NOOP : hook;
    try {
      Files.createDirectories(entriesDir);
      if (!Files.isDirectory(entriesDir, LinkOption.NOFOLLOW_LINKS)) {
        throw new DeploymentException(DeploymentException.Reason.RECOVERY_BLOCKED);
      }
    } catch (IOException failure) {
      throw new DeploymentException(DeploymentException.Reason.RECOVERY_BLOCKED, failure);
    }
  }

  /** Returns the existing entry for a repeat key, or the newly reserved entry. */
  public Entry reserve(
      String idempotencyKey, String idempotencyFingerprint, String deploymentId, Instant createdAt)
      throws DeploymentException {
    String key = requireKey(idempotencyKey);
    requireLowerHex(idempotencyFingerprint, "idempotency fingerprint");
    requireDeploymentId(deploymentId);
    if (createdAt == null) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_REQUEST);
    }
    Entry candidate =
        new Entry(
            key,
            DeploymentHash.sha256Hex(key),
            deploymentId,
            idempotencyFingerprint,
            createdAt.toString());
    Path target = entryFile(key);
    if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
      return requireSame(parseEntry(target, key), candidate);
    }
    try {
      writeNew(target, candidate.toJson());
      return candidate;
    } catch (java.nio.file.FileAlreadyExistsException race) {
      return requireSame(parseEntry(target, key), candidate);
    } catch (AtomicMoveNotSupportedException unsupported) {
      throw new DeploymentException(DeploymentException.Reason.IDEMPOTENCY_CONFLICT, unsupported);
    } catch (IOException failure) {
      throw new DeploymentException(DeploymentException.Reason.IDEMPOTENCY_CONFLICT, failure);
    }
  }

  public Entry find(String idempotencyKey) throws DeploymentException {
    String key = requireKey(idempotencyKey);
    Path target = entryFile(key);
    if (!Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)) {
      return null;
    }
    return parseEntry(target, key);
  }

  /** Releases a reservation only when no transaction record was created for it. */
  public void release(String idempotencyKey, String deploymentId) throws DeploymentException {
    String key = requireKey(idempotencyKey);
    Path target = entryFile(key);
    if (!Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)) {
      return;
    }
    Entry entry = parseEntry(target, key);
    if (!entry.deploymentId().equals(deploymentId)) {
      throw new DeploymentException(DeploymentException.Reason.IDEMPOTENCY_CONFLICT);
    }
    try {
      hook.before(EntryStage.DELETE);
      Files.delete(target);
    } catch (IOException failure) {
      throw new DeploymentException(DeploymentException.Reason.IDEMPOTENCY_CONFLICT, failure);
    }
  }

  private Entry requireSame(Entry existing, Entry candidate) throws DeploymentException {
    if (!existing.deploymentId().equals(candidate.deploymentId())
        || !existing.idempotencyFingerprint().equals(candidate.idempotencyFingerprint())) {
      throw new DeploymentException(DeploymentException.Reason.IDEMPOTENCY_CONFLICT);
    }
    return existing;
  }

  private Path entryFile(String key) {
    String hash = DeploymentHash.sha256Hex(key);
    return entriesDir.resolve(hash + ".json");
  }

  private Entry parseEntry(Path file, String key) throws DeploymentException {
    byte[] bytes;
    try {
      bytes = Files.readAllBytes(file);
    } catch (IOException failure) {
      throw new DeploymentException(DeploymentException.Reason.IDEMPOTENCY_CONFLICT, failure);
    }
    String source;
    try {
      source = DeploymentJson.strictDecode(bytes);
    } catch (CharacterCodingException invalid) {
      throw new DeploymentException(DeploymentException.Reason.IDEMPOTENCY_CONFLICT, invalid);
    }
    try {
      Map<String, Object> values = AuditJson.parseObject(source);
      if (!ENTRY_KEYS.equals(values.keySet())
          || !Long.valueOf(1L).equals(values.get("schemaVersion"))) {
        throw new IllegalArgumentException("invalid idempotency entry");
      }
      String storedKey = requireText(values.get("idempotencyKey"), 1, 128);
      requireKey(storedKey);
      if (!key.equals(storedKey)) {
        throw new IllegalArgumentException("idempotency key mismatch");
      }
      String keyHash = requireText(values.get("keyHash"), 64, 64);
      requireLowerHex(keyHash, "key hash");
      if (!DeploymentHash.sha256Hex(key).equals(keyHash)) {
        throw new IllegalArgumentException("idempotency key hash mismatch");
      }
      String deploymentId = requireText(values.get("deploymentId"), 1, 128);
      requireDeploymentId(deploymentId);
      String fingerprint = requireText(values.get("idempotencyFingerprint"), 64, 64);
      requireLowerHex(fingerprint, "idempotency fingerprint");
      String createdAt = requireText(values.get("createdAt"), 1, 64);
      if (!createdAt.endsWith("Z")) {
        throw new IllegalArgumentException("invalid idempotency timestamp");
      }
      Instant.parse(createdAt);
      if (!source.equals(AuditJson.canonical(values))) {
        throw new IllegalArgumentException("non-canonical idempotency entry");
      }
      return new Entry(storedKey, keyHash, deploymentId, fingerprint, createdAt);
    } catch (IllegalArgumentException invalid) {
      throw new DeploymentException(DeploymentException.Reason.IDEMPOTENCY_CONFLICT, invalid);
    }
  }

  private void writeNew(Path target, String canonical) throws IOException {
    byte[] nonce = new byte[16];
    random.nextBytes(nonce);
    Path temporary =
        entriesDir.resolve(
            ".idempotency." + DeploymentHash.sha256Hex(nonce).substring(0, 32) + ".tmp");
    hook.before(EntryStage.TEMP_CREATE);
    Files.createFile(temporary);
    try {
      FileChannel channel =
          FileChannel.open(
              temporary, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING);
      try {
        ByteBuffer buffer =
            ByteBuffer.wrap(canonical.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        hook.before(EntryStage.WRITE);
        while (buffer.hasRemaining()) {
          channel.write(buffer);
        }
        hook.before(EntryStage.FORCE);
        channel.force(true);
      } finally {
        channel.close();
      }
      hook.before(EntryStage.MOVE);
      Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE);
      temporary = null;
      hook.after(EntryStage.AFTER_MOVE);
      fsyncParent();
    } finally {
      if (temporary != null) {
        try {
          Files.deleteIfExists(temporary);
        } catch (IOException ignored) {
          // Inert temporary file; entries are read only from final names.
        }
      }
    }
  }

  private void fsyncParent() {
    try (FileChannel directory = FileChannel.open(entriesDir, StandardOpenOption.READ)) {
      directory.force(true);
    } catch (IOException | UnsupportedOperationException ignored) {
      // The platform does not expose portable directory sync.
    }
  }

  private static String requireKey(String key) throws DeploymentException {
    if (key == null || key.isEmpty() || key.length() > 128 || !key.matches("[A-Za-z0-9._:-]+")) {
      throw new DeploymentException(DeploymentException.Reason.IDEMPOTENCY_CONFLICT);
    }
    return key;
  }

  private static String requireText(Object value, int minimum, int maximum) {
    if (!(value instanceof String)) {
      throw new IllegalArgumentException("invalid idempotency field");
    }
    String text = (String) value;
    if (text.length() < minimum || text.length() > maximum) {
      throw new IllegalArgumentException("invalid idempotency field");
    }
    for (int index = 0; index < text.length(); index++) {
      char character = text.charAt(index);
      if ((character < 0x20 && character != '\t') || character == 0x7f) {
        throw new IllegalArgumentException("invalid idempotency field");
      }
    }
    return text;
  }

  private static void requireLowerHex(String value, String name) throws DeploymentException {
    if (!DeploymentHash.isLowerHex64(value)) {
      throw new DeploymentException(DeploymentException.Reason.IDEMPOTENCY_CONFLICT, name);
    }
  }

  private static void requireDeploymentId(String value) throws DeploymentException {
    if (value == null || !value.matches("dep-[0-9a-f]{32}")) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_REQUEST);
    }
  }

  /** Immutable idempotency entry. */
  public static final class Entry {
    private final String idempotencyKey;
    private final String keyHash;
    private final String deploymentId;
    private final String idempotencyFingerprint;
    private final String createdAt;

    private Entry(
        String idempotencyKey,
        String keyHash,
        String deploymentId,
        String idempotencyFingerprint,
        String createdAt) {
      this.idempotencyKey = idempotencyKey;
      this.keyHash = keyHash;
      this.deploymentId = deploymentId;
      this.idempotencyFingerprint = idempotencyFingerprint;
      this.createdAt = createdAt;
    }

    public String idempotencyKey() {
      return idempotencyKey;
    }

    public String keyHash() {
      return keyHash;
    }

    public String deploymentId() {
      return deploymentId;
    }

    public String idempotencyFingerprint() {
      return idempotencyFingerprint;
    }

    public String createdAt() {
      return createdAt;
    }

    String toJson() {
      Map<String, Object> values = new LinkedHashMap<String, Object>();
      values.put("schemaVersion", Long.valueOf(1L));
      values.put("keyHash", keyHash);
      values.put("idempotencyKey", idempotencyKey);
      values.put("deploymentId", deploymentId);
      values.put("idempotencyFingerprint", idempotencyFingerprint);
      values.put("createdAt", createdAt);
      return AuditJson.canonical(values);
    }
  }
}
