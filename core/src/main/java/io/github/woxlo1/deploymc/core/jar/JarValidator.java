package io.github.woxlo1.deploymc.core.jar;

import io.github.woxlo1.deploymc.core.config.ConfigException;
import io.github.woxlo1.deploymc.core.config.ConfigYamlParser;
import io.github.woxlo1.deploymc.core.config.YamlValue;
import io.github.woxlo1.deploymc.core.files.FileRevision;
import io.github.woxlo1.deploymc.core.validation.JsonValidator;
import io.github.woxlo1.deploymc.core.validation.ValidationException;
import io.github.woxlo1.deploymc.core.validation.ValidationLimits;
import io.github.woxlo1.deploymc.core.validation.ValidationResult;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/** Pure, bounded, static JAR validator. It performs no file, process, class, or network access. */
public final class JarValidator {

  private static final String NAME_PATTERN = "[A-Za-z0-9_.-]{1,64}";
  private static final String JAVA_NAME_PATTERN =
      "[A-Za-z_$][A-Za-z0-9_$]*(\\.[A-Za-z_$][A-Za-z0-9_$]*)*";

  public JarValidationReport validate(byte[] candidate, JarValidationContext context) {
    Objects.requireNonNull(candidate, "candidate");
    Objects.requireNonNull(context, "context");
    JarValidationLimits limits = context.limits();
    String sha256 = FileRevision.of(candidate);
    if (candidate.length > limits.maxBytes()) {
      return simpleReport(
          sha256,
          candidate.length,
          finding(
              JarSeverity.ERROR,
              "jar.byte-limit",
              "",
              Long.toString(candidate.length),
              Long.toString(limits.maxBytes())));
    }

    SafeZipReader.Result zip = SafeZipReader.read(candidate, limits);
    if (zip.invalid) {
      return simpleReport(
          sha256, candidate.length, finding(JarSeverity.ERROR, zip.invalidCode, ""));
    }

    List<JarFinding> findings = new ArrayList<JarFinding>(zip.findings);
    Map<String, JarDescriptor> byEntry = new LinkedHashMap<String, JarDescriptor>();
    for (Map.Entry<String, String> descriptor : zip.descriptors.entrySet()) {
      JarDescriptor parsed =
          parseDescriptor(descriptor.getKey(), descriptor.getValue(), context, findings);
      if (parsed != null) {
        byEntry.put(descriptor.getKey(), parsed);
      }
    }

    List<JarDescriptor> descriptors = new ArrayList<JarDescriptor>(byEntry.values());
    if (descriptors.isEmpty() && context.requireDescriptor()) {
      findings.add(finding(JarSeverity.ERROR, "jar.descriptor-missing", ""));
    } else if (descriptors.isEmpty()) {
      findings.add(finding(JarSeverity.INFO, "jar.descriptor-missing", ""));
    }
    if (descriptors.size() > 1) {
      Set<String> names = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
      for (JarDescriptor descriptor : descriptors) {
        names.add(descriptor.name());
      }
      if (names.size() > 1) {
        findings.add(finding(JarSeverity.ERROR, "jar.descriptor-name-mismatch", ""));
      }
    }

    JarDescriptor primary = selectPrimary(context, descriptors, findings);
    boolean descriptorError = hasError(findings, "jar.descriptor-", "jar.crc-mismatch");
    boolean zipError =
        hasError(
            findings,
            "jar.zip-slip",
            "jar.duplicate-entry",
            "jar.symlink-entry",
            "jar.encrypted-entry",
            "jar.unsupported-compression",
            "jar.crc-mismatch",
            "jar.name-limit",
            "jar.entry-limit",
            "jar.uncompressed-limit",
            "jar.compression-ratio",
            "jar.zip64-unsupported",
            "jar.invalid-input");

    boolean apiVersionChecks = false;
    boolean versionChecks = false;
    boolean dependencyChecks = false;
    boolean hashChecks = false;
    boolean signatureChecks = false;
    boolean platformChecks =
        context.platform() != JarPlatform.UNKNOWN
            && primary != null
            && context.platform().supports(primary.family());

    if (primary == null) {
      if (context.installed() == null) {
        findings.add(finding(JarSeverity.INFO, "jar.installed-unknown", ""));
      }
    } else {
      apiVersionChecks = checkApiVersion(context, primary, platformChecks, findings);
      versionChecks = checkInstalledVersion(context, primary, findings);
      dependencyChecks = checkDependencies(context, primary, findings);
    }

    String digest = sha256.startsWith("sha256:") ? sha256.substring("sha256:".length()) : sha256;
    hashChecks = checkHashPolicy(context, digest, findings);
    signatureChecks = checkSignature(context, candidate, findings);

    JarChecks checks =
        new JarChecks(
            !zipError,
            primary != null && !descriptorError,
            platformChecks,
            apiVersionChecks,
            versionChecks,
            dependencyChecks,
            hashChecks,
            signatureChecks);

    return finalize(sha256, candidate.length, byEntry, primary, checks, findings, limits);
  }

