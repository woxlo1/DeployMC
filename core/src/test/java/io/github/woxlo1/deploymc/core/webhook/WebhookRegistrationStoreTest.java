package io.github.woxlo1.deploymc.core.webhook;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Instant;
import java.util.EnumSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WebhookRegistrationStoreTest {

  private static final String ID = "wh_0123456789abcdefghijklmnop";
  private static final String TARGET = "https://hooks.example.com/deploy";
  private static final Instant CREATED = Instant.parse("2026-12-12T00:00:00Z");
  private static final Instant UPDATED = Instant.parse("2026-12-12T01:00:00Z");
  private static final byte[] SECRET =
      "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.US_ASCII);
  private static final byte[] NEW_SECRET =
      "fedcba9876543210fedcba9876543210".getBytes(StandardCharsets.US_ASCII);

  @TempDir Path tempDir;

  @Test
  void loadsEmptyDirectoryAndRoundTripsRegistration() throws Exception {
    Path directory = tempDir.resolve("webhooks.d");
    WebhookRegistrationStore store = WebhookRegistrationStore.load(directory);
    assertTrue(directory.toFile().isDirectory());
    assertTrue(store.list().isEmpty());

    store.write(registration(ID, TARGET, SECRET));

    WebhookRegistrationStore reloaded = WebhookRegistrationStore.load(directory);
    assertEquals(1, reloaded.list().size());
    assertEquals(ID, reloaded.list().get(0).id());
    assertEquals(TARGET, reloaded.list().get(0).targetUrl());
    assertArrayEquals(SECRET, reloaded.list().get(0).signingSecret());
  }

  @Test
  void writeRejectsDuplicateIds() throws Exception {
    Path directory = tempDir.resolve("webhooks.d");
    WebhookRegistrationStore store = WebhookRegistrationStore.load(directory);
    store.write(registration(ID, TARGET, SECRET));

    WebhookRegistrationStoreException failure =
        assertThrows(
            WebhookRegistrationStoreException.class,
            () -> store.write(registration(ID, TARGET, NEW_SECRET)));
    assertEquals(WebhookRegistrationStoreException.Reason.RECORD, failure.reason());
  }

  @Test
  void refusesNonDirectoryRegistrationPath() throws Exception {
    Path file = tempDir.resolve("webhooks.d");
    Files.write(file, "not a directory".getBytes(StandardCharsets.UTF_8));

    assertEquals(
        WebhookRegistrationStoreException.Reason.DIRECTORY,
        assertThrows(
                WebhookRegistrationStoreException.class, () -> WebhookRegistrationStore.load(file))
            .reason());
  }

  @Test
  void rejectsCorruptNonCanonicalAndMismatchedFiles() throws Exception {
    Path directory = tempDir.resolve("webhooks.d");
    WebhookRegistrationStore.load(directory);
    Path file = directory.resolve(ID + ".json");

    Files.write(file, "{not json".getBytes(StandardCharsets.UTF_8));
    assertEquals(
        WebhookRegistrationStoreException.Reason.RECORD,
        assertThrows(
                WebhookRegistrationStoreException.class,
                () -> WebhookRegistrationStore.load(directory))
            .reason());

    Files.write(
        file,
        registration(ID, TARGET, SECRET)
            .toPersistedJson()
            .replace("{", "{ ")
            .getBytes(StandardCharsets.UTF_8));
    assertEquals(
        WebhookRegistrationStoreException.Reason.RECORD,
        assertThrows(
                WebhookRegistrationStoreException.class,
                () -> WebhookRegistrationStore.load(directory))
            .reason());

    Files.delete(file);
    Files.write(
        directory.resolve("different.json"),
        registration(ID, TARGET, SECRET).toPersistedJson().getBytes(StandardCharsets.UTF_8));
    assertEquals(
        WebhookRegistrationStoreException.Reason.RECORD,
        assertThrows(
                WebhookRegistrationStoreException.class,
                () -> WebhookRegistrationStore.load(directory))
            .reason());
  }

  @Test
  void rejectsUnexpectedFileNames() throws Exception {
    Path directory = tempDir.resolve("webhooks.d");
    WebhookRegistrationStore.load(directory);
    Files.write(directory.resolve("notes.txt"), "x".getBytes(StandardCharsets.UTF_8));

    assertEquals(
        WebhookRegistrationStoreException.Reason.RECORD,
        assertThrows(
                WebhookRegistrationStoreException.class,
                () -> WebhookRegistrationStore.load(directory))
            .reason());
  }

  @Test
  void rejectsOversizedFiles() throws Exception {
    Path directory = tempDir.resolve("webhooks.d");
    WebhookRegistrationStore.load(directory);
    byte[] oversized = new byte[WebhookRegistrationStore.MAX_FILE_BYTES + 1];
    Files.write(directory.resolve(ID + ".json"), oversized);

    assertEquals(
        WebhookRegistrationStoreException.Reason.RECORD,
        assertThrows(
                WebhookRegistrationStoreException.class,
                () -> WebhookRegistrationStore.load(directory))
            .reason());
  }

  @Test
  void rejectsDirectoriesWithTooManyFiles() throws Exception {
    Path directory = tempDir.resolve("webhooks.d");
    WebhookRegistrationStore.load(directory);
    for (int index = 0; index <= WebhookRegistrationStore.MAX_RECORDS; index++) {
      Files.createFile(directory.resolve(String.format("wh_%026d.json", Integer.valueOf(index))));
    }

    assertEquals(
        WebhookRegistrationStoreException.Reason.DIRECTORY,
        assertThrows(
                WebhookRegistrationStoreException.class,
                () -> WebhookRegistrationStore.load(directory))
            .reason());
  }

  @Test
  void replaceAtomicallyRewritesARecord() throws Exception {
    Path directory = tempDir.resolve("webhooks.d");
    WebhookRegistrationStore store = WebhookRegistrationStore.load(directory);
    WebhookRegistration original = registration(ID, TARGET, SECRET);
    store.write(original);
    WebhookRegistration updated =
        WebhookRegistration.create(
            ID,
            "https://hooks.example.com/v2",
            EnumSet.of(WebhookEventType.SNAPSHOT_CREATED),
            false,
            CREATED,
            UPDATED.plusSeconds(60),
            NEW_SECRET);

    assertEquals(updated, store.replace(original, updated));
    assertEquals(updated, store.list().get(0));

    WebhookRegistration reloaded = WebhookRegistrationStore.load(directory).list().get(0);
    assertEquals(updated, reloaded);
    assertArrayEquals(NEW_SECRET, reloaded.signingSecret());
  }

  @Test
  void replaceFailsClosedOnCompareAndSwapConflict() throws Exception {
    Path directory = tempDir.resolve("webhooks.d");
    WebhookRegistrationStore store = WebhookRegistrationStore.load(directory);
    WebhookRegistration original = registration(ID, TARGET, SECRET);
    store.write(original);
    WebhookRegistration concurrent =
        registration(ID, "https://hooks.example.com/other", NEW_SECRET);
    Files.write(
        directory.resolve(ID + ".json"),
        concurrent.toPersistedJson().getBytes(StandardCharsets.UTF_8));

    WebhookRegistrationStoreException failure =
        assertThrows(
            WebhookRegistrationStoreException.class,
            () -> store.replace(original, registration(ID, TARGET, NEW_SECRET)));
    assertEquals(WebhookRegistrationStoreException.Reason.RECORD, failure.reason());
  }

  @Test
  void replaceRejectsUnknownIdsAndIdChanges() throws Exception {
    Path directory = tempDir.resolve("webhooks.d");
    WebhookRegistrationStore store = WebhookRegistrationStore.load(directory);
    WebhookRegistration original = registration(ID, TARGET, SECRET);

    assertEquals(
        WebhookRegistrationStoreException.Reason.RECORD,
        assertThrows(
                WebhookRegistrationStoreException.class,
                () -> store.replace(original, registration(ID, TARGET, NEW_SECRET)))
            .reason());

    store.write(original);
    WebhookRegistration differentId =
        registration("wh_abcdefghijklmnopqrstuvwxyz", TARGET, NEW_SECRET);
    assertEquals(
        WebhookRegistrationStoreException.Reason.RECORD,
        assertThrows(
                WebhookRegistrationStoreException.class, () -> store.replace(original, differentId))
            .reason());
  }

  @Test
  void deleteRemovesTheRecordAndFile() throws Exception {
    Path directory = tempDir.resolve("webhooks.d");
    WebhookRegistrationStore store = WebhookRegistrationStore.load(directory);
    store.write(registration(ID, TARGET, SECRET));

    store.delete(ID);

    assertTrue(store.list().isEmpty());
    assertFalse(Files.exists(directory.resolve(ID + ".json")));
    assertTrue(WebhookRegistrationStore.load(directory).list().isEmpty());
  }

  @Test
  void deleteRejectsUnknownIds() throws Exception {
    WebhookRegistrationStore store = WebhookRegistrationStore.load(tempDir.resolve("webhooks.d"));

    assertEquals(
        WebhookRegistrationStoreException.Reason.RECORD,
        assertThrows(WebhookRegistrationStoreException.class, () -> store.delete(ID)).reason());
  }

  @Test
  void removesStaleTemporaryFilesDuringLoad() throws Exception {
    Path directory = tempDir.resolve("webhooks.d");
    WebhookRegistrationStore.load(directory);
    Path stale = directory.resolve(".webhook-" + ID + "-abc123.tmp");
    Files.write(stale, "metadata only".getBytes(StandardCharsets.UTF_8));

    WebhookRegistrationStore reloaded = WebhookRegistrationStore.load(directory);

    assertFalse(Files.exists(stale));
    assertTrue(reloaded.list().isEmpty());
  }

  @Test
  void restrictsDirectoryAndRecordPermissionsWherePosixIsSupported() throws Exception {
    Path directory = tempDir.resolve("webhooks.d");
    WebhookRegistrationStore store = WebhookRegistrationStore.load(directory);
    store.write(registration(ID, TARGET, SECRET));
    Path file = directory.resolve(ID + ".json");
    assumeTrue(Files.getFileStore(file).supportsFileAttributeView("posix"));

    assertEquals(
        PosixFilePermissions.fromString("rwx------"), Files.getPosixFilePermissions(directory));
    assertEquals(PosixFilePermissions.fromString("rw-------"), Files.getPosixFilePermissions(file));
  }

  private static WebhookRegistration registration(String id, String target, byte[] secret) {
    return WebhookRegistration.create(
        id,
        target,
        EnumSet.of(WebhookEventType.DEPLOYMENT_STATE, WebhookEventType.FILE_CHANGED),
        true,
        CREATED,
        UPDATED,
        secret);
  }
}
