package io.github.woxlo1.deploymc.core.jar;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.CRC32;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/** Bounded central-directory reader. It never extracts a non-descriptor body. */
final class SafeZipReader {

  private static final long LOCAL_SIGNATURE = 0x04034b50L;
  private static final long CENTRAL_SIGNATURE = 0x02014b50L;
  private static final long END_SIGNATURE = 0x06054b50L;
  private static final long ZIP64_LOCATOR_SIGNATURE = 0x07064b50L;
  private static final long ZIP64_MARKER = 0xffffffffL;
  private static final int END_RECORD_SIZE = 22;
  private static final int MAX_COMMENT_SEARCH = 65_557;
  private static final int STORED = 0;
  private static final int DEFLATE = 8;

  private static final Set<String> DESCRIPTORS =
      Collections.unmodifiableSet(
          new HashSet<String>(
              Arrays.asList(
                  JarDescriptorFamily.BUKKIT.descriptorName(),
                  JarDescriptorFamily.PAPER.descriptorName(),
                  JarDescriptorFamily.BUNGEE.descriptorName(),
                  JarDescriptorFamily.VELOCITY.descriptorName())));

  private static final Comparator<Entry> ENTRY_ORDER =
      new Comparator<Entry>() {
        @Override
        public int compare(Entry left, Entry right) {
          return left.name.compareTo(right.name);
        }
      };

  private SafeZipReader() {}