  private JarDescriptor selectPrimary(
      JarValidationContext context, List<JarDescriptor> descriptors, List<JarFinding> findings) {
    if (descriptors.isEmpty()) {
      return null;
    }
    if (context.platform() == JarPlatform.UNKNOWN) {
      findings.add(finding(JarSeverity.WARNING, "jar.platform-unknown", ""));
      return descriptors.get(0);
    }
    List<JarDescriptor> matching = new ArrayList<JarDescriptor>();
    for (JarDescriptor descriptor : descriptors) {
      if (context.platform().supports(descriptor.family())) {
        matching.add(descriptor);
      } else {
        findings.add(
            finding(
                JarSeverity.INFO,
                "jar.other-platform-descriptor",
                descriptor.entryName(),
                descriptor.family().name()));
      }
    }
    if (matching.isEmpty()) {
      findings.add(finding(JarSeverity.ERROR, "jar.platform-mismatch", ""));
      return null;
    }
    JarDescriptor primary = matching.get(0);
    if ((context.platform() == JarPlatform.PAPER || context.platform() == JarPlatform.FOLIA)
        && primary.family() == JarDescriptorFamily.BUKKIT) {
      for (JarDescriptor descriptor : matching) {
        if (descriptor.family() == JarDescriptorFamily.PAPER) {
          primary = descriptor;
          break;
        }
      }
    }
    return primary;
  }

  private boolean checkApiVersion(
      JarValidationContext context,
      JarDescriptor primary,
      boolean platformAuthoritative,
      List<JarFinding> findings) {
    String serverVersion = context.serverApiVersion();
    int[] server = serverVersion == null ? null : parseApiVersion(serverVersion);
    if (serverVersion != null && server == null) {
      throw new IllegalArgumentException("host serverApiVersion is not a recognized version");
    }
    String descriptorVersion = primary.apiVersion();
    if (descriptorVersion == null || server == null) {
      findings.add(finding(JarSeverity.INFO, "jar.api-version-missing", ""));
      return false;
    }
    int[] candidate = parseApiVersion(descriptorVersion);
    if (candidate == null) {
      findings.add(finding(JarSeverity.INFO, "jar.api-version-unknown", ""));
      return false;
    }
    if (!platformAuthoritative) {
      if (candidate[0] > server[0]) {
        findings.add(
            finding(
                JarSeverity.INFO,
                "jar.api-version-newer",
                "/api-version",
                descriptorVersion,
                serverVersion));
      } else if (candidate[0] == server[0] && candidate[1] > server[1]) {
        findings.add(
            finding(
                JarSeverity.INFO,
                "jar.api-version-minor-newer",
                "/api-version",
                descriptorVersion,
                serverVersion));
      }
      return false;
    }
    if (candidate[0] > server[0]) {
      findings.add(
          finding(
              JarSeverity.ERROR,
              "jar.api-version-newer",
              "/api-version",
              descriptorVersion,
              serverVersion));
      return false;
    }
    if (candidate[0] == server[0] && candidate[1] > server[1]) {
      findings.add(
          finding(
              JarSeverity.WARNING,
              "jar.api-version-minor-newer",
              "/api-version",
              descriptorVersion,
              serverVersion));
    }
    return true;
  }

