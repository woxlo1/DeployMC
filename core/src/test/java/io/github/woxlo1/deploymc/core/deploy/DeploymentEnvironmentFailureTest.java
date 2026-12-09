package io.github.woxlo1.deploymc.core.deploy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * WP-5.9 environment failures: disk-full and access-denied through the guarded hooks, plus real
 * Windows file locks and real POSIX/Windows permission changes. Every case must fail closed and
 * leave a record that can be read and retried.
 */
class DeploymentEnvironmentFailureTest {

  private static final Instant NOW = Instant.parse("2026-12-09T00:00:00Z");
  private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
  private static final String FINGERPRINT =
      "eeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeee";
  private static final String MANIFEST_PATH = "plugins/example.jar";

  @TempDir Path tempDir;

  @Test
  void injectedDiskFullAndAccessDeniedAreFailClosedAndRecoverable() throws Exception {
    for (DeploymentRecordStore.CommitStage stage :
        new DeploymentRecordStore.CommitStage[] {
          DeploymentRecordStore.CommitStage.TEMP_CREATE,
          DeploymentRecordStore.CommitStage.WRITE,
          DeploymentRecordStore.CommitStage.FORCE,
          DeploymentRecordStore.CommitStage.MOVE,
          DeploymentRecordStore.CommitStage.AFTER_MOVE
        }) {
      for (FaultInjection.Mode mode :
          new FaultInjection.Mode[] {
            FaultInjection.Mode.DISK_FULL, FaultInjection.Mode.ACCESS_DENIED
          }) {
        assertFailClosedAndRecoverable(
            FaultInjection.script()
                .atRecord(stage, stage == DeploymentRecordStore.CommitStage.AFTER_MOVE, mode));
      }
    }
  }

  @Test
  void windowsReadOnlyRecordFailsClosedAndRecovers() throws Exception {
    org.junit.jupiter.api.Assumptions.assumeTrue(isWindows());
    Path root = tempDir.resolve("windows-readonly");
    Path sandbox = root.resolve("sandbox");
    Files.createDirectories(sandbox);
    SandboxResolver resolver = new SandboxResolver(sandbox);
    DeploymentRecord record = recordIn(resolver);
    Path data = root.resolve("data");
    new DeploymentRecordStore(data).create(record);
    Path recordFile = data.resolve("transactions").resolve(record.id() + ".json");

    Files.setAttribute(recordFile, "dos:readonly", Boolean.TRUE);
    try {
      DeploymentCoordinator coordinator = DeploymentCoordinator.open(data);
      try {
        DeploymentException failure =
            assertThrows(
                DeploymentException.class,
                () -> coordinator.transition(record.id(), "start-upload", "owner", 0L, null));
        assertEquals("deployments.recovery-blocked", failure.code());
      } finally {
        coordinator.close();
      }
    } finally {
      Files.setAttribute(recordFile, "dos:readonly", Boolean.FALSE);
    }

    DeploymentCoordinator recovered = DeploymentCoordinator.open(data);
    try {
      assertEquals(DeploymentState.CREATED, recovered.read(record.id()).state());
      recovered.transition(record.id(), "start-upload", "owner", 0L, null);
      assertEquals(DeploymentState.UPLOADING, recovered.read(record.id()).state());
    } finally {
      recovered.close();
    }
  }

  @Test
  void posixReadOnlyDirectoryFailsClosedAndRecovers() throws Exception {
    org.junit.jupiter.api.Assumptions.assumeTrue(isPosix());
    org.junit.jupiter.api.Assumptions.assumeFalse("root".equals(System.getProperty("user.name")));
    Path root = tempDir.resolve("posix-readonly");
    Path sandbox = root.resolve("sandbox");
    Files.createDirectories(sandbox);
    SandboxResolver resolver = new SandboxResolver(sandbox);
    DeploymentRecord record = recordIn(resolver);
    Path data = root.resolve("data");
    new DeploymentRecordStore(data).create(record);
    Path transactions = data.resolve("transactions");
    // Create the lock file and idempotency directory first, so the permission denial hits the
    // record commit instead of the coordinator constructor.
    DeploymentCoordinator warmup = DeploymentCoordinator.open(data);
    warmup.close();
    Set<PosixFilePermission> original = Files.getPosixFilePermissions(transactions);

    Files.setPosixFilePermissions(transactions, PosixFilePermissions.fromString("r-xr-xr-x"));
    try {
      DeploymentCoordinator coordinator = DeploymentCoordinator.open(data);
      try {
        DeploymentException failure =
            assertThrows(
                DeploymentException.class,
                () -> coordinator.transition(record.id(), "start-upload", "owner", 0L, null));
        assertEquals("deployments.recovery-blocked", failure.code());
      } finally {
        coordinator.close();
      }
    } finally {
      Files.setPosixFilePermissions(transactions, original);
    }

    DeploymentCoordinator recovered = DeploymentCoordinator.open(data);
    try {
      assertEquals(DeploymentState.CREATED, recovered.read(record.id()).state());
      recovered.transition(record.id(), "start-upload", "owner", 0L, null);
      assertEquals(DeploymentState.UPLOADING, recovered.read(record.id()).state());
    } finally {
      recovered.close();
    }
  }