  static Result read(byte[] bytes, JarValidationLimits limits) {
    Result result = new Result();
    if (bytes.length < 4 || (u32(bytes, 0) != LOCAL_SIGNATURE && u32(bytes, 0) != END_SIGNATURE)) {
      return invalid(result, "jar.invalid-input");
    }
    int end = findEndRecord(bytes);
    if (end < 0) {
      return invalid(result, "jar.invalid-input");
    }
    if (u16(bytes, end + 4) != 0
        || u16(bytes, end + 6) != 0
        || u16(bytes, end + 8) != u16(bytes, end + 10)) {
      return invalid(result, "jar.invalid-input");
    }
    long entryCount = u16(bytes, end + 10);
    long centralSize = u32(bytes, end + 12);
    long centralOffset = u32(bytes, end + 16);
    boolean zip64 =
        (end >= 20 && u32(bytes, end - 20) == ZIP64_LOCATOR_SIGNATURE)
            || entryCount == 0xffffL
            || centralSize == ZIP64_MARKER
            || centralOffset == ZIP64_MARKER;
    if (zip64) {
      return invalid(result, "jar.zip64-unsupported");
    }
    if (entryCount > limits.maxEntries()) {
      result.findings.add(
          finding(
              JarSeverity.ERROR,
              "jar.entry-limit",
              "",
              Long.toString(entryCount),
              Integer.toString(limits.maxEntries())));
      return result;
    }
    if (centralOffset > end || centralSize > end - centralOffset) {
      return invalid(result, "jar.invalid-input");
    }

    List<Entry> entries = new ArrayList<Entry>((int) entryCount);
    long centralEnd = centralOffset + centralSize;
    long position = centralOffset;
    for (long i = 0; i < entryCount; i++) {
      if (position + 46 > centralEnd || u32(bytes, (int) position) != CENTRAL_SIGNATURE) {
        return invalid(result, "jar.invalid-input");
      }
      int offset = (int) position;
      int flags = u16(bytes, offset + 8);
      int method = u16(bytes, offset + 10);
      long crc = u32(bytes, offset + 16);
      long compressedSize = u32(bytes, offset + 20);
      long uncompressedSize = u32(bytes, offset + 24);
      long localOffset = u32(bytes, offset + 42);
      if (compressedSize == ZIP64_MARKER
          || uncompressedSize == ZIP64_MARKER
          || localOffset == ZIP64_MARKER) {
        return invalid(result, "jar.zip64-unsupported");
      }
      int nameLength = u16(bytes, offset + 28);
      int extraLength = u16(bytes, offset + 30);
      int commentLength = u16(bytes, offset + 32);
      long externalAttributes = u32(bytes, offset + 38);
      long next = position + 46L + nameLength + extraLength + commentLength;
      if (next > centralEnd || next > bytes.length || nameLength == 0) {
        return invalid(result, "jar.invalid-input");
      }
      byte[] rawName = Arrays.copyOfRange(bytes, offset + 46, offset + 46 + nameLength);
      boolean descriptorName = isDescriptorName(rawName);
      String name = "";
      boolean nameInvalid = false;
      try {
        name = strictUtf8(bytes, offset + 46, nameLength);
      } catch (CharacterCodingException malformed) {
        if (descriptorName) {
          result.findings.add(finding(JarSeverity.ERROR, "jar.descriptor-invalid", ""));
          nameInvalid = true;
        } else {
          return invalid(result, "jar.invalid-input");
        }
      }
      entries.add(
          new Entry(
              name,
              nameLength,
              flags,
              method,
              crc,
              compressedSize,
              uncompressedSize,
              externalAttributes,
              localOffset,
              nameInvalid));
      position = next;
    }
    if (position != centralEnd) {
      return invalid(result, "jar.invalid-input");
    }
    Collections.sort(entries, ENTRY_ORDER);

    Set<String> exactNames = new HashSet<String>();
    Set<String> normalizedNames = new HashSet<String>();
    Set<String> descriptorNames = new HashSet<String>();
    long totalUncompressed = 0L;
    int descriptorTotal = 0;
    boolean uncompressedOverLimit = false;

    for (Entry entry : entries) {
      if (entry.nameInvalid) {
        continue;
      }
      if (hasControlCharacter(entry.name)) {
        if (DESCRIPTORS.contains(entry.name)) {
          result.findings.add(finding(JarSeverity.ERROR, "jar.descriptor-invalid", entry.name));
          continue;
        }
        return invalid(result, "jar.invalid-input");
      }
      String normalized = normalizeName(entry.name);
      if (normalized == null) {
        result.findings.add(finding(JarSeverity.ERROR, "jar.zip-slip", entry.name));
      } else if (!exactNames.add(entry.name) || !normalizedNames.add(normalized)) {
        result.findings.add(finding(JarSeverity.ERROR, "jar.duplicate-entry", entry.name));
      }
      if (entry.nameLength > limits.maxEntryNameBytes()) {
        result.findings.add(
            finding(
                JarSeverity.ERROR,
                "jar.name-limit",
                entry.name,
                Integer.toString(entry.nameLength),
                Integer.toString(limits.maxEntryNameBytes())));
      }
      int mode = (int) ((entry.externalAttributes >>> 16) & 0xffffL);
      if ((mode & 0xf000) == 0xa000) {
        result.findings.add(finding(JarSeverity.ERROR, "jar.symlink-entry", entry.name));
      }
      if ((entry.flags & 0x0041) != 0) {
        result.findings.add(finding(JarSeverity.ERROR, "jar.encrypted-entry", entry.name));
      }
      if (entry.method != STORED && entry.method != DEFLATE) {
        result.findings.add(
            finding(
                JarSeverity.ERROR,
                "jar.unsupported-compression",
                entry.name,
                Integer.toString(entry.method)));
      }
      long ratio = entry.uncompressedSize / Math.max(1L, entry.compressedSize);
      if (ratio > limits.maxCompressionRatio()) {
        result.findings.add(
            finding(
                JarSeverity.ERROR,
                "jar.compression-ratio",
                entry.name,
                Long.toString(ratio),
                Integer.toString(limits.maxCompressionRatio())));
      }
      if (!uncompressedOverLimit) {
        if (entry.uncompressedSize > limits.maxUncompressedBytes() - totalUncompressed) {
          uncompressedOverLimit = true;
          result.findings.add(
              finding(
                  JarSeverity.ERROR,
                  "jar.uncompressed-limit",
                  entry.name,
                  Long.toString(totalUncompressed + entry.uncompressedSize),
                  Long.toString(limits.maxUncompressedBytes())));
        } else {
          totalUncompressed += entry.uncompressedSize;
        }
      }

      if (!DESCRIPTORS.contains(entry.name)) {
        continue;
      }
      if (!descriptorNames.add(entry.name)) {
        result.findings.add(finding(JarSeverity.ERROR, "jar.descriptor-duplicate", entry.name));
        continue;
      }
      if (entry.uncompressedSize > limits.maxDescriptorBytes()
          || descriptorTotal + entry.uncompressedSize > limits.maxDescriptorTotalBytes()) {
        result.findings.add(finding(JarSeverity.ERROR, "jar.descriptor-limit", entry.name));
        continue;
      }
      if ((entry.flags & 0x0041) != 0 || (entry.method != STORED && entry.method != DEFLATE)) {
        continue;
      }
      byte[] body;
      try {
        body = readDescriptorBody(bytes, entry, limits.maxDescriptorBytes() + 1);
      } catch (BodyException failure) {
        result.findings.add(
            finding(JarSeverity.ERROR, "jar.descriptor-invalid", entry.name, failure.code));
        continue;
      }
      if (body.length > limits.maxDescriptorBytes()) {
        result.findings.add(finding(JarSeverity.ERROR, "jar.descriptor-limit", entry.name));
        continue;
      }
      CRC32 crc32 = new CRC32();
      crc32.update(body);
      if (crc32.getValue() != entry.crc) {
        result.findings.add(finding(JarSeverity.ERROR, "jar.crc-mismatch", entry.name));
        continue;
      }
      int contentOffset = hasBom(body) ? 3 : 0;
      if (contentOffset == 3) {
        result.findings.add(finding(JarSeverity.INFO, "jar.descriptor-bom", entry.name));
      }
      String content;
      try {
        content = strictUtf8(body, contentOffset, body.length - contentOffset);
      } catch (CharacterCodingException malformed) {
        result.findings.add(finding(JarSeverity.ERROR, "jar.descriptor-invalid", entry.name));
        continue;
      }
      descriptorTotal += body.length;
      result.descriptors.put(entry.name, content);
    }

    result.entries = Collections.unmodifiableList(entries);
    result.valid = true;
    return result;
  }

