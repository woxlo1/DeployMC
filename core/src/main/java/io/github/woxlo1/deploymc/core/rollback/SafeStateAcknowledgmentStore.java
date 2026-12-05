package io.github.woxlo1.deploymc.core.rollback;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Objects;

/** Append-only safe-state acknowledgment log. No acknowledgment can clear `SAFE_STATE`. */
public final class SafeStateAcknowledgmentStore {

  private final Path log;

  public SafeStateAcknowledgmentStore(Path dataRoot) throws SafeStateException {
    Objects.requireNonNull(dataRoot, "dataRoot");
    this.log = dataRoot.resolve(".deploymc").resolve("safe-state").resolve("acknowledgments.jsonl");
    try {
      Files.createDirectories(log.getParent());
    } catch (IOException failure) {
      throw new SafeStateException("safe-state directory", failure);
    }
  }

  public synchronized void append(String canonicalJson) throws SafeStateException {
    if (canonicalJson == null
        || canonicalJson.isEmpty()
        || canonicalJson.contains("\n")
        || canonicalJson.contains("\r")) {
      throw new SafeStateException("invalid acknowledgment");
    }
    if (Files.isSymbolicLink(log)) {
      throw new SafeStateException("acknowledgment log link");
    }
    byte[] bytes = (canonicalJson + "\n").getBytes(StandardCharsets.UTF_8);
    try (java.nio.channels.FileChannel channel =
        java.nio.channels.FileChannel.open(
            log, StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.APPEND)) {
      java.nio.channels.FileLock lock = channel.lock();
      try {
        channel.write(java.nio.ByteBuffer.wrap(bytes));
        channel.force(true);
      } finally {
        lock.release();
      }
    } catch (IOException failure) {
      throw new SafeStateException("acknowledgment write", failure);
    }
    if (!Files.isRegularFile(log, LinkOption.NOFOLLOW_LINKS)) {
      throw new SafeStateException("acknowledgment log");
    }
  }
}