  @Test
  void windowsLockedRecordFileBlocksTheAtomicCommitAndRecovers() throws Exception {
    org.junit.jupiter.api.Assumptions.assumeTrue(isWindows());
    Path root = tempDir.resolve("windows-lock");
    Path sandbox = root.resolve("sandbox");
    Files.createDirectories(sandbox);
    SandboxResolver resolver = new SandboxResolver(sandbox);
    DeploymentRecord record = recordIn(resolver);
    Path data = root.resolve("data");
    new DeploymentRecordStore(data).create(record);
    Path recordFile = data.resolve("transactions").resolve(record.id() + ".json");

    // A real exclusive OS lock held between the read and the atomic replace.
    final FileChannel[] channel = new FileChannel[1];
    final FileLock[] lock = new FileLock[1];
    DeploymentRecordStore.CommitHook locker =
        new DeploymentRecordStore.CommitHook() {
          @Override
          public void before(DeploymentRecordStore.CommitStage stage) throws java.io.IOException {
            if (stage == DeploymentRecordStore.CommitStage.MOVE) {
              channel[0] =
                  FileChannel.open(recordFile, StandardOpenOption.READ, StandardOpenOption.WRITE);
              lock[0] = channel[0].lock();
            }
          }
        };

    DeploymentCoordinator coordinator =
        DeploymentCoordinator.openForTest(data, CLOCK, 2, locker, IdempotencyStore.NOOP);
    try {
      DeploymentException failure =
          assertThrows(
              DeploymentException.class,
              () -> coordinator.transition(record.id(), "start-upload", "owner", 0L, null));
      assertEquals("deployments.recovery-blocked", failure.code());
    } finally {
      coordinator.close();
      if (lock[0] != null) {
        lock[0].release();
      }
      if (channel[0] != null) {
        channel[0].close();
      }
    }

    DeploymentCoordinator recovered = DeploymentCoordinator.open(data);
    try {
      assertEquals(DeploymentState.CREATED, recovered.read(record.id()).state());
      recovered.transition(record.id(), "start-upload", "owner", 0L, null);
      assertEquals(DeploymentState.UPLOADING, recovered.read(record.id()).state());
    } finally {
      recovered.close();
    }
  }

  private void assertFailClosedAndRecoverable(FaultInjection script) throws Exception {
    Path root = tempDir.resolve("injected-" + System.nanoTime());
    Path sandbox = root.resolve("sandbox");
    Files.createDirectories(sandbox);
    SandboxResolver resolver = new SandboxResolver(sandbox);
    DeploymentRecord record = recordIn(resolver);
    Path data = root.resolve("data");
    new DeploymentRecordStore(data).create(record);

    DeploymentCoordinator coordinator =
        DeploymentCoordinator.openForTest(data, CLOCK, 2, script, IdempotencyStore.NOOP);
    script.arm(1);
    try {
      DeploymentException failure =
          assertThrows(
              DeploymentException.class,
              () -> coordinator.transition(record.id(), "start-upload", "owner", 0L, null));
      assertEquals("deployments.recovery-blocked", failure.code());
    } finally {
      coordinator.close();
    }
    script.disarm();

    DeploymentCoordinator recovered = DeploymentCoordinator.open(data);
    try {
      DeploymentRecord persisted = recovered.read(record.id());
      assertTrue(
          persisted.state() == DeploymentState.CREATED
              || persisted.state() == DeploymentState.UPLOADING);
      assertNotNull(
          RecoveryPlanner.plan(
              persisted,
              RecoveryContext.builder()
                  .snapshotStoreOpen(true)
                  .advisoryLockAvailable(true)
                  .build()));
      if (persisted.state() == DeploymentState.CREATED) {
        recovered.transition(record.id(), "start-upload", "owner", 0L, null);
        assertEquals(DeploymentState.UPLOADING, recovered.read(record.id()).state());
      }
    } finally {
      recovered.close();
    }
  }

  private static DeploymentRecord recordIn(SandboxResolver resolver) throws Exception {
    DeploymentOperation operation =
        DeploymentOperation.of(
            resolver.resolve(MANIFEST_PATH, SandboxAccessMode.WRITE),
            resolver.rootIdentity(),
            "plugin-jar",
            "artifact-1",
            FINGERPRINT,
            true);
    return DeploymentRecord.create(
        DeploymentIds.generate(),
        "key-" + DeploymentIds.generate(),
        FINGERPRINT,
        "owner",
        DeploymentSource.API,
        NOW,
        Collections.singletonList(operation));
  }

  private static boolean isWindows() {
    return System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("windows");
  }

  private static boolean isPosix() {
    return FileSystems.getDefault().supportedFileAttributeViews().contains("posix");
  }
}
