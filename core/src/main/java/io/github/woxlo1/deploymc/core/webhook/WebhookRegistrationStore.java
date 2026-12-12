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
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;

/**
 * Loads and writes webhook registration records under a host-controlled directory.
 *
 * <p>Each registration is one {@code <id>.json} file written through a temporary file and an atomic
 * move, with POSIX {@code rw-------} permissions where supported. All mutations are serialized in
 * process, and {@link #replace(WebhookRegistration, WebhookRegistration)} re-reads and
 * byte-compares the target before replacing it so a concurrent change fails closed. Record files
 * contain the signing secret; nothing here logs or returns it through a public accessor.
 */
public final class WebhookRegistrationStore {

  /** Maximum number of registration files in one directory. */
  public static final int MAX_RECORDS = 1024;

  /** Maximum bytes accepted for one registration file. */
  public static final int MAX_FILE_BYTES = 64 * 1024;

  private static final Pattern FILE_NAME = Pattern.compile("^[A-Za-z0-9_-]{1,64}\\.json$");
  private static final Pattern TEMP_FILE =
      Pattern.compile("^\\.webhook-[A-Za-z0-9_-]{1,64}-[A-Za-z0-9]+\\.tmp$");

  private final Path directory;
  private final Object writeLock = new Object();
  private final CopyOnWriteArrayList<WebhookRegistration> registrations;
  private final Map<String, byte[]> contents = new HashMap<String, byte[]>();

  private WebhookRegistrationStore(Path directory, List<ParsedRecord> parsedRecords) {
    this.directory = directory;
    List<WebhookRegistration> loaded = new ArrayList<WebhookRegistration>();
    for (ParsedRecord parsed : parsedRecords) {
      loaded.add(parsed.registration);
      contents.put(parsed.registration.id(), parsed.bytes);
    }
    this.registrations = new CopyOnWriteArrayList<WebhookRegistration>(loaded);
  }