  private static Result invalid(Result result, String code) {
    result.invalid = true;
    result.invalidCode = code;
    return result;
  }

  private static int findEndRecord(byte[] bytes) {
    int start = Math.max(0, bytes.length - (END_RECORD_SIZE + MAX_COMMENT_SEARCH));
    for (int position = bytes.length - END_RECORD_SIZE; position >= start; position--) {
      if (position >= 0 && u32(bytes, position) == END_SIGNATURE) {
        int commentLength = u16(bytes, position + 20);
        if (position + END_RECORD_SIZE + commentLength == bytes.length) {
          return position;
        }
      }
    }
    return -1;
  }

  private static byte[] readDescriptorBody(byte[] bytes, Entry entry, int outputLimit)
      throws BodyException {
    if (entry.localOffset + 30 > bytes.length) {
      throw new BodyException("truncated-local-header");
    }
    int local = (int) entry.localOffset;
    if (u32(bytes, local) != LOCAL_SIGNATURE) {
      throw new BodyException("truncated-local-header");
    }
    int localNameLength = u16(bytes, local + 26);
    int localExtraLength = u16(bytes, local + 28);
    long dataStart = entry.localOffset + 30L + localNameLength + localExtraLength;
    if (dataStart + entry.compressedSize > bytes.length) {
      throw new BodyException("truncated-body");
    }
    int start = (int) dataStart;
    int compressedLength = (int) entry.compressedSize;
    if (entry.method == STORED) {
      if (entry.compressedSize != entry.uncompressedSize) {
        throw new BodyException("stored-size-mismatch");
      }
      return Arrays.copyOfRange(bytes, start, start + compressedLength);
    }
    byte[] compressed = Arrays.copyOfRange(bytes, start, start + compressedLength);
    Inflater inflater = new Inflater(true);
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    try {
      inflater.setInput(compressed, 0, compressed.length);
      byte[] buffer = new byte[8192];
      while (!inflater.finished()) {
        int count = inflater.inflate(buffer);
        if (count > 0) {
          output.write(buffer, 0, count);
          if (output.size() > outputLimit) {
            return output.toByteArray();
          }
        } else if (inflater.needsInput() || inflater.needsDictionary()) {
          throw new BodyException("truncated-deflate");
        }
      }
    } catch (DataFormatException malformed) {
      throw new BodyException("invalid-deflate");
    } finally {
      inflater.end();
    }
    return output.toByteArray();
  }