  private boolean checkInstalledVersion(
      JarValidationContext context, JarDescriptor primary, List<JarFinding> findings) {
    JarInstalledPlugin installed = context.installed();
    if (installed == null) {
      findings.add(finding(JarSeverity.INFO, "jar.installed-unknown", ""));
      return false;
    }
    if (!primary.name().equalsIgnoreCase(installed.name())) {
      findings.add(
          finding(
              JarSeverity.WARNING,
              "jar.name-differs-from-installed",
              "/name",
              primary.name(),
              installed.name()));
      return false;
    }
    List<Long> candidate = parseVersion(primary.version());
    List<Long> current = parseVersion(installed.version());
    if (candidate == null || current == null) {
      findings.add(finding(JarSeverity.INFO, "jar.version-unknown", ""));
      return false;
    }
    int comparison = compareVersions(candidate, current);
    if (comparison < 0) {
      findings.add(
          finding(
              JarSeverity.WARNING,
              "jar.version-older",
              "/version",
              primary.version(),
              installed.version()));
    } else if (comparison == 0) {
      findings.add(finding(JarSeverity.INFO, "jar.version-same", "", primary.version()));
    } else {
      findings.add(finding(JarSeverity.INFO, "jar.version-newer", "", primary.version()));
    }
    return true;
  }

  private boolean checkDependencies(
      JarValidationContext context, JarDescriptor primary, List<JarFinding> findings) {
    Set<String> installed = context.installedPlugins();
    if (installed == null) {
      findings.add(finding(JarSeverity.WARNING, "jar.dependencies-unchecked", ""));
      return false;
    }
    for (String dependency : primary.dependencies()) {
      if (!installed.contains(dependency)) {
        findings.add(
            finding(
                JarSeverity.ERROR, "jar.dependency-missing", "/depend/" + dependency, dependency));
      }
    }
    for (String dependency : primary.softDependencies()) {
      if (!installed.contains(dependency)) {
        findings.add(
            finding(
                JarSeverity.WARNING,
                "jar.soft-dependency-missing",
                "/softdepend/" + dependency,
                dependency));
      }
    }
    return true;
  }

  private boolean checkHashPolicy(
      JarValidationContext context, String digest, List<JarFinding> findings) {
    if (context.hashPolicyInvalid()) {
      findings.add(finding(JarSeverity.ERROR, "jar.hash-policy-invalid", ""));
      return false;
    }
    if (context.denylistedDigests().contains(digest)) {
      findings.add(finding(JarSeverity.ERROR, "jar.hash-denied", "", digest));
      return false;
    }
    if (!context.allowlistedDigests().isEmpty() && !context.allowlistedDigests().contains(digest)) {
      findings.add(finding(JarSeverity.ERROR, "jar.hash-not-allowed", "", digest));
      return false;
    }
    findings.add(finding(JarSeverity.INFO, "jar.hash-checked", "", digest));
    return true;
  }

  private boolean checkSignature(
      JarValidationContext context, byte[] candidate, List<JarFinding> findings) {
    if (!context.requireSignature()) {
      findings.add(finding(JarSeverity.INFO, "jar.signature-not-required", ""));
      return false;
    }
    String verifierId = context.signatureVerifierId();
    if (verifierId == null || context.signatureVerifier() == null) {
      findings.add(finding(JarSeverity.ERROR, "jar.signature-unavailable", ""));
      return false;
    }
    try {
      if (context.signatureVerifier().verify(candidate, verifierId)) {
        findings.add(finding(JarSeverity.INFO, "jar.signature-verified", "", verifierId));
        return true;
      }
    } catch (Exception failure) {
      // A verifier failure is a closed finding; exception details never leave this boundary.
    }
    findings.add(finding(JarSeverity.ERROR, "jar.signature-invalid", "", verifierId));
    return false;
  }

