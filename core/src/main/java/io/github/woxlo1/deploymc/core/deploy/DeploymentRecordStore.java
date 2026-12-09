package io.github.woxlo1.deploymc.core.deploy;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Atomic, host-controlled storage for deployment transaction records. */
public final class DeploymentRecordStore {

  /** Commit stages exposed to deterministic fault-injection tests. */
  enum CommitStage {
    VALIDATE,
    TEMP_CREATE,
    WRITE,
    FORCE,
    MOVE,
    AFTER_MOVE
  }

  /** Test hook; production uses {@link #NOOP}. */
  interface CommitHook {
    default void before(CommitStage stage) throws IOException {}

    default void after(CommitStage stage) throws IOException {}
  }

  static final CommitHook NOOP =
      new CommitHook() {
        @Override
        public void before(CommitStage stage) {}
      };

  private static final Comparator<Path> PATH_ORDER =
      new Comparator<Path>() {
        @Override
        public int compare(Path left, Path right) {
          return left.getFileName().toString().compareTo(right.getFileName().toString());
        }
      };

  private final Path transactionsDir;
  private final SecureRandom random = new SecureRandom();
  private final CommitHook hook;

  public DeploymentRecordStore(Path dataRoot) throws DeploymentException {
    this(dataRoot, NOOP);
  }

  DeploymentRecordStore(Path dataRoot, CommitHook hook) throws DeploymentException {
    if (dataRoot == null) {
      throw new DeploymentException(DeploymentException.Reason.RECOVERY_BLOCKED);
    }
    this.transactionsDir = dataRoot.resolve("transactions");
    this.hook = hook == null ? NOOP : hook;
    initialize();
  }

  public void create(DeploymentRecord record) throws DeploymentException {
    String id = DeploymentIds.requireValid(record.id());
    Path target = recordFile(id);
    if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
      throw new DeploymentException(DeploymentException.Reason.IDEMPOTENCY_CONFLICT, id);
    }
    atomicWrite(target, record.toJsonBytes(), false);
  }

  public void save(DeploymentRecord record) throws DeploymentException {
    String id = DeploymentIds.requireValid(record.id());
    DeploymentRecord current = read(id);
    if (current.state().terminal()) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE, id);
    }
    atomicWrite(recordFile(id), record.toJsonBytes(), true);
  }

  public DeploymentRecord read(String id) throws DeploymentException {
    Path file = recordFile(DeploymentIds.requireValid(id));
    if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
      throw new DeploymentException(DeploymentException.Reason.NOT_FOUND, id);
    }
    try {
      return DeploymentRecord.parse(Files.readAllBytes(file));
    } catch (IOException failure) {
      throw new DeploymentException(DeploymentException.Reason.RECORD_CORRUPT, failure, id);
    }
  }

  public List<DeploymentRecord> list() throws DeploymentException {
    List<Path> files = new ArrayList<Path>();
    try (DirectoryStream<Path> stream = Files.newDirectoryStream(transactionsDir, "dep-*.json")) {
      for (Path path : stream) {
        if (Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
          files.add(path);
        }
      }
    } catch (IOException failure) {
      throw new DeploymentException(DeploymentException.Reason.RECORD_CORRUPT, failure);
    }
    Collections.sort(files, PATH_ORDER);
    List<DeploymentRecord> records = new ArrayList<DeploymentRecord>();
    for (Path file : files) {
      String name = file.getFileName().toString();
      records.add(read(name.substring(0, name.length() - ".json".length())));
    }
    return Collections.unmodifiableList(records);
  }

  public boolean hasActiveDeployment() throws DeploymentException {
    for (DeploymentRecord record : list()) {
      if (!record.state().terminal()) {
        return true;
      }
    }
    return false;
  }

  public Path transactionsDir() {
    return transactionsDir;
  }

  private Path recordFile(String id) {
    return transactionsDir.resolve(id + ".json");
  }

  private void initialize() throws DeploymentException {
    try {
      Files.createDirectories(transactionsDir);
      if (!Files.isDirectory(transactionsDir, LinkOption.NOFOLLOW_LINKS)) {
        throw new DeploymentException(DeploymentException.Reason.RECOVERY_BLOCKED);
      }
    } catch (IOException failure) {
      throw new DeploymentException(DeploymentException.Reason.RECOVERY_BLOCKED, failure);
    }
  }

  private void atomicWrite(Path target, byte[] content, boolean replace)
      throws DeploymentException {
    String id = target.getFileName().toString().replace(".json", "");
    Path temporary = null;
    try {
      hook.before(CommitStage.VALIDATE);
      byte[] nonce = new byte[16];
      random.nextBytes(nonce);
      String name = "." + id + "." + DeploymentHash.sha256Hex(nonce).substring(0, 32) + ".tmp";
      temporary = transactionsDir.resolve(name);
      hook.before(CommitStage.TEMP_CREATE);
      Files.createFile(temporary);
      restrict(temporary);
      writeAndForce(temporary, content);
      hook.before(CommitStage.MOVE);
      if (replace) {
        Files.move(
            temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } else {
        Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE);
      }
      temporary = null;
      hook.after(CommitStage.AFTER_MOVE);
      fsyncParent();
    } catch (AtomicMoveNotSupportedException unsupported) {
      throw new DeploymentException(DeploymentException.Reason.RECOVERY_BLOCKED, unsupported, id);
    } catch (IOException failure) {
      throw new DeploymentException(DeploymentException.Reason.RECOVERY_BLOCKED, failure, id);
    } finally {
      deleteQuietly(temporary);
    }
  }

  private void writeAndForce(Path temporary, byte[] content) throws IOException {
    hook.before(CommitStage.WRITE);
    FileChannel channel =
        FileChannel.open(temporary, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING);
    try {
      ByteBuffer buffer = ByteBuffer.wrap(content);
      while (buffer.hasRemaining()) {
        channel.write(buffer);
      }
      hook.before(CommitStage.FORCE);
      channel.force(true);
    } finally {
      channel.close();
    }
  }

  private void fsyncParent() {
    try (FileChannel directory = FileChannel.open(transactionsDir, StandardOpenOption.READ)) {
      directory.force(true);
    } catch (IOException | UnsupportedOperationException ignored) {
      // The platform does not expose portable directory sync; atomic replace remains required.
    }
  }

  private static void restrict(Path path) {
    try {
      Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rw-------"));
    } catch (IOException | UnsupportedOperationException ignored) {
      // Non-POSIX file systems rely on host directory permissions.
    }
  }

  private static void deleteQuietly(Path path) {
    if (path == null) {
      return;
    }
    try {
      Files.deleteIfExists(path);
    } catch (IOException ignored) {
      // A leftover temporary file is inert because records are read only from final names.
    }
  }
}
