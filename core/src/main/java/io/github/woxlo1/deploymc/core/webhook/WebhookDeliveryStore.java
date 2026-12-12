package io.github.woxlo1.deploymc.core.webhook;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;

/**
 * Loads and writes webhook delivery records under a host-controlled directory.
 *
 * <p>Each delivery is one {@code <id>.json} file written through a temporary file and an atomic
 * move, with POSIX {@code rw-------} permissions where supported. The directory is bounded to 4096
 * records of at most 64 KiB, all mutations are serialized in process, and {@link
 * #replace(WebhookDelivery, WebhookDelivery)} re-reads and byte-compares the target before
 * replacing it so a concurrent change fails closed.
 */
public final class WebhookDeliveryStore {

  /** Maximum number of delivery files in one directory. */
  public static final int MAX_RECORDS = 4096;

  /** Maximum bytes accepted for one delivery file. */
  public static final int MAX_FILE_BYTES = 64 * 1024;

  private static final Pattern FILE_NAME = Pattern.compile("^[A-Za-z0-9_-]{1,64}\\.json$");
  private static final Pattern TEMP_FILE =
      Pattern.compile("^\\.webhook-delivery-[A-Za-z0-9_-]{1,64}-[A-Za-z0-9]+\\.tmp$");

  private final Path directory;
  private final Object writeLock = new Object();
  private final CopyOnWriteArrayList<WebhookDelivery> deliveries;
  private final Map<String, byte[]> contents = new HashMap<String, byte[]>();

  private WebhookDeliveryStore(Path directory, List<ParsedRecord> parsedRecords) {
    this.directory = directory;
    List<WebhookDelivery> loaded = new ArrayList<WebhookDelivery>();
    for (ParsedRecord parsed : parsedRecords) {
      loaded.add(parsed.delivery);
      contents.put(parsed.delivery.id(), parsed.bytes);
    }
    this.deliveries = new CopyOnWriteArrayList<WebhookDelivery>(loaded);
  }

