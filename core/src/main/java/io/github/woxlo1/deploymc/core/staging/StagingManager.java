package io.github.woxlo1.deploymc.core.staging;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentHash;
import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxPath;
import io.github.woxlo1.deploymc.core.sandbox.SandboxRejectionException;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.Objects;

/**
 * Server-free staging boundary for WP-5.3.
 *
 * <p>All staging writes are made through a host-supplied staging resolver. Target and data-folder
 * paths are already resolved by a second host resolver and are revalidated before use. A successful
 * stage is only a staged artifact plus a closed application strategy; it never claims that the
 * artifact was applied.
 */
public final class StagingManager {

  private final SandboxResolver stagingResolver;
  private final Object stagingIdentity;
  private final StagingCrashPoint crashPoint;

  public StagingManager(SandboxResolver stagingResolver) {
    this(stagingResolver, StagingCrashPoint.NONE);
  }

  StagingManager(SandboxResolver stagingResolver, StagingCrashPoint crashPoint) {
    this.stagingResolver = Objects.requireNonNull(stagingResolver, "stagingResolver");
    this.stagingIdentity = stagingResolver.rootIdentity();
    this.crashPoint = Objects.requireNonNull(crashPoint, "crashPoint");
  }

  /** Stages one bounded artifact and returns the strategy selected for its target. */
  public StagingResult stage(StagingRequest request, SandboxResolver targetResolver)
      throws DeploymentException {
    return stage(request, targetResolver, Instant.now());
  }

