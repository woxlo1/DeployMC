package io.github.woxlo1.deploymc.core.webhook;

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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WebhookDeliveryStoreTest {

  private static final String ID = "dlv_0123456789abcdefghijklmnop";
  private static final String WEBHOOK_ID = "wh_0123456789abcdefghijklmnop";
  private static final String EVENT_ID = "evt_0123456789abcdefghijklmnop";
  private static final Instant INSTANT = Instant.parse("2026-12-12T00:00:00Z");

  @TempDir Path tempDir;

  @Test
  void loadsEmptyDirectoryAndRoundTripsADelivery() throws Exception {
    Path directory = tempDir.resolve("deliveries.d");
    WebhookDeliveryStore store = WebhookDeliveryStore.load(directory);
    assertTrue(directory.toFile().isDirectory());
    assertTrue(store.list().isEmpty());
    assertFalse(store.find(ID).isPresent());

    store.write(delivery(ID, WebhookDelivery.State.FAILED));

    WebhookDeliveryStore reloaded = WebhookDeliveryStore.load(directory);
    assertEquals(1, reloaded.list().size());
    assertEquals(ID, reloaded.list().get(0).id());
    assertEquals(
        delivery(ID, WebhookDelivery.State.FAILED).toJson(), reloaded.find(ID).get().toJson());
  }

  @Test
  void writeRejectsDuplicateIds() throws Exception {
    Path directory = tempDir.resolve("deliveries.d");
    WebhookDeliveryStore store = WebhookDeliveryStore.load(directory);
    store.write(delivery(ID, WebhookDelivery.State.FAILED));

    WebhookDeliveryStoreException failure =
        assertThrows(
            WebhookDeliveryStoreException.class,
            () -> store.write(delivery(ID, WebhookDelivery.State.DELIVERED)));
    assertEquals(WebhookDeliveryStoreException.Reason.RECORD, failure.reason());
  }

  @Test
  void refusesNonDirectoryDeliveryPath() throws Exception {
    Path file = tempDir.resolve("deliveries.d");
    Files.write(file, "not a directory".getBytes(StandardCharsets.UTF_8));

    assertEquals(
        WebhookDeliveryStoreException.Reason.DIRECTORY,
        assertThrows(WebhookDeliveryStoreException.class, () -> WebhookDeliveryStore.load(file))
            .reason());
  }

  @Test
  void rejectsCorruptNonCanonicalAndMismatchedFiles() throws Exception {
    Path directory = tempDir.resolve("deliveries.d");
    WebhookDeliveryStore.load(directory);
    Path file = directory.resolve(ID + ".json");

    Files.write(file, "{not json".getBytes(StandardCharsets.UTF_8));
    assertEquals(
        WebhookDeliveryStoreException.Reason.RECORD,
        assertThrows(
                WebhookDeliveryStoreException.class, () -> WebhookDeliveryStore.load(directory))
            .reason());

    Files.write(
        file,
        delivery(ID, WebhookDelivery.State.FAILED)
            .toJson()
            .replace("{", "{ ")
            .getBytes(StandardCharsets.UTF_8));
    assertEquals(
        WebhookDeliveryStoreException.Reason.RECORD,
        assertThrows(
                WebhookDeliveryStoreException.class, () -> WebhookDeliveryStore.load(directory))
            .reason());

    Files.delete(file);
    Files.write(
        directory.resolve("different.json"),
        delivery(ID, WebhookDelivery.State.FAILED).toJsonBytes());
    assertEquals(
        WebhookDeliveryStoreException.Reason.RECORD,
        assertThrows(
                WebhookDeliveryStoreException.class, () -> WebhookDeliveryStore.load(directory))
            .reason());
  }

  @Test
  void rejectsUnexpectedFileNames() throws Exception {
    Path directory = tempDir.resolve("deliveries.d");
    WebhookDeliveryStore.load(directory);
    Files.write(directory.resolve("notes.txt"), "x".getBytes(StandardCharsets.UTF_8));

    assertEquals(
        WebhookDeliveryStoreException.Reason.RECORD,
        assertThrows(
                WebhookDeliveryStoreException.class, () -> WebhookDeliveryStore.load(directory))
            .reason());
  }

  @Test
  void rejectsOversizedFiles() throws Exception {
    Path directory = tempDir.resolve("deliveries.d");
    WebhookDeliveryStore.load(directory);
    byte[] oversized = new byte[WebhookDeliveryStore.MAX_FILE_BYTES + 1];
    Files.write(directory.resolve(ID + ".json"), oversized);

    assertEquals(
        WebhookDeliveryStoreException.Reason.RECORD,
        assertThrows(
                WebhookDeliveryStoreException.class, () -> WebhookDeliveryStore.load(directory))
            .reason());
  }

  @Test
  void rejectsDirectoriesWithTooManyFiles() throws Exception {
    Path directory = tempDir.resolve("deliveries.d");
    WebhookDeliveryStore.load(directory);
    for (int index = 0; index <= WebhookDeliveryStore.MAX_RECORDS; index++) {
      Files.createFile(directory.resolve(String.format("dlv_%026d.json", Integer.valueOf(index))));
    }

    assertEquals(
        WebhookDeliveryStoreException.Reason.DIRECTORY,
        assertThrows(
                WebhookDeliveryStoreException.class, () -> WebhookDeliveryStore.load(directory))
            .reason());
  }

  @Test
  void replaceAtomicallyRewritesARecord() throws Exception {
    Path directory = tempDir.resolve("deliveries.d");
    WebhookDeliveryStore store = WebhookDeliveryStore.load(directory);
    WebhookDelivery original = delivery(ID, WebhookDelivery.State.FAILED);
    store.write(original);
    WebhookDelivery updated =
        WebhookDelivery.create(
            ID,
            WEBHOOK_ID,
            EVENT_ID,
            WebhookDelivery.State.DELIVERED,
            2,
            200,
            "",
            INSTANT,
            INSTANT.plusSeconds(60),
            INSTANT.plusSeconds(60));

    assertEquals(updated.toJson(), store.replace(original, updated).toJson());
    assertEquals(updated.toJson(), store.find(ID).get().toJson());

    WebhookDelivery reloaded = WebhookDeliveryStore.load(directory).find(ID).get();
    assertEquals(updated.toJson(), reloaded.toJson());
  }

  @Test
  void replaceFailsClosedOnCompareAndSwapConflict() throws Exception {
    Path directory = tempDir.resolve("deliveries.d");
    WebhookDeliveryStore store = WebhookDeliveryStore.load(directory);
    WebhookDelivery original = delivery(ID, WebhookDelivery.State.FAILED);
    store.write(original);
    WebhookDelivery concurrent = delivery(ID, WebhookDelivery.State.DEAD_LETTER);
    Files.write(directory.resolve(ID + ".json"), concurrent.toJsonBytes());

    WebhookDeliveryStoreException failure =
        assertThrows(
            WebhookDeliveryStoreException.class,
            () -> store.replace(original, delivery(ID, WebhookDelivery.State.DELIVERED)));
    assertEquals(WebhookDeliveryStoreException.Reason.RECORD, failure.reason());
  }

  @Test
  void replaceRejectsUnknownIdsAndIdChanges() throws Exception {
    Path directory = tempDir.resolve("deliveries.d");
    WebhookDeliveryStore store = WebhookDeliveryStore.load(directory);
    WebhookDelivery original = delivery(ID, WebhookDelivery.State.FAILED);

    assertEquals(
        WebhookDeliveryStoreException.Reason.RECORD,
        assertThrows(
                WebhookDeliveryStoreException.class,
                () -> store.replace(original, delivery(ID, WebhookDelivery.State.DELIVERED)))
            .reason());

    store.write(original);
    WebhookDelivery differentId =
        delivery("dlv_abcdefghijklmnopqrstuvwxyz", WebhookDelivery.State.DELIVERED);
    assertEquals(
        WebhookDeliveryStoreException.Reason.RECORD,
        assertThrows(
                WebhookDeliveryStoreException.class, () -> store.replace(original, differentId))
            .reason());
  }

  @Test
  void deleteRemovesTheRecordAndFile() throws Exception {
    Path directory = tempDir.resolve("deliveries.d");
    WebhookDeliveryStore store = WebhookDeliveryStore.load(directory);
    store.write(delivery(ID, WebhookDelivery.State.FAILED));

    store.delete(ID);

    assertTrue(store.list().isEmpty());
    assertFalse(Files.exists(directory.resolve(ID + ".json")));
    assertTrue(WebhookDeliveryStore.load(directory).list().isEmpty());
  }

  @Test
  void deleteRejectsUnknownIds() throws Exception {
    WebhookDeliveryStore store = WebhookDeliveryStore.load(tempDir.resolve("deliveries.d"));

    assertEquals(
        WebhookDeliveryStoreException.Reason.RECORD,
        assertThrows(WebhookDeliveryStoreException.class, () -> store.delete(ID)).reason());
  }

  @Test
  void removesStaleTemporaryFilesDuringLoad() throws Exception {
    Path directory = tempDir.resolve("deliveries.d");
    WebhookDeliveryStore.load(directory);
    Path stale = directory.resolve(".webhook-delivery-" + ID + "-abc123.tmp");
    Files.write(stale, "metadata only".getBytes(StandardCharsets.UTF_8));

    WebhookDeliveryStore reloaded = WebhookDeliveryStore.load(directory);

    assertFalse(Files.exists(stale));
    assertTrue(reloaded.list().isEmpty());
  }

  @Test
  void restrictsDirectoryAndRecordPermissionsWherePosixIsSupported() throws Exception {
    Path directory = tempDir.resolve("deliveries.d");
    WebhookDeliveryStore store = WebhookDeliveryStore.load(directory);
    store.write(delivery(ID, WebhookDelivery.State.FAILED));
    Path file = directory.resolve(ID + ".json");
    assumeTrue(Files.getFileStore(file).supportsFileAttributeView("posix"));

    assertEquals(
        PosixFilePermissions.fromString("rwx------"), Files.getPosixFilePermissions(directory));
    assertEquals(PosixFilePermissions.fromString("rw-------"), Files.getPosixFilePermissions(file));
  }

  private static WebhookDelivery delivery(String id, WebhookDelivery.State state) {
    return WebhookDelivery.create(
        id, WEBHOOK_ID, EVENT_ID, state, 1, 500, "webhooks.failed", INSTANT, INSTANT, INSTANT);
  }
}
