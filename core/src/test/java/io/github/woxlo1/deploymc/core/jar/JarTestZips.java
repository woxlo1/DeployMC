package io.github.woxlo1.deploymc.core.jar;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

/** Deterministic in-memory ZIP writer for validator tests. */
final class JarTestZips {

  private JarTestZips() {}

  static EntrySpec entry(String name, String content) {
    return entry(name, content.getBytes(StandardCharsets.UTF_8));
  }

  static EntrySpec entry(String name, byte[] content) {
    return new EntrySpec(name, content, 0, 0, 0x81a40000L, null);
  }

  static EntrySpec deflated(String name, String content) {
    return new EntrySpec(name, content.getBytes(StandardCharsets.UTF_8), 8, 0, 0x81a40000L, null);
  }

  static byte[] zip(EntrySpec... entries) {
    return zip(Arrays.asList(entries));
  }

  static byte[] zip(List<EntrySpec> entries) {
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    List<byte[]> names = new ArrayList<byte[]>();
    List<Long> offsets = new ArrayList<Long>();
    List<byte[]> compressed = new ArrayList<byte[]>();
    List<Long> crcs = new ArrayList<Long>();
    for (EntrySpec spec : entries) {
      byte[] name = spec.name.getBytes(StandardCharsets.UTF_8);
      names.add(name);
      offsets.add((long) output.size());
      CRC32 crc32 = new CRC32();
      crc32.update(spec.content);
      long crc = spec.crc == null ? crc32.getValue() : spec.crc.longValue();
      crcs.add(crc);
      byte[] body = spec.method == 8 ? deflate(spec.content) : spec.content;
      compressed.add(body);
      writeU32(output, 0x04034b50L);
      writeU16(output, 20);
      writeU16(output, spec.flags);
      writeU16(output, spec.method);
      writeU16(output, 0);
      writeU16(output, 0);
      writeU32(output, crc);
      writeU32(output, body.length);
      writeU32(output, spec.content.length);
      writeU16(output, name.length);
      writeU16(output, 0);
      output.write(name, 0, name.length);
      output.write(body, 0, body.length);
    }
    long centralStart = output.size();
    for (int i = 0; i < entries.size(); i++) {
      EntrySpec spec = entries.get(i);
      byte[] name = names.get(i);
      writeU32(output, 0x02014b50L);
      writeU16(output, 20);
      writeU16(output, 20);
      writeU16(output, spec.flags);
      writeU16(output, spec.method);
      writeU16(output, 0);
      writeU16(output, 0);
      writeU32(output, crcs.get(i));
      writeU32(output, compressed.get(i).length);
      writeU32(output, spec.content.length);
      writeU16(output, name.length);
      writeU16(output, 0);
      writeU16(output, 0);
      writeU16(output, 0);
      writeU16(output, 0);
      writeU32(output, spec.externalAttributes);
      writeU32(output, offsets.get(i));
      output.write(name, 0, name.length);
    }
    long centralSize = output.size() - centralStart;
    writeU32(output, 0x06054b50L);
    writeU16(output, 0);
    writeU16(output, 0);
    writeU16(output, entries.size());
    writeU16(output, entries.size());
    writeU32(output, centralSize);
    writeU32(output, centralStart);
    writeU16(output, 0);
    return output.toByteArray();
  }

  /** Returns a copy with one central-directory U32 field patched for malformed-input tests. */
  static byte[] withCentralU32(byte[] zip, String entryName, int fieldOffset, long value) {
    byte[] result = zip.clone();
    byte[] target = entryName.getBytes(StandardCharsets.UTF_8);
    for (int position = 0; position + 46 <= result.length; position++) {
      if (u32(result, position) != 0x02014b50L) {
        continue;
      }
      int nameLength = u16(result, position + 28);
      if (position + 46 + nameLength > result.length) {
        continue;
      }
      byte[] name = Arrays.copyOfRange(result, position + 46, position + 46 + nameLength);
      if (Arrays.equals(name, target)) {
        writeU32At(result, position + fieldOffset, value);
        return result;
      }
    }
    throw new IllegalArgumentException("central entry not found: " + entryName);
  }

  private static byte[] deflate(byte[] content) {
    Deflater deflater = new Deflater(Deflater.DEFAULT_COMPRESSION, true);
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    try {
      deflater.setInput(content);
      deflater.finish();
      byte[] buffer = new byte[8192];
      while (!deflater.finished()) {
        int count = deflater.deflate(buffer);
        if (count == 0) {
          break;
        }
        output.write(buffer, 0, count);
      }
    } finally {
      deflater.end();
    }
    return output.toByteArray();
  }

  private static void writeU16(ByteArrayOutputStream output, int value) {
    output.write(value & 0xff);
    output.write((value >>> 8) & 0xff);
  }

  private static void writeU32(ByteArrayOutputStream output, long value) {
    output.write((int) (value & 0xffL));
    output.write((int) ((value >>> 8) & 0xffL));
    output.write((int) ((value >>> 16) & 0xffL));
    output.write((int) ((value >>> 24) & 0xffL));
  }

  private static void writeU32At(byte[] target, int offset, long value) {
    target[offset] = (byte) (value & 0xffL);
    target[offset + 1] = (byte) ((value >>> 8) & 0xffL);
    target[offset + 2] = (byte) ((value >>> 16) & 0xffL);
    target[offset + 3] = (byte) ((value >>> 24) & 0xffL);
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

  static final class EntrySpec {
    final String name;
    final byte[] content;
    final int method;
    final int flags;
    final long externalAttributes;
    final Long crc;

    EntrySpec(
        String name, byte[] content, int method, int flags, long externalAttributes, Long crc) {
      this.name = name;
      this.content = content;
      this.method = method;
      this.flags = flags;
      this.externalAttributes = externalAttributes;
      this.crc = crc;
    }

    EntrySpec crc(long value) {
      return new EntrySpec(name, content, method, flags, externalAttributes, Long.valueOf(value));
    }
  }
}
