package io.github.woxlo1.deploymc.core.jar;

import io.github.woxlo1.deploymc.core.validation.ValidationMessages;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** One deterministic finding in a JAR validation report. */
public final class JarFinding implements Comparable<JarFinding> {

  private static final int MAX_PARAMETERS = 8;
  private static final int MAX_PARAMETER_LENGTH = 256;

  public static final Comparator<JarFinding> ORDER =
      new Comparator<JarFinding>() {
        @Override
        public int compare(JarFinding left, JarFinding right) {
          int bySeverity = left.severity.compareTo(right.severity);
          if (bySeverity != 0) {
            return bySeverity;
          }
          int byCode = left.code.compareTo(right.code);
          if (byCode != 0) {
            return byCode;
          }
          int byPointer = left.pointer.compareTo(right.pointer);
          if (byPointer != 0) {
            return byPointer;
          }
          return join(left.parameters).compareTo(join(right.parameters));
        }
      };

  private final JarSeverity severity;
  private final String code;
  private final String pointer;
  private final List<String> parameters;

  public JarFinding(JarSeverity severity, String code, String pointer, List<String> parameters) {
    this.severity = Objects.requireNonNull(severity, "severity");
    this.code = requireCode(code);
    this.pointer = pointer == null ? "" : sanitize(pointer);
    this.parameters = sanitizeParameters(parameters);
  }

  public JarSeverity severity() {
    return severity;
  }

  public String code() {
    return code;
  }

  public String pointer() {
    return pointer;
  }

  public List<String> parameters() {
    return parameters;
  }

  public String detail(Locale locale) {
    return ValidationMessages.format(locale, "code." + code, parameters.toArray());
  }

  @Override
  public int compareTo(JarFinding other) {
    return ORDER.compare(this, other);
  }

  @Override
  public String toString() {
    return severity + " " + code + " " + pointer;
  }

  private static String requireCode(String code) {
    Objects.requireNonNull(code, "code");
    if (code.isEmpty()) {
      throw new IllegalArgumentException("code must not be blank");
    }
    return code;
  }

  private static List<String> sanitizeParameters(List<String> source) {
    if (source == null || source.isEmpty()) {
      return Collections.emptyList();
    }
    List<String> result = new ArrayList<String>(Math.min(source.size(), MAX_PARAMETERS));
    for (String value : source) {
      if (result.size() == MAX_PARAMETERS) {
        break;
      }
      result.add(sanitize(String.valueOf(value)));
    }
    return Collections.unmodifiableList(result);
  }

  private static String sanitize(String value) {
    String trimmed =
        value.length() > MAX_PARAMETER_LENGTH ? value.substring(0, MAX_PARAMETER_LENGTH) : value;
    StringBuilder result = new StringBuilder(trimmed.length());
    for (int i = 0; i < trimmed.length(); i++) {
      char c = trimmed.charAt(i);
      result.append(c < 0x20 || c == 0x7f ? '?' : c);
    }
    return result.toString();
  }

  private static String join(List<String> values) {
    StringBuilder result = new StringBuilder();
    for (String value : values) {
      if (result.length() > 0) {
        result.append('\u001f');
      }
      result.append(value);
    }
    return result.toString();
  }
}
