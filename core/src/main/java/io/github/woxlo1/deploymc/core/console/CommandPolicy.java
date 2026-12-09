package io.github.woxlo1.deploymc.core.console;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Host-controlled command allow/deny/confirm policy. Evaluation order is deny, then confirm, then
 * allow; a command matching no allow pattern is denied. Patterns are case-insensitive globs where
 * {@code *} matches any run of characters.
 */
public final class CommandPolicy {

  public static final int MAX_PATTERNS = 256;
  public static final int MAX_PATTERN_LENGTH = 256;
  public static final int MAX_COMMAND_LENGTH = 512;

  /** Policy decision for one command. */
  public enum Decision {
    ALLOW,
    DENY,
    CONFIRM
  }

  private final List<String> allow;
  private final List<String> deny;
  private final List<String> confirm;

  private CommandPolicy(List<String> allow, List<String> deny, List<String> confirm) {
    this.allow = validate(allow, "allow");
    this.deny = validate(deny, "deny");
    this.confirm = validate(confirm, "confirm");
  }

  public static CommandPolicy of(List<String> allow, List<String> deny, List<String> confirm) {
    return new CommandPolicy(allow, deny, confirm);
  }

  /** Deny-all policy used when no host configuration is supplied. */
  public static CommandPolicy denyAll() {
    return new CommandPolicy(
        Collections.<String>emptyList(),
        Collections.<String>emptyList(),
        Collections.<String>emptyList());
  }

  public Decision decide(String command) {
    String normalized = normalize(command);
    if (normalized.isEmpty() || normalized.length() > MAX_COMMAND_LENGTH) {
      return Decision.DENY;
    }
    if (matchesAny(deny, normalized)) {
      return Decision.DENY;
    }
    if (matchesAny(confirm, normalized)) {
      return Decision.CONFIRM;
    }
    if (matchesAny(allow, normalized)) {
      return Decision.ALLOW;
    }
    return Decision.DENY;
  }

  public List<String> allow() {
    return allow;
  }

  public List<String> deny() {
    return deny;
  }

  public List<String> confirm() {
    return confirm;
  }

  /** Normalizes for matching only: trimmed, one leading slash removed, whitespace collapsed. */
  public static String clean(String command) {
    if (command == null) {
      return "";
    }
    String value = command.trim();
    if (value.startsWith("/")) {
      value = value.substring(1);
    }
    StringBuilder normalized = new StringBuilder();
    boolean pendingSpace = false;
    for (int index = 0; index < value.length(); index++) {
      char character = value.charAt(index);
      if (Character.isWhitespace(character)) {
        pendingSpace = normalized.length() > 0;
        continue;
      }
      if (pendingSpace) {
        normalized.append(' ');
        pendingSpace = false;
      }
      normalized.append(character);
    }
    return normalized.toString();
  }

  /** Lower-cased form used for every policy, guard, and confirmation comparison. */
  public static String normalize(String command) {
    return clean(command).toLowerCase(Locale.ROOT);
  }

  /** Case-insensitive glob match used by the policy; exposed for deterministic tests. */
  public static boolean matches(String pattern, String command) {
    if (pattern == null) {
      return false;
    }
    String candidate = normalize(command);
    String glob = pattern.trim().toLowerCase(Locale.ROOT);
    int patternIndex = 0;
    int candidateIndex = 0;
    int starIndex = -1;
    int starCandidate = 0;
    while (candidateIndex < candidate.length()) {
      if (patternIndex < glob.length() && glob.charAt(patternIndex) == '*') {
        starIndex = patternIndex++;
        starCandidate = candidateIndex;
      } else if (patternIndex < glob.length()
          && glob.charAt(patternIndex) == candidate.charAt(candidateIndex)) {
        patternIndex++;
        candidateIndex++;
      } else if (starIndex >= 0) {
        patternIndex = starIndex + 1;
        candidateIndex = ++starCandidate;
      } else {
        return false;
      }
    }
    while (patternIndex < glob.length() && glob.charAt(patternIndex) == '*') {
      patternIndex++;
    }
    return patternIndex == glob.length();
  }

  private static boolean matchesAny(List<String> patterns, String command) {
    for (String pattern : patterns) {
      if (matches(pattern, command)) {
        return true;
      }
    }
    return false;
  }

  private static List<String> validate(List<String> patterns, String name) {
    List<String> source = patterns == null ? Collections.<String>emptyList() : patterns;
    if (source.size() > MAX_PATTERNS) {
      throw new IllegalArgumentException(name);
    }
    List<String> copy = new ArrayList<String>();
    for (String pattern : source) {
      if (pattern == null) {
        throw new IllegalArgumentException(name);
      }
      String trimmed = pattern.trim();
      if (trimmed.isEmpty() || trimmed.length() > MAX_PATTERN_LENGTH) {
        throw new IllegalArgumentException(name);
      }
      for (int index = 0; index < trimmed.length(); index++) {
        char character = trimmed.charAt(index);
        if (character < 0x20 || character == 0x7f) {
          throw new IllegalArgumentException(name);
        }
      }
      copy.add(trimmed);
    }
    return Collections.unmodifiableList(copy);
  }
}
