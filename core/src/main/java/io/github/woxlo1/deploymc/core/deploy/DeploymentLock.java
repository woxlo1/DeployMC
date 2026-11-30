package io.github.woxlo1.deploymc.core.deploy;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;

/** Single-active-deployment advisory lock for one host-controlled data directory. */
public final class DeploymentLock implements AutoCloseable {

  private static final SecureRandom RANDOM = new SecureRandom();

  private final Path lockPath;
  private final String ownerToken;
  private final FileChannel channel;
  private final FileLock lock;

  private DeploymentLock(Path lockPath, FileChannel channel, FileLock lock, String ownerToken) {
    this.lockPath = lockPath;
    this.channel = channel;
    this.lock = lock;
    this.ownerToken = ownerToken;
  }

  public static DeploymentLock acquire(Path dataRoot) throws DeploymentException {
    if (dataRoot == null) {
      throw new DeploymentException(DeploymentException.Reason.RECOVERY_BLOCKED);
    }
    Path transactions = dataRoot.resolve("transactions");
    Path lockPath = transactions.resolve("deployment.lock");
    FileChannel channel = null;
    try {
      Files.createDirectories(transactions);
      if (!Files.isDirectory(transactions, LinkOption.NOFOLLOW_LINKS)) {
        throw new DeploymentException(DeploymentException.Reason.RECOVERY_BLOCKED);
      }
      channel = FileChannel.open(lockPath, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
      FileLock fileLock;
      try {
        fileLock = channel.tryLock();
      } catch (OverlappingFileLockException overlap) {
        fileLock = null;
      }
      if (fileLock == null || !fileLock.isValid()) {
        throw new DeploymentException(DeploymentException.Reason.BUSY);
      }
      byte[] bytes = new byte[32];
      RANDOM.nextBytes(bytes);
      String ownerToken = DeploymentHash.sha256Hex(bytes);
      channel.truncate(ownerToken.length());
      channel.write(ByteBuffer.wrap(ownerToken.getBytes(StandardCharsets.UTF_8)), 0);
      channel.force(true);
      return new DeploymentLock(lockPath, channel, fileLock, ownerToken);
    } catch (DeploymentException failure) {
      closeQuietly(channel);
      throw failure;
    } catch (IOException failure) {
      closeQuietly(channel);
      throw new DeploymentException(DeploymentException.Reason.RECOVERY_BLOCKED, failure);
    }
  }

  public String ownerToken() {
    return ownerToken;
  }

  public Path lockPath() {
    return lockPath;
  }

  public boolean isHeld() {
    return lock != null && lock.isValid() && channel.isOpen();
  }

  @Override
  public void close() {
    try {
      if (lock != null && lock.isValid()) {
        lock.release();
      }
    } catch (IOException ignored) {
      // Process exit releases the advisory lock; local release is best effort.
    } finally {
      closeQuietly(channel);
    }
  }

  private static void closeQuietly(FileChannel channel) {
    if (channel == null) {
      return;
    }
    try {
      channel.close();
    } catch (IOException ignored) {
      // Nothing else can be done while failing closed.
    }
  }
}