  private JarDescriptor parseDescriptor(
      String entryName, String source, JarValidationContext context, List<JarFinding> findings) {
    JarDescriptorFamily family = JarDescriptorFamily.forEntry(entryName);
    if (family == null) {
      findings.add(finding(JarSeverity.ERROR, "jar.descriptor-invalid", entryName));
      return null;
    }
    if (family.json()) {
      JarValidationLimits jarLimits = context.limits();
      ValidationLimits jsonLimits =
          new ValidationLimits(
              jarLimits.maxDescriptorBytes(),
              jarLimits.maxDescriptorBytes(),
              50_000,
              100,
              1_000_000,
              100,
              jarLimits.maxEntryNameBytes(),
              200);
      try {
        ValidationResult json =
            new JsonValidator()
                .validate(entryName, source.getBytes(StandardCharsets.UTF_8), jsonLimits);
        if (!json.valid()) {
          findings.add(finding(JarSeverity.ERROR, "jar.descriptor-invalid", entryName));
          return null;
        }
      } catch (ValidationException failure) {
        findings.add(finding(JarSeverity.ERROR, "jar.descriptor-invalid", entryName));
        return null;
      }
    }
    YamlValue root;
    try {
      root =
          ConfigYamlParser.parseSingleDocument(
              source, Math.min(context.limits().maxDescriptorBytes(), Integer.MAX_VALUE));
    } catch (ConfigException failure) {
      findings.add(finding(JarSeverity.ERROR, "jar.descriptor-invalid", entryName));
      return null;
    }
    if (!root.isObject()) {
      findings.add(finding(JarSeverity.ERROR, "jar.descriptor-invalid", entryName));
      return null;
    }

    boolean[] invalid = new boolean[] {false};
    String nameKey = family == JarDescriptorFamily.VELOCITY ? "id" : "name";
    String name = scalar(root, nameKey, nameKey, true, entryName, invalid, findings);
    String version = scalar(root, "version", "version", true, entryName, invalid, findings);
    String main = scalar(root, "main", "main", true, entryName, invalid, findings);
    String apiVersion =
        scalar(root, "api-version", "api-version", false, entryName, invalid, findings);
    String load = scalar(root, "load", "load", false, entryName, invalid, findings);
    if (load != null
        && !"STARTUP".equals(load)
        && !"POSTWORLD".equals(load)
        && !"ENABLE".equals(load)) {
      invalid[0] = true;
      addInvalid(entryName, "/load", findings);
    }
    if (name != null && !name.matches(NAME_PATTERN)) {
      invalid[0] = true;
      addInvalid(entryName, "/name", findings);
    }
    if (version != null && (version.length() > 64 || hasControl(version))) {
      invalid[0] = true;
      addInvalid(entryName, "/version", findings);
    }
    if (main != null && !main.matches(JAVA_NAME_PATTERN)) {
      invalid[0] = true;
      addInvalid(entryName, "/main", findings);
    }

    List<String> required = new ArrayList<String>();
    List<String> soft = new ArrayList<String>();
    List<String> loadBefore = new ArrayList<String>();
    if (family == JarDescriptorFamily.VELOCITY) {
      readVelocityDependencies(root, entryName, invalid, findings, required, soft);
    } else {
      String requiredKey = family == JarDescriptorFamily.BUNGEE ? "depends" : "depend";
      String softKey = family == JarDescriptorFamily.BUNGEE ? "softdepends" : "softdepend";
      readNames(root, requiredKey, entryName, invalid, findings, required);
      readNames(root, softKey, entryName, invalid, findings, soft);
      if (family != JarDescriptorFamily.BUNGEE) {
        readNames(root, "loadbefore", entryName, invalid, findings, loadBefore);
      }
    }
    Set<String> uniqueDependencies = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
    uniqueDependencies.addAll(required);
    uniqueDependencies.addAll(soft);
    if (uniqueDependencies.size() > context.limits().maxDependencies()) {
      findings.add(
          finding(
              JarSeverity.ERROR,
              "jar.dependency-limit",
              entryName,
              Integer.toString(uniqueDependencies.size()),
              Integer.toString(context.limits().maxDependencies())));
      invalid[0] = true;
    }
    if (invalid[0]) {
      return null;
    }
    return new JarDescriptor(
        family, entryName, name, version, main, apiVersion, load, required, soft, loadBefore);
  }

