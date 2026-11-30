package io.github.woxlo1.deploymc.core.jar;

/** Host-owned bounds for one bounded JAR validation. */
public final class JarValidationLimits {

  private final long maxBytes;
  private final int maxEntries;
  private final long maxUncompressedBytes;
  private final int maxCompressionRatio;
  private final int maxEntryNameBytes;
  private final int maxDescriptorBytes;
  private final int maxDescriptorTotalBytes;
  private final int maxDependencies;
  private final int maxFindings;

  public JarValidationLimits(
      long maxBytes,
      int maxEntries,
      long maxUncompressedBytes,
      int maxCompressionRatio,
      int maxEntryNameBytes,
      int maxDescriptorBytes,
      int maxDescriptorTotalBytes,
      int maxDependencies,
      int maxFindings) {
    if (maxBytes < 1L
        || maxEntries < 1
        || maxUncompressedBytes < 1L
        || maxCompressionRatio < 1
        || maxEntryNameBytes < 1
        || maxDescriptorBytes < 1
        || maxDescriptorTotalBytes < 1
        || maxDependencies < 1
        || maxFindings < 1) {
      throw new IllegalArgumentException("JAR validation limits must be positive");
    }
    this.maxBytes = maxBytes;
    this.maxEntries = maxEntries;
    this.maxUncompressedBytes = maxUncompressedBytes;
    this.maxCompressionRatio = maxCompressionRatio;
    this.maxEntryNameBytes = maxEntryNameBytes;
    this.maxDescriptorBytes = maxDescriptorBytes;
    this.maxDescriptorTotalBytes = maxDescriptorTotalBytes;
    this.maxDependencies = maxDependencies;
    this.maxFindings = maxFindings;
  }

  public static JarValidationLimits defaults() {
    return new JarValidationLimits(
        67_108_864L, 100_000, 536_870_912L, 200, 1_024, 262_144, 1_048_576, 64, 200);
  }

  public static JarValidationLimits small() {
    return new JarValidationLimits(1_048_576L, 64, 1_048_576L, 100, 256, 16_384, 65_536, 16, 32);
  }

  public long maxBytes() {
    return maxBytes;
  }

  public int maxEntries() {
    return maxEntries;
  }

  public long maxUncompressedBytes() {
    return maxUncompressedBytes;
  }

  public int maxCompressionRatio() {
    return maxCompressionRatio;
  }

  public int maxEntryNameBytes() {
    return maxEntryNameBytes;
  }

  public int maxDescriptorBytes() {
    return maxDescriptorBytes;
  }

  public int maxDescriptorTotalBytes() {
    return maxDescriptorTotalBytes;
  }

  public int maxDependencies() {
    return maxDependencies;
  }

  public int maxFindings() {
    return maxFindings;
  }
}
