package io.github.woxlo1.deploymc.core.jar;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/** Immutable host-supplied context for one bounded static JAR validation. */
public final class JarValidationContext {

  private final JarPlatform platform;
  private final String serverApiVersion;
  private final JarInstalledPlugin installed;
  private final Set<String> installedPlugins;
  private final Set<String> allowlistedDigests;
  private final Set<String> denylistedDigests;
  private final boolean requireDescriptor;
  private final boolean requireSignature;
  private final String signatureVerifierId;
  private final JarSignatureVerifier signatureVerifier;
  private final boolean hashPolicyInvalid;
  private final JarValidationLimits limits;

  private JarValidationContext(Builder builder) {
    this.platform = Objects.requireNonNull(builder.platform, "platform");
    this.serverApiVersion = trimToNull(builder.serverApiVersion);
    this.installed = builder.installed;
    this.installedPlugins =
        builder.installedPlugins == null
            ? null
            : Collections.unmodifiableSet(copyNames(builder.installedPlugins));
    this.allowlistedDigests = normalizeDigests(builder.allowlistedDigests);
    this.denylistedDigests = normalizeDigests(builder.denylistedDigests);
    this.requireDescriptor = builder.requireDescriptor;
    this.requireSignature = builder.requireSignature;
    this.signatureVerifierId = trimToNull(builder.signatureVerifierId);
    this.signatureVerifier = builder.signatureVerifier;
    this.hashPolicyInvalid = builder.hashPolicyInvalid;
    this.limits = Objects.requireNonNull(builder.limits, "limits");
  }

  public JarPlatform platform() {
    return platform;
  }

  public String serverApiVersion() {
    return serverApiVersion;
  }

  public JarInstalledPlugin installed() {
    return installed;
  }

  /** Returns installed plugin names, or null when the host cannot perform dependency checks. */
  public Set<String> installedPlugins() {
    return installedPlugins;
  }

  public Set<String> allowlistedDigests() {
    return allowlistedDigests;
  }

  public Set<String> denylistedDigests() {
    return denylistedDigests;
  }

  public boolean requireDescriptor() {
    return requireDescriptor;
  }

  public boolean requireSignature() {
    return requireSignature;
  }

  public String signatureVerifierId() {
    return signatureVerifierId;
  }

  public JarSignatureVerifier signatureVerifier() {
    return signatureVerifier;
  }

  public boolean hashPolicyInvalid() {
    return hashPolicyInvalid;
  }

  public JarValidationLimits limits() {
    return limits;
  }

  public static Builder builder(JarPlatform platform) {
    return new Builder(platform);
  }

  public static final class Builder {

    private final JarPlatform platform;
    private String serverApiVersion;
    private JarInstalledPlugin installed;
    private Collection<String> installedPlugins;
    private Collection<String> allowlistedDigests;
    private Collection<String> denylistedDigests;
    private boolean requireDescriptor = true;
    private boolean requireSignature;
    private String signatureVerifierId;
    private JarSignatureVerifier signatureVerifier;
    private boolean hashPolicyInvalid;
    private JarValidationLimits limits = JarValidationLimits.defaults();

    private Builder(JarPlatform platform) {
      this.platform = Objects.requireNonNull(platform, "platform");
    }

    public Builder serverApiVersion(String value) {
      this.serverApiVersion = value;
      return this;
    }

    public Builder installed(JarInstalledPlugin value) {
      this.installed = value;
      return this;
    }

    public Builder installedPlugins(Collection<String> values) {
      this.installedPlugins = values;
      return this;
    }

    public Builder allowlistedDigests(Collection<String> values) {
      this.allowlistedDigests = values;
      return this;
    }

    public Builder denylistedDigests(Collection<String> values) {
      this.denylistedDigests = values;
      return this;
    }

    public Builder requireDescriptor(boolean value) {
      this.requireDescriptor = value;
      return this;
    }

    public Builder requireSignature(boolean value) {
      this.requireSignature = value;
      return this;
    }

    public Builder signatureVerifier(String id, JarSignatureVerifier verifier) {
      this.signatureVerifierId = id;
      this.signatureVerifier = verifier;
      return this;
    }

    public Builder hashPolicyInvalid(boolean value) {
      this.hashPolicyInvalid = value;
      return this;
    }

    public Builder limits(JarValidationLimits value) {
      this.limits = Objects.requireNonNull(value, "limits");
      return this;
    }

    public JarValidationContext build() {
      return new JarValidationContext(this);
    }
  }

  private static Set<String> normalizeDigests(Collection<String> source) {
    if (source == null || source.isEmpty()) {
      return Collections.emptySet();
    }
    Set<String> result = new LinkedHashSet<String>();
    for (String value : source) {
      if (value == null) {
        throw new IllegalArgumentException("digest must not be null");
      }
      String candidate = value.trim();
      if (candidate.startsWith("sha256:")) {
        candidate = candidate.substring("sha256:".length());
      }
      if (candidate.length() != 64) {
        throw new IllegalArgumentException("digest must be 64 hexadecimal characters");
      }
      for (int i = 0; i < candidate.length(); i++) {
        char c = candidate.charAt(i);
        boolean hex = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
        if (!hex) {
          throw new IllegalArgumentException("digest must be 64 hexadecimal characters");
        }
      }
      result.add(candidate.toLowerCase(Locale.ROOT));
    }
    return Collections.unmodifiableSet(result);
  }

  private static Set<String> copyNames(Collection<String> source) {
    Set<String> result = new TreeSet<String>();
    for (String value : source) {
      Objects.requireNonNull(value, "installed plugin name");
      String trimmed = value.trim();
      if (trimmed.isEmpty()) {
        throw new IllegalArgumentException("installed plugin name must not be blank");
      }
      result.add(trimmed);
    }
    return result;
  }

  private static String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }
}