  /** Ensures the registration directory exists and loads every record in it. */
  public static WebhookRegistrationStore load(Path directory)
      throws WebhookRegistrationStoreException {
    Objects.requireNonNull(directory, "directory");
    Path absolute = directory.toAbsolutePath().normalize();
    try {
      if (Files.exists(absolute, LinkOption.NOFOLLOW_LINKS)) {
        if (!Files.isDirectory(absolute, LinkOption.NOFOLLOW_LINKS)) {
          throw new WebhookRegistrationStoreException(
              WebhookRegistrationStoreException.Reason.DIRECTORY,
              "webhook directory is not a directory");
        }
      } else {
        Files.createDirectories(absolute);
        restrictPermissions(absolute, "rwx------");
      }
    } catch (IOException exception) {
      throw new WebhookRegistrationStoreException(
          WebhookRegistrationStoreException.Reason.DIRECTORY,
          "cannot prepare webhook directory",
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
      throw new WebhookRegistrationStoreException(
          WebhookRegistrationStoreException.Reason.DIRECTORY,
          "cannot list webhook directory",
          exception);
    }
    Collections.sort(files);
    if (files.size() > MAX_RECORDS) {
      throw new WebhookRegistrationStoreException(
          WebhookRegistrationStoreException.Reason.DIRECTORY,
          "webhook directory contains too many files");
    }

    List<ParsedRecord> parsedRecords = new ArrayList<ParsedRecord>();
    Set<String> ids = new HashSet<String>();
    for (Path file : files) {
      String name = file.getFileName().toString();
      if (!FILE_NAME.matcher(name).matches()) {
        throw new WebhookRegistrationStoreException(
            WebhookRegistrationStoreException.Reason.RECORD,
            "unexpected file name in webhook directory: " + name);
      }
      ParsedRecord parsed = parse(file, name.substring(0, name.length() - 5));
      if (!ids.add(parsed.registration.id())) {
        throw new WebhookRegistrationStoreException(
            WebhookRegistrationStoreException.Reason.RECORD, "duplicate webhook id: " + name);
      }
      parsedRecords.add(parsed);
    }
    return new WebhookRegistrationStore(absolute, parsedRecords);
  }

  public Path directory() {
    return directory;
  }

  /** Snapshot of registrations in load and write order. */
  public List<WebhookRegistration> list() {
    return Collections.unmodifiableList(new ArrayList<WebhookRegistration>(registrations));
  }

  /** Creates a new registration file. Fails if the id already exists; never overwrites. */
  public void write(WebhookRegistration registration) throws WebhookRegistrationStoreException {
    Objects.requireNonNull(registration, "registration");
    synchronized (writeLock) {
      if (registrations.size() >= MAX_RECORDS) {
        throw new WebhookRegistrationStoreException(
            WebhookRegistrationStoreException.Reason.RECORD, "too many webhook registrations");
      }
      for (WebhookRegistration existing : registrations) {
        if (existing.id().equals(registration.id())) {
          throw new WebhookRegistrationStoreException(
              WebhookRegistrationStoreException.Reason.RECORD, "duplicate webhook id");
        }
      }
      byte[] bytes = serialize(registration);
      Path target = directory.resolve(registration.id() + ".json");
      Path temporary = null;
      try {
        temporary = Files.createTempFile(directory, ".webhook-" + registration.id() + "-", ".tmp");
        restrictPermissions(temporary, "rw-------");
        Files.write(
            temporary, bytes, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
        Files.createLink(target, temporary);
        registrations.add(registration);
        contents.put(registration.id(), bytes);
      } catch (IOException exception) {
        throw new WebhookRegistrationStoreException(
            WebhookRegistrationStoreException.Reason.IO,
            "cannot write webhook registration",
            exception);
      } finally {
        deleteTemporary(temporary);
      }
    }
  }

  /**
   * Re-reads and compares the target before replacing it with a bounded atomic move. The id cannot
   * change and a concurrently modified file fails closed.
   */
  public WebhookRegistration replace(WebhookRegistration expected, WebhookRegistration updated)
      throws WebhookRegistrationStoreException {
    Objects.requireNonNull(expected, "expected");
    Objects.requireNonNull(updated, "updated");
    synchronized (writeLock) {
      if (!expected.id().equals(updated.id())) {
        throw new WebhookRegistrationStoreException(
            WebhookRegistrationStoreException.Reason.RECORD, "webhook id cannot change");
      }
      int index = indexOf(expected.id());
      if (index < 0) {
        throw new WebhookRegistrationStoreException(
            WebhookRegistrationStoreException.Reason.RECORD, "unknown webhook id");
      }
      byte[] expectedBytes = contents.get(expected.id());
      if (expectedBytes == null) {
        throw new WebhookRegistrationStoreException(
            WebhookRegistrationStoreException.Reason.RECORD,
            "missing webhook registration contents");
      }
      Path target = directory.resolve(expected.id() + ".json");
      Path temporary = null;
      try {
        ParsedRecord current = parse(target, expected.id());
        if (!Arrays.equals(expectedBytes, current.bytes)) {
          throw new WebhookRegistrationStoreException(
              WebhookRegistrationStoreException.Reason.RECORD,
              "webhook registration changed concurrently");
        }
        byte[] updatedBytes = serialize(updated);
        temporary = Files.createTempFile(directory, ".webhook-" + expected.id() + "-", ".tmp");
        restrictPermissions(temporary, "rw-------");
        Files.write(
            temporary,
            updatedBytes,
            StandardOpenOption.TRUNCATE_EXISTING,
            StandardOpenOption.WRITE);
        if (!Arrays.equals(expectedBytes, Files.readAllBytes(target))) {
          throw new WebhookRegistrationStoreException(
              WebhookRegistrationStoreException.Reason.RECORD,
              "webhook registration changed during replace");
        }
        Files.move(
            temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        registrations.set(index, updated);
        contents.put(updated.id(), updatedBytes);
        return updated;
      } catch (IOException exception) {
        throw new WebhookRegistrationStoreException(
            WebhookRegistrationStoreException.Reason.IO,
            "cannot replace webhook registration",
            exception);
      } finally {
        deleteTemporary(temporary);
      }
    }
  }

  /** Deletes one registration file. An unknown id fails instead of silently succeeding. */
  public void delete(String id) throws WebhookRegistrationStoreException {
    Objects.requireNonNull(id, "id");
    synchronized (writeLock) {
      int index = indexOf(id);
      if (index < 0) {
        throw new WebhookRegistrationStoreException(
            WebhookRegistrationStoreException.Reason.RECORD, "unknown webhook id");
      }
      Path target = directory.resolve(id + ".json");
      try {
        if (!Files.deleteIfExists(target)) {
          throw new WebhookRegistrationStoreException(
              WebhookRegistrationStoreException.Reason.RECORD, "missing webhook registration file");
        }
      } catch (IOException exception) {
        throw new WebhookRegistrationStoreException(
            WebhookRegistrationStoreException.Reason.IO,
            "cannot delete webhook registration",
            exception);
      }
      registrations.remove(index);
      contents.remove(id);
    }
  }

  private int indexOf(String id) {
    for (int position = 0; position < registrations.size(); position++) {
      if (registrations.get(position).id().equals(id)) {
        return position;
      }
    }
    return -1;
  }

  private static ParsedRecord parse(Path file, String expectedId)
      throws WebhookRegistrationStoreException {
    String name = file.getFileName().toString();
    byte[] bytes;
    try {
      bytes = Files.readAllBytes(file);
    } catch (IOException exception) {
      throw new WebhookRegistrationStoreException(
          WebhookRegistrationStoreException.Reason.IO,
          "cannot read webhook registration: " + name,
          exception);
    }
    if (bytes.length > MAX_FILE_BYTES) {
      throw new WebhookRegistrationStoreException(
          WebhookRegistrationStoreException.Reason.RECORD,
          "webhook registration is too large: " + name);
    }
    WebhookRegistration registration;
    try {
      registration = WebhookRegistration.parse(bytes);
    } catch (IllegalArgumentException invalid) {
      throw new WebhookRegistrationStoreException(
          WebhookRegistrationStoreException.Reason.RECORD,
          "invalid webhook registration: " + name,
          invalid);
    }
    if (!registration.id().equals(expectedId)) {
      throw new WebhookRegistrationStoreException(
          WebhookRegistrationStoreException.Reason.RECORD,
          "webhook id must match its file name: " + name);
    }
    return new ParsedRecord(registration, bytes);
  }

  private static byte[] serialize(WebhookRegistration registration)
      throws WebhookRegistrationStoreException {
    byte[] bytes = registration.toPersistedJson().getBytes(StandardCharsets.UTF_8);
    if (bytes.length > MAX_FILE_BYTES) {
      throw new WebhookRegistrationStoreException(
          WebhookRegistrationStoreException.Reason.RECORD, "webhook registration is too large");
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
    private final WebhookRegistration registration;
    private final byte[] bytes;

    private ParsedRecord(WebhookRegistration registration, byte[] bytes) {
      this.registration = registration;
      this.bytes = bytes;
    }
  }
}