  /** Ensures the delivery directory exists and loads every record in it. */
  public static WebhookDeliveryStore load(Path directory) throws WebhookDeliveryStoreException {
    Objects.requireNonNull(directory, "directory");
    Path absolute = directory.toAbsolutePath().normalize();
    try {
      if (Files.exists(absolute, LinkOption.NOFOLLOW_LINKS)) {
        if (!Files.isDirectory(absolute, LinkOption.NOFOLLOW_LINKS)) {
          throw new WebhookDeliveryStoreException(
              WebhookDeliveryStoreException.Reason.DIRECTORY,
              "webhook delivery directory is not a directory");
        }
      } else {
        Files.createDirectories(absolute);
        restrictPermissions(absolute, "rwx------");
      }
    } catch (IOException exception) {
      throw new WebhookDeliveryStoreException(
          WebhookDeliveryStoreException.Reason.DIRECTORY,
          "cannot prepare webhook delivery directory",
          exception);
    }

    List<Path> files = new ArrayList<Path>();
    try (DirectoryStream<Path> stream = Files.newDirectoryStream(absolute)) {
      for (Path entry : stream) {
        String name = entry.getFileName().toString();
        if (TEMP_FILE.matcher(name).matches()) {
          if (Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS)) {
            Files.deleteIfExists(entry);
          }
          continue;
        }
        if (Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS)) {
          files.add(entry);
        }
      }
    } catch (IOException exception) {
      throw new WebhookDeliveryStoreException(
          WebhookDeliveryStoreException.Reason.DIRECTORY,
          "cannot list webhook delivery directory",
          exception);
    }
    Collections.sort(files);
    if (files.size() > MAX_RECORDS) {
      throw new WebhookDeliveryStoreException(
          WebhookDeliveryStoreException.Reason.DIRECTORY,
          "webhook delivery directory contains too many files");
    }

    List<ParsedRecord> parsedRecords = new ArrayList<ParsedRecord>();
    Set<String> ids = new HashSet<String>();
    for (Path file : files) {
      String name = file.getFileName().toString();
      if (!FILE_NAME.matcher(name).matches()) {
        throw new WebhookDeliveryStoreException(
            WebhookDeliveryStoreException.Reason.RECORD,
            "unexpected file name in webhook delivery directory: " + name);
      }
      ParsedRecord parsed = parse(file, name.substring(0, name.length() - 5));
      if (!ids.add(parsed.delivery.id())) {
        throw new WebhookDeliveryStoreException(
            WebhookDeliveryStoreException.Reason.RECORD, "duplicate delivery id: " + name);
      }
      parsedRecords.add(parsed);
    }
    return new WebhookDeliveryStore(absolute, parsedRecords);
  }

  public Path directory() {
    return directory;
  }

  /** Snapshot of delivery records in load and write order. */
  public List<WebhookDelivery> list() {
    return Collections.unmodifiableList(new ArrayList<WebhookDelivery>(deliveries));
  }

  /** Returns the record with this id, or empty when it has never been stored. */
  public Optional<WebhookDelivery> find(String id) {
    Objects.requireNonNull(id, "id");
    for (WebhookDelivery delivery : deliveries) {
      if (delivery.id().equals(id)) {
        return Optional.of(delivery);
      }
    }
    return Optional.empty();
  }

  /** Creates a new delivery file. Fails if the id already exists; never overwrites. */
  public void write(WebhookDelivery delivery) throws WebhookDeliveryStoreException {
    Objects.requireNonNull(delivery, "delivery");
    synchronized (writeLock) {
      if (deliveries.size() >= MAX_RECORDS) {
        throw new WebhookDeliveryStoreException(
            WebhookDeliveryStoreException.Reason.RECORD, "too many webhook deliveries");
      }
      for (WebhookDelivery existing : deliveries) {
        if (existing.id().equals(delivery.id())) {
          throw new WebhookDeliveryStoreException(
              WebhookDeliveryStoreException.Reason.RECORD, "duplicate delivery id");
        }
      }
      byte[] bytes = serialize(delivery);
      Path target = directory.resolve(delivery.id() + ".json");
      Path temporary = null;
      try {
        temporary =
            Files.createTempFile(directory, ".webhook-delivery-" + delivery.id() + "-", ".tmp");
        restrictPermissions(temporary, "rw-------");
        Files.write(
            temporary, bytes, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
        Files.createLink(target, temporary);
        deliveries.add(delivery);
        contents.put(delivery.id(), bytes);
      } catch (IOException exception) {
        throw new WebhookDeliveryStoreException(
            WebhookDeliveryStoreException.Reason.IO, "cannot write webhook delivery", exception);
      } finally {
        deleteTemporary(temporary);
      }
    }
  }

  /**
   * Re-reads and compares the target before replacing it with a bounded atomic move. The id cannot
   * change and a concurrently modified file fails closed.
   */
  public WebhookDelivery replace(WebhookDelivery expected, WebhookDelivery updated)
      throws WebhookDeliveryStoreException {
    Objects.requireNonNull(expected, "expected");
    Objects.requireNonNull(updated, "updated");
    synchronized (writeLock) {
      if (!expected.id().equals(updated.id())) {
        throw new WebhookDeliveryStoreException(
            WebhookDeliveryStoreException.Reason.RECORD, "delivery id cannot change");
      }
      int index = indexOf(expected.id());
      if (index < 0) {
        throw new WebhookDeliveryStoreException(
            WebhookDeliveryStoreException.Reason.RECORD, "unknown delivery id");
      }
      byte[] expectedBytes = contents.get(expected.id());
      if (expectedBytes == null) {
        throw new WebhookDeliveryStoreException(
            WebhookDeliveryStoreException.Reason.RECORD, "missing webhook delivery contents");
      }
      Path target = directory.resolve(expected.id() + ".json");
      Path temporary = null;
      try {
        ParsedRecord current = parse(target, expected.id());
        if (!Arrays.equals(expectedBytes, current.bytes)) {
          throw new WebhookDeliveryStoreException(
              WebhookDeliveryStoreException.Reason.RECORD, "webhook delivery changed concurrently");
        }
        byte[] updatedBytes = serialize(updated);
        temporary =
            Files.createTempFile(directory, ".webhook-delivery-" + expected.id() + "-", ".tmp");
        restrictPermissions(temporary, "rw-------");
        Files.write(
            temporary,
            updatedBytes,
            StandardOpenOption.TRUNCATE_EXISTING,
            StandardOpenOption.WRITE);
        if (!Arrays.equals(expectedBytes, Files.readAllBytes(target))) {
          throw new WebhookDeliveryStoreException(
              WebhookDeliveryStoreException.Reason.RECORD,
              "webhook delivery changed during replace");
        }
        Files.move(
            temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        deliveries.set(index, updated);
        contents.put(updated.id(), updatedBytes);
        return updated;
      } catch (IOException exception) {
        throw new WebhookDeliveryStoreException(
            WebhookDeliveryStoreException.Reason.IO, "cannot replace webhook delivery", exception);
      } finally {
        deleteTemporary(temporary);
      }
    }
  }

  /** Deletes one delivery file. An unknown id fails instead of silently succeeding. */
  public void delete(String id) throws WebhookDeliveryStoreException {
    Objects.requireNonNull(id, "id");
    synchronized (writeLock) {
      int index = indexOf(id);
      if (index < 0) {
        throw new WebhookDeliveryStoreException(
            WebhookDeliveryStoreException.Reason.RECORD, "unknown delivery id");
      }
      Path target = directory.resolve(id + ".json");
      try {
        if (!Files.deleteIfExists(target)) {
          throw new WebhookDeliveryStoreException(
              WebhookDeliveryStoreException.Reason.RECORD, "missing webhook delivery file");
        }
      } catch (IOException exception) {
        throw new WebhookDeliveryStoreException(
            WebhookDeliveryStoreException.Reason.IO, "cannot delete webhook delivery", exception);
      }
      deliveries.remove(index);
      contents.remove(id);
    }
  }

  private int indexOf(String id) {
    for (int position = 0; position < deliveries.size(); position++) {
      if (deliveries.get(position).id().equals(id)) {
        return position;
      }
    }
    return -1;
  }

  private static ParsedRecord parse(Path file, String expectedId)
      throws WebhookDeliveryStoreException {
    String name = file.getFileName().toString();
    byte[] bytes;
    try {
      bytes = Files.readAllBytes(file);
    } catch (IOException exception) {
      throw new WebhookDeliveryStoreException(
          WebhookDeliveryStoreException.Reason.IO,
          "cannot read webhook delivery: " + name,
          exception);
    }
    if (bytes.length > MAX_FILE_BYTES) {
      throw new WebhookDeliveryStoreException(
          WebhookDeliveryStoreException.Reason.RECORD, "webhook delivery is too large: " + name);
    }
    WebhookDelivery delivery;
    try {
      delivery = WebhookDelivery.parse(bytes);
    } catch (IllegalArgumentException invalid) {
      throw new WebhookDeliveryStoreException(
          WebhookDeliveryStoreException.Reason.RECORD,
          "invalid webhook delivery: " + name,
          invalid);
    }
    if (!delivery.id().equals(expectedId)) {
      throw new WebhookDeliveryStoreException(
          WebhookDeliveryStoreException.Reason.RECORD,
          "delivery id must match its file name: " + name);
    }
    return new ParsedRecord(delivery, bytes);
  }

  private static byte[] serialize(WebhookDelivery delivery) throws WebhookDeliveryStoreException {
    byte[] bytes = delivery.toJson().getBytes(StandardCharsets.UTF_8);
    if (bytes.length > MAX_FILE_BYTES) {
      throw new WebhookDeliveryStoreException(
          WebhookDeliveryStoreException.Reason.RECORD, "webhook delivery is too large");
    }
    return bytes;
  }

  private static void deleteTemporary(Path temporary) {
    if (temporary == null) {
      return;
    }
    try {
      Files.deleteIfExists(temporary);
    } catch (IOException ignored) {
      // A leftover metadata-only temp file is removed by the next load.
    }
  }

  private static void restrictPermissions(Path path, String mode) throws IOException {
    if (!Files.getFileStore(path).supportsFileAttributeView("posix")) {
      return;
    }
    Set<PosixFilePermission> permissions = PosixFilePermissions.fromString(mode);
    Files.setPosixFilePermissions(path, permissions);
  }

  private static final class ParsedRecord {
    private final WebhookDelivery delivery;
    private final byte[] bytes;

    private ParsedRecord(WebhookDelivery delivery, byte[] bytes) {
      this.delivery = delivery;
      this.bytes = bytes;
    }
  }
}