  private void readVelocityDependencies(
      YamlValue root,
      String entryName,
      boolean[] invalid,
      List<JarFinding> findings,
      List<String> required,
      List<String> soft) {
    YamlValue dependencies = root.get("dependencies");
    if (dependencies == null || dependencies.isNull()) {
      return;
    }
    if (!dependencies.isArray()) {
      invalid[0] = true;
      addInvalid(entryName, "/dependencies", findings);
      return;
    }
    for (YamlValue item : dependencies.items()) {
      if (!item.isObject()) {
        invalid[0] = true;
        addInvalid(entryName, "/dependencies", findings);
        continue;
      }
      String id = scalar(item, "id", "id", true, entryName, invalid, findings);
      if (id == null) {
        continue;
      }
      if (!id.matches(NAME_PATTERN)) {
        invalid[0] = true;
        addInvalid(entryName, "/dependencies/id", findings);
        continue;
      }
      YamlValue optional = item.get("optional");
      if (optional != null && !optional.isBoolean()) {
        invalid[0] = true;
        addInvalid(entryName, "/dependencies/optional", findings);
        continue;
      }
      boolean isSoft = optional != null && (Boolean) optional.raw();
      (isSoft ? soft : required).add(id);
    }
  }

  private void readNames(
      YamlValue root,
      String key,
      String entryName,
      boolean[] invalid,
      List<JarFinding> findings,
      List<String> target) {
    YamlValue value = root.get(key);
    if (value == null || value.isNull()) {
      return;
    }
    List<String> candidates = new ArrayList<String>();
    if (value.isArray()) {
      for (YamlValue item : value.items()) {
        candidates.add(scalarText(item));
      }
    } else {
      candidates.add(scalarText(value));
    }
    for (String candidate : candidates) {
      if (candidate == null || !candidate.trim().matches(NAME_PATTERN)) {
        invalid[0] = true;
        addInvalid(entryName, "/" + key, findings);
        continue;
      }
      target.add(candidate.trim());
    }
  }

  private String scalar(
      YamlValue root,
      String field,
      String key,
      boolean required,
      String entryName,
      boolean[] invalid,
      List<JarFinding> findings) {
    YamlValue value = root.get(key);
    if (value == null || value.isNull()) {
      if (required) {
        invalid[0] = true;
        addInvalid(entryName, "/" + field, findings);
      }
      return null;
    }
    String text = scalarText(value);
    if (text == null || text.isEmpty() || hasControl(text)) {
      invalid[0] = true;
      addInvalid(entryName, "/" + field, findings);
      return null;
    }
    return text;
  }

  private static String scalarText(YamlValue value) {
    if (value == null || value.isNull() || value.isObject() || value.isArray()) {
      return null;
    }
    return value.lexeme().trim();
  }

  private static void addInvalid(String pointer, String field, List<JarFinding> findings) {
    findings.add(finding(JarSeverity.ERROR, "jar.descriptor-invalid", pointer, field));
  }