  private static boolean hasBom(byte[] body) {
    return body.length >= 3
        && (body[0] & 0xff) == 0xef
        && (body[1] & 0xff) == 0xbb
        && (body[2] & 0xff) == 0xbf;
  }

  private static String normalizeName(String name) {
    String normalized = name.replace('\\', '/');
    if (normalized.startsWith("/")) {
      return null;
    }
    if (normalized.length() >= 2
        && isAsciiLetter(normalized.charAt(0))
        && normalized.charAt(1) == ':') {
      return null;
    }
    for (int i = 0; i < normalized.length(); i++) {
      char c = normalized.charAt(i);
      if (c < 0x20 || c == 0x7f) {
        return null;
      }
    }
    int start = 0;
    while (start <= normalized.length()) {
      int separator = normalized.indexOf('/', start);
      int end = separator < 0 ? normalized.length() : separator;
      if (end == start || "..".equals(normalized.substring(start, end))) {
        return null;
      }
      if (separator < 0) {
        break;
      }
      start = separator + 1;
    }
    return normalized;
  }

  private static boolean isAsciiLetter(char c) {
    return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z');
  }

  private static boolean isDescriptorName(byte[] rawName) {
    for (String descriptor : DESCRIPTORS) {
      if (Arrays.equals(rawName, descriptor.getBytes(StandardCharsets.UTF_8))) {
        return true;
      }
    }
    return false;
  }

  private static boolean hasControlCharacter(String value) {
    for (int i = 0; i < value.length(); i++) {
      char c = value.charAt(i);
      if (c < 0x20 || c == 0x7f) {
        return true;
      }
    }
    return false;
  }

  private static String strictUtf8(byte[] bytes, int offset, int length)
      throws CharacterCodingException {
    return StandardCharsets.UTF_8
        .newDecoder()
        .onMalformedInput(CodingErrorAction.REPORT)
        .onUnmappableCharacter(CodingErrorAction.REPORT)
        .decode(ByteBuffer.wrap(bytes, offset, length))
        .toString();
  }

  private static JarFinding finding(
      JarSeverity severity, String code, String pointer, String... parameters) {
    return new JarFinding(severity, code, pointer, Arrays.asList(parameters));
  }

  private static int u16(byte[] bytes, int offset) {
    return (bytes[offset] & 0xff) | ((bytes[offset + 1] & 0xff) << 8);
  }

  private static long u32(byte[] bytes, int offset) {
    return (bytes[offset] & 0xffL)
        | ((bytes[offset + 1] & 0xffL) << 8)
        | ((bytes[offset + 2] & 0xffL) << 16)
        | ((bytes[offset + 3] & 0xffL) << 24);
  }

  static final class Entry {
    final String name;
    final int nameLength;
    final int flags;
    final int method;
    final long crc;
    final long compressedSize;
    final long uncompressedSize;
    final long externalAttributes;
    final long localOffset;
    final boolean nameInvalid;

    Entry(
        String name,
        int nameLength,
        int flags,
        int method,
        long crc,
        long compressedSize,
        long uncompressedSize,
        long externalAttributes,
        long localOffset,
        boolean nameInvalid) {
      this.name = name;
      this.nameLength = nameLength;
      this.flags = flags;
      this.method = method;
      this.crc = crc;
      this.compressedSize = compressedSize;
      this.uncompressedSize = uncompressedSize;
      this.externalAttributes = externalAttributes;
      this.localOffset = localOffset;
      this.nameInvalid = nameInvalid;
    }
  }

  static final class Result {
    boolean invalid;
    String invalidCode;
    boolean valid;
    List<Entry> entries = Collections.emptyList();
    final Map<String, String> descriptors = new LinkedHashMap<String, String>();
    final List<JarFinding> findings = new ArrayList<JarFinding>();
  }

  private static final class BodyException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final String code;

    BodyException(String code) {
      this.code = code;
    }
  }
}