  /** Overload with a host-supplied creation instant for deterministic transactions. */
  public StagingResult stage(
      StagingRequest request, SandboxResolver targetResolver, Instant createdAt)
      throws DeploymentException {
    if (request == null || targetResolver == null || createdAt == null) {
      throw invalid("staging input");
    }
    validateTargetResolver(request.resolverIdentity(), targetResolver);
    refuseProtectedTarget(request.target(), request.dataFolders(), targetResolver);
    verifyTargetIfPresent(request.target(), targetResolver);
    ApplicationStrategy strategy = ApplicationDecisionResolver.decide(request.application());
    if (strategy == ApplicationStrategy.REFUSE) {
      throw new DeploymentException(DeploymentException.Reason.APPLICATION_UNSUPPORTED);
    }

    String deploymentId = request.deploymentId();
    String transaction = StagingPaths.transaction(deploymentId);
    String artifactRelative =
        StagingPaths.artifact(deploymentId, request.artifactIndex(), request.safeTargetName());
    String artifactPart =
        StagingPaths.artifactPart(deploymentId, request.artifactIndex(), request.safeTargetName());
    String manifestRelative = StagingPaths.manifest(deploymentId);
    String manifestPart = StagingPaths.manifestPart(deploymentId);

    ensureDirectory(StagingPaths.parent(transaction));
    ensureDirectory(transaction);
    ensureDirectory(StagingPaths.parent(artifactRelative));

    StagingManifest previous = readManifestIfPresent(deploymentId);
    boolean artifactCommitted = false;
    boolean manifestCommitted = false;
    try {
      deleteStaging(artifactPart);
      deleteStaging(manifestPart);
      writeAndCommit(
          artifactPart,
          artifactRelative,
          request.artifactBytes(),
          StagingCommit.ARTIFACT,
          crashPoint);
      artifactCommitted = true;
      crashPoint.afterCommit(StagingCommit.ARTIFACT);

      byte[] stagedBytes =
          readAll(
              resolveStaging(artifactRelative, SandboxAccessMode.READ),
              stagingResolver,
              StagingLimits.MAX_ARTIFACT_BYTES,
              DeploymentException.Reason.STAGING_INVALID);
      String stagedSha256 = DeploymentHash.sha256Hex(stagedBytes);
      if (!stagedSha256.equals(request.declaredSha256())) {
        throw new DeploymentException(DeploymentException.Reason.HASH_MISMATCH, "staged");
      }
      StagingArtifact artifact =
          StagingArtifact.of(
              request.artifactIndex(),
              request.targetRelativePath(),
              request.declaredSha256(),
              stagedSha256,
              stagedBytes.length);
      StagingManifest updated =
          previous == null
              ? StagingManifest.create(deploymentId, createdAt, Collections.singletonList(artifact))
              : previous.withArtifact(artifact);

      writeAndCommit(
          manifestPart,
          manifestRelative,
          updated.toJsonBytes(),
          StagingCommit.MANIFEST,
          crashPoint);
      manifestCommitted = true;
      crashPoint.afterCommit(StagingCommit.MANIFEST);
      return new StagingResult(updated, artifact, strategy);
    } catch (DeploymentException failure) {
      rollback(
          artifactCommitted,
          manifestCommitted,
          previous,
          artifactRelative,
          artifactPart,
          manifestRelative,
          manifestPart);
      throw failure;
    } catch (RuntimeException failure) {
      rollback(
          artifactCommitted,
          manifestCommitted,
          previous,
          artifactRelative,
          artifactPart,
          manifestRelative,
          manifestPart);
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, failure, "staging commit");
    }
  }

  /** Reads and strictly validates the committed manifest for one staging transaction. */
  public StagingManifest readManifest(String deploymentId) throws DeploymentException {
    StagingManifest manifest =
        readManifestIfPresent(StagingLimits.validateDeploymentId(deploymentId));
    if (manifest == null) {
      throw new DeploymentException(DeploymentException.Reason.NOT_FOUND, deploymentId);
    }
    return manifest;
  }

  /**
   * Verifies an applied-state observation. The host-supplied digest must match both the staged
   * manifest entry and the full bytes observed at the target. This never infers success from a
   * staged digest alone.
   */
  public StagingArtifact verifyApplied(
      String deploymentId,
      int artifactIndex,
      SandboxPath appliedTarget,
      Object resolverIdentity,
      Collection<SandboxPath> dataFolders,
      String appliedSha256,
      SandboxResolver targetResolver)
      throws DeploymentException {
    if (targetResolver == null || appliedTarget == null || dataFolders == null) {
      throw invalid("applied observation");
    }
    validateTargetResolver(resolverIdentity, targetResolver);
    refuseProtectedTarget(appliedTarget, dataFolders, targetResolver);
    StagingManifest manifest = readManifest(StagingLimits.validateDeploymentId(deploymentId));
    StagingArtifact artifact = manifest.artifact(artifactIndex);
    if (artifact == null) {
      throw invalid("applied artifact index " + artifactIndex);
    }
    if (!StagingLimits.isLowerHex64(appliedSha256)
        || !appliedSha256.equals(artifact.stagedSha256())) {
      throw new DeploymentException(DeploymentException.Reason.HASH_MISMATCH, "applied");
    }
    byte[] observed =
        readAll(
            resolveTarget(appliedTarget, targetResolver),
            targetResolver,
            StagingLimits.MAX_ARTIFACT_BYTES,
            DeploymentException.Reason.HASH_MISMATCH);
    if (!appliedSha256.equals(DeploymentHash.sha256Hex(observed))) {
      throw new DeploymentException(DeploymentException.Reason.HASH_MISMATCH, "applied");
    }
    return artifact;
  }

  private void validateTargetResolver(Object identity, SandboxResolver targetResolver)
      throws DeploymentException {
    if (identity == null
        || targetResolver.rootIdentity() != identity
        || !Objects.equals(identity, targetResolver.rootIdentity())) {
      throw invalid("target resolver identity");
    }
  }

  private void refuseProtectedTarget(
      SandboxPath target, Collection<SandboxPath> dataFolders, SandboxResolver targetResolver)
      throws DeploymentException {
    SandboxPath resolvedTarget = resolveTarget(target, targetResolver);
    for (SandboxPath folder : dataFolders) {
      SandboxPath resolvedFolder = resolveTarget(folder, targetResolver);
      if (overlaps(resolvedTarget.absolutePath(), resolvedFolder.absolutePath())) {
        throw new DeploymentException(
            DeploymentException.Reason.DATA_FOLDER_PROTECTED, resolvedTarget.relativePath());
      }
    }
  }

  private static boolean overlaps(Path target, Path folder) {
    return target.equals(folder) || target.startsWith(folder) || folder.startsWith(target);
  }

  private void verifyTargetIfPresent(SandboxPath target, SandboxResolver targetResolver)
      throws DeploymentException {
    SandboxPath resolved = resolveTarget(target, targetResolver);
    FileChannel channel = null;
    try {
      channel =
          FileChannel.open(
              resolved.absolutePath(), StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS);
      targetResolver.verifyOpened(resolved, resolved.absolutePath());
      BasicFileAttributes attributes =
          Files.readAttributes(
              resolved.absolutePath(), BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
      if (!attributes.isRegularFile()) {
        throw invalid("target path is not a regular file");
      }
    } catch (NoSuchFileException missing) {
      return;
    } catch (SandboxRejectionException rejected) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, rejected, "target path");
    } catch (IOException failure) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, failure, "target path");
    } finally {
      closeQuietly(channel);
    }
  }

  private StagingManifest readManifestIfPresent(String deploymentId) throws DeploymentException {
    String relative = StagingPaths.manifest(deploymentId);
    SandboxPath path = resolveStaging(relative, SandboxAccessMode.READ);
    byte[] bytes;
    try {
      bytes = Files.readAllBytes(path.absolutePath());
    } catch (NoSuchFileException missing) {
      return null;
    } catch (IOException failure) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, failure, "manifest read");
    }
    return StagingManifest.parse(bytes);
  }

  private void ensureDirectory(String relative) throws DeploymentException {
    if (relative == null || relative.isEmpty()) {
      return;
    }
    ensureDirectory(StagingPaths.parent(relative));
    SandboxPath path = resolveStaging(relative, SandboxAccessMode.CREATE);
    try {
      BasicFileAttributes attributes =
          Files.readAttributes(
              path.absolutePath(), BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
      if (!attributes.isDirectory() || attributes.isSymbolicLink()) {
        throw invalid("staging directory " + path.relativePath());
      }
    } catch (NoSuchFileException missing) {
      try {
        Files.createDirectory(path.absolutePath());
      } catch (IOException failure) {
        throw new DeploymentException(
            DeploymentException.Reason.STAGING_INVALID, failure, "staging directory");
      }
    } catch (IOException failure) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, failure, "staging directory");
    }
  }

  private void writeAndCommit(
      String partRelative,
      String finalRelative,
      byte[] content,
      StagingCommit kind,
      StagingCrashPoint point)
      throws DeploymentException {
    SandboxPath part = resolveStaging(partRelative, SandboxAccessMode.CREATE);
    SandboxPath destination = resolveStaging(finalRelative, SandboxAccessMode.WRITE);
    try {
      Files.deleteIfExists(part.absolutePath());
      Files.createFile(part.absolutePath());
      restrict(part.absolutePath());
      // Re-resolve after creation so the file-key belongs to the file, not its parent.
      part = resolveStaging(partRelative, SandboxAccessMode.WRITE);
      FileChannel channel =
          FileChannel.open(
              part.absolutePath(),
              StandardOpenOption.WRITE,
              StandardOpenOption.TRUNCATE_EXISTING,
              LinkOption.NOFOLLOW_LINKS);
      try {
        ByteBuffer buffer = ByteBuffer.wrap(content);
        while (buffer.hasRemaining()) {
          channel.write(buffer);
        }
        channel.force(true);
      } finally {
        channel.close();
      }
      stagingResolver.verifyOpened(part, part.absolutePath());
      point.beforeCommit(kind);
      Files.move(
          part.absolutePath(),
          destination.absolutePath(),
          StandardCopyOption.ATOMIC_MOVE,
          StandardCopyOption.REPLACE_EXISTING);
      part = null;
      fsyncParent(destination.absolutePath());
    } catch (SandboxRejectionException rejected) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, rejected, "staging commit");
    } catch (AtomicMoveNotSupportedException unsupported) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, unsupported, "atomic move");
    } catch (IOException failure) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, failure, "staging commit");
    } finally {
      if (part != null) {
        deleteQuietly(part.absolutePath());
      }
    }
  }

  private byte[] readAll(
      SandboxPath path,
      SandboxResolver resolver,
      long maxBytes,
      DeploymentException.Reason missingReason)
      throws DeploymentException {
    FileChannel channel = null;
    try {
      BasicFileAttributes attributes =
          Files.readAttributes(
              path.absolutePath(), BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
      if (!attributes.isRegularFile() || attributes.size() > maxBytes) {
        throw invalid("staged artifact size");
      }
      channel =
          FileChannel.open(path.absolutePath(), StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS);
      resolver.verifyOpened(path, path.absolutePath());
      ByteArrayOutputStream output = new ByteArrayOutputStream();
      ByteBuffer buffer = ByteBuffer.allocate(8192);
      while (true) {
        buffer.clear();
        int read = channel.read(buffer);
        if (read < 0) {
          break;
        }
        output.write(buffer.array(), 0, read);
      }
      return output.toByteArray();
    } catch (NoSuchFileException missing) {
      throw new DeploymentException(missingReason, "artifact bytes");
    } catch (SandboxRejectionException rejected) {
      throw new DeploymentException(missingReason, rejected, "artifact bytes");
    } catch (IOException failure) {
      throw new DeploymentException(missingReason, failure, "artifact bytes");
    } finally {
      closeQuietly(channel);
    }
  }

  private void rollback(
      boolean artifactCommitted,
      boolean manifestCommitted,
      StagingManifest previous,
      String artifactRelative,
      String artifactPart,
      String manifestRelative,
      String manifestPart) {
    if (manifestCommitted) {
      return;
    }
    deleteQuietlyResolved(artifactPart);
    deleteQuietlyResolved(manifestPart);
    if (artifactCommitted) {
      deleteQuietlyResolved(artifactRelative);
    }
    try {
      if (previous == null) {
        deleteStaging(manifestRelative);
      } else {
        writeAndCommit(
            manifestPart,
            manifestRelative,
            previous.toJsonBytes(),
            StagingCommit.MANIFEST,
            StagingCrashPoint.NONE);
      }
    } catch (DeploymentException ignored) {
      // A missing manifest fails closed; the original failure remains the reported cause.
    }
  }

  private void deleteStaging(String relative) throws DeploymentException {
    SandboxPath path = resolveStaging(relative, SandboxAccessMode.WRITE);
    try {
      Files.deleteIfExists(path.absolutePath());
    } catch (IOException failure) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, failure, "staging cleanup");
    }
  }

  private void deleteQuietlyResolved(String relative) {
    try {
      deleteStaging(relative);
    } catch (DeploymentException ignored) {
      // Best-effort cleanup after a failed commit.
    }
  }

  private static void deleteQuietly(Path path) {
    try {
      Files.deleteIfExists(path);
    } catch (IOException ignored) {
      // Best-effort cleanup after a failed commit.
    }
  }

  private static void closeQuietly(FileChannel channel) {
    if (channel == null) {
      return;
    }
    try {
      channel.close();
    } catch (IOException ignored) {
      // The channel is read-only or already flushed before commit.
    }
  }

  private static void restrict(Path path) {
    try {
      Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rw-------"));
    } catch (IOException | UnsupportedOperationException ignored) {
      // Non-POSIX file systems rely on the host-controlled staging directory permissions.
    }
  }

  private static void fsyncParent(Path parent) {
    if (parent == null) {
      return;
    }
    try (FileChannel channel = FileChannel.open(parent, StandardOpenOption.READ)) {
      channel.force(true);
    } catch (IOException | UnsupportedOperationException ignored) {
      // Portable directory sync is unavailable; the atomic replace remains mandatory.
    }
  }

  private SandboxPath resolveStaging(String relative, SandboxAccessMode mode)
      throws DeploymentException {
    try {
      SandboxPath path = stagingResolver.resolve(relative, mode);
      if (!path.belongsTo(stagingIdentity)) {
        throw invalid("staging resolver identity");
      }
      return path;
    } catch (SandboxRejectionException rejected) {
      throw new DeploymentException(
          DeploymentException.Reason.STAGING_INVALID, rejected, "staging path");
    }
  }

  private static SandboxPath resolveTarget(SandboxPath path, SandboxResolver targetResolver)
      throws DeploymentException {
    if (path == null || !path.belongsTo(targetResolver.rootIdentity())) {
      throw invalid("target resolver identity");
    }
    return path;
  }

  private static DeploymentException invalid(String detail) {
    return new DeploymentException(DeploymentException.Reason.STAGING_INVALID, detail);
  }
}