  private static boolean hasControl(String value) {
    for (int i = 0; i < value.length(); i++) {
      char c = value.charAt(i);
      if (c < 0x20 || c == 0x7f) {
        return true;
      }
    }
    return false;
  }

  private static int[] parseApiVersion(String value) {
    String text = value.trim();
    if (text.startsWith("v") || text.startsWith("V")) {
      text = text.substring(1);
    }
    String[] parts = text.split("\\.");
    if (parts.length < 1 || parts.length > 2) {
      return null;
    }
    int major = parseNonNegativeInt(parts[0]);
    int minor = parts.length == 2 ? parseNonNegativeInt(parts[1]) : 0;
    if (major < 0 || minor < 0) {
      return null;
    }
    return new int[] {major, minor};
  }

  private static int parseNonNegativeInt(String value) {
    if (value.isEmpty()) {
      return -1;
    }
    for (int i = 0; i < value.length(); i++) {
      if (value.charAt(i) < '0' || value.charAt(i) > '9') {
        return -1;
      }
    }
    try {
      return Integer.parseInt(value);
    } catch (NumberFormatException overflow) {
      return -1;
    }
  }

  private static List<Long> parseVersion(String value) {
    String text = value.trim();
    if (text.startsWith("v") || text.startsWith("V")) {
      text = text.substring(1);
    }
    if (text.isEmpty()) {
      return null;
    }
    List<Long> parts = new ArrayList<Long>();
    for (String part : text.split("\\.")) {
      if (part.isEmpty()) {
        return null;
      }
      for (int i = 0; i < part.length(); i++) {
        if (part.charAt(i) < '0' || part.charAt(i) > '9') {
          return null;
        }
      }
      try {
        parts.add(Long.parseLong(part));
      } catch (NumberFormatException overflow) {
        return null;
      }
    }
    return parts;
  }

  private static int compareVersions(List<Long> left, List<Long> right) {
    int length = Math.max(left.size(), right.size());
    for (int i = 0; i < length; i++) {
      long a = i < left.size() ? left.get(i) : 0L;
      long b = i < right.size() ? right.get(i) : 0L;
      if (a < b) {
        return -1;
      }
      if (a > b) {
        return 1;
      }
    }
    return 0;
  }

  private static boolean hasError(List<JarFinding> findings, String... prefixes) {
    for (JarFinding finding : findings) {
      if (finding.severity() != JarSeverity.ERROR) {
        continue;
      }
      for (String prefix : prefixes) {
        if (finding.code().startsWith(prefix) || finding.code().equals(prefix)) {
          return true;
        }
      }
    }
    return false;
  }

  private JarValidationReport finalize(
      String sha256,
      long size,
      Map<String, JarDescriptor> byEntry,
      JarDescriptor primary,
      JarChecks checks,
      List<JarFinding> findings,
      JarValidationLimits limits) {
    JarVerdict verdict = hasError(findings, "jar.") ? JarVerdict.REJECT : JarVerdict.ALLOW;
    Collections.sort(findings, JarFinding.ORDER);
    List<JarFinding> reported = findings;
    if (findings.size() > limits.maxFindings()) {
      reported = new ArrayList<JarFinding>(findings.subList(0, limits.maxFindings() - 1));
      reported.add(finding(JarSeverity.INFO, "jar.findings-truncated", ""));
    }
    return new JarValidationReport(sha256, size, verdict, checks, primary, reported);
  }

  private JarValidationReport simpleReport(String sha256, long size, JarFinding finding) {
    JarChecks checks = new JarChecks(false, false, false, false, false, false, false, false);
    List<JarFinding> findings = new ArrayList<JarFinding>();
    findings.add(finding);
    return new JarValidationReport(sha256, size, JarVerdict.REJECT, checks, null, findings);
  }

  private static JarFinding finding(
      JarSeverity severity, String code, String pointer, String... parameters) {
    return new JarFinding(severity, code, pointer, Arrays.asList(parameters));
  }
}
