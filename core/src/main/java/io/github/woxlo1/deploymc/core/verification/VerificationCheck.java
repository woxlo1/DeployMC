package io.github.woxlo1.deploymc.core.verification;

import io.github.woxlo1.deploymc.core.bundle.BundleHealthCheck;
import io.github.woxlo1.deploymc.core.bundle.BundleHealthCheckKind;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** Immutable bounded verification declaration. */
public final class VerificationCheck {
  private final VerificationCheckKind kind;
  private final String name;
  private final long timeoutSeconds;
  private final long gracePeriodMillis;
  private final String targetPlugin;
  private final String regex;
  private final Pattern pattern;
  private final String command;
  private final CommandOutputMatch commandOutputMatch;
  private final String expectedOutput;
  private final String httpUrl;
  private final int expectedHttpStatus;
  private final String httpBodyRegex;
  private final boolean bundleCheck;

  private VerificationCheck(
      VerificationCheckKind kind,
      String name,
      long timeoutSeconds,
      long gracePeriodMillis,
      String targetPlugin,
      String regex,
      String command,
      CommandOutputMatch commandOutputMatch,
      String expectedOutput,
      String httpUrl,
      int expectedHttpStatus,
      String httpBodyRegex,
      boolean bundleCheck) {
    this.kind = kind;
    this.name = name;
    this.timeoutSeconds = timeoutSeconds;
    this.gracePeriodMillis = gracePeriodMillis;
    this.targetPlugin = targetPlugin;
    this.regex = regex;
    this.pattern = regex == null ? null : compile(regex);
    this.command = command;
    this.commandOutputMatch = commandOutputMatch;
    this.expectedOutput = expectedOutput;
    this.httpUrl = httpUrl;
    this.expectedHttpStatus = expectedHttpStatus;
    this.httpBodyRegex = httpBodyRegex;
    this.bundleCheck = bundleCheck;
    if (this.httpBodyRegex != null) {
      compile(this.httpBodyRegex);
    }
  }

  public static VerificationCheck pluginEnabled(
      String name, String targetPlugin, long timeoutSeconds) {
    return create(
        VerificationCheckKind.PLUGIN_ENABLED,
        name,
        timeoutSeconds,
        0L,
        requireTarget(targetPlugin),
        null,
        null,
        null,
        null,
        null,
        200,
        null,
        false);
  }

  public static VerificationCheck serverReady(String name) {
    return serverReady(name, VerificationLimits.DEFAULT_SERVER_READY_TIMEOUT_SECONDS, 0L);
  }

  public static VerificationCheck serverReady(
      String name, long timeoutSeconds, long gracePeriodMillis) {
    return create(
        VerificationCheckKind.SERVER_READY,
        name,
        timeoutSeconds,
        gracePeriodMillis,
        null,
        null,
        null,
        null,
        null,
        null,
        200,
        null,
        false);
  }

  public static VerificationCheck noAttributedException(
      String name, String targetPlugin, long timeoutSeconds, long gracePeriodMillis) {
    return create(
        VerificationCheckKind.NO_ATTRIBUTED_EXCEPTION,
        name,
        timeoutSeconds,
        gracePeriodMillis,
        requireTarget(targetPlugin),
        null,
        null,
        null,
        null,
        null,
        200,
        null,
        false);
  }

  public static VerificationCheck logRegexMustAppear(
      String name, String regex, long timeoutSeconds, long gracePeriodMillis) {
    return create(
        VerificationCheckKind.LOG_REGEX_MUST_APPEAR,
        name,
        timeoutSeconds,
        gracePeriodMillis,
        null,
        requireRegex(regex),
        null,
        null,
        null,
        null,
        200,
        null,
        false);
  }

  public static VerificationCheck logRegexMustNotAppear(
      String name, String regex, long timeoutSeconds, long gracePeriodMillis) {
    return create(
        VerificationCheckKind.LOG_REGEX_MUST_NOT_APPEAR,
        name,
        timeoutSeconds,
        gracePeriodMillis,
        null,
        requireRegex(regex),
        null,
        null,
        null,
        null,
        200,
        null,
        false);
  }

  public static VerificationCheck consoleCommandOutput(
      String name,
      String command,
      long timeoutSeconds,
      long gracePeriodMillis,
      CommandOutputMatch outputMatch,
      String expectedOutput) {
    requireBound(command, 1, VerificationLimits.MAX_COMMAND_LENGTH, "verification.invalid-command");
    if (outputMatch == null) {
      throw new VerificationException("verification.invalid-output-match");
    }
    requireBound(
        expectedOutput,
        0,
        VerificationLimits.MAX_EXPECTED_OUTPUT_LENGTH,
        "verification.invalid-expected-output");
    if (outputMatch == CommandOutputMatch.REGEX) {
      requireRegex(expectedOutput);
    }
    return create(
        VerificationCheckKind.CONSOLE_COMMAND_OUTPUT,
        name,
        timeoutSeconds,
        gracePeriodMillis,
        null,
        null,
        command,
        outputMatch,
        expectedOutput,
        null,
        200,
        null,
        false);
  }

  public static VerificationCheck httpProbe(
      String name,
      String url,
      long timeoutSeconds,
      long gracePeriodMillis,
      int expectedStatus,
      String bodyRegex) {
    requireBound(url, 1, VerificationLimits.MAX_HTTP_URL_LENGTH, "verification.http-unsafe-url");
    LocalHttpProbe.requireSafeUrl(url);
    if (expectedStatus < 100 || expectedStatus > 599) {
      throw new VerificationException("verification.invalid-http-status");
    }
    if (bodyRegex != null) {
      requireRegex(bodyRegex);
    }
    return create(
        VerificationCheckKind.HTTP_PROBE,
        name,
        timeoutSeconds,
        gracePeriodMillis,
        null,
        null,
        null,
        null,
        null,
        url,
        expectedStatus,
        bodyRegex,
        false);
  }

  /** Maps only the closed WP-5.4 kinds; it never widens bundle vocabulary. */
  public static VerificationCheck fromBundle(BundleHealthCheck check, String targetPlugin) {
    if (check == null) {
      throw new VerificationException("verification.invalid-check");
    }
    String name = "health." + check.kind().wire();
    long timeout = check.timeoutSeconds();
    if (timeout < 0L || timeout > VerificationLimits.MAX_BUNDLE_TIMEOUT_SECONDS) {
      throw new VerificationException("verification.invalid-timeout");
    }
    if (check.kind() == BundleHealthCheckKind.PLUGIN_ENABLED) {
      requireTarget(targetPlugin);
      return create(
          VerificationCheckKind.PLUGIN_ENABLED,
          name,
          timeout,
          0L,
          targetPlugin,
          null,
          null,
          null,
          null,
          null,
          200,
          null,
          true);
    }
    if (check.kind() == BundleHealthCheckKind.SERVER_READY) {
      return create(
          VerificationCheckKind.SERVER_READY,
          name,
          timeout,
          0L,
          null,
          null,
          null,
          null,
          null,
          null,
          200,
          null,
          true);
    }
    if (check.kind() == BundleHealthCheckKind.NO_ATTRIBUTED_EXCEPTION) {
      requireTarget(targetPlugin);
      return create(
          VerificationCheckKind.NO_ATTRIBUTED_EXCEPTION,
          name,
          timeout,
          0L,
          targetPlugin,
          null,
          null,
          null,
          null,
          null,
          200,
          null,
          true);
    }
    throw new VerificationException("verification.invalid-check");
  }

  private static VerificationCheck create(
      VerificationCheckKind kind,
      String name,
      long timeoutSeconds,
      long gracePeriodMillis,
      String targetPlugin,
      String regex,
      String command,
      CommandOutputMatch commandOutputMatch,
      String expectedOutput,
      String httpUrl,
      int expectedHttpStatus,
      String httpBodyRegex,
      boolean bundleCheck) {
    if (kind == null) {
      throw new VerificationException("verification.invalid-check");
    }
    requireBound(name, 1, VerificationLimits.MAX_NAME_LENGTH, "verification.invalid-name");
    long maxTimeout =
        bundleCheck
            ? VerificationLimits.MAX_BUNDLE_TIMEOUT_SECONDS
            : VerificationLimits.MAX_TIMEOUT_SECONDS;
    long minTimeout = bundleCheck ? 0L : 1L;
    if (timeoutSeconds < minTimeout || timeoutSeconds > maxTimeout) {
      throw new VerificationException("verification.invalid-timeout");
    }
    if (gracePeriodMillis < 0L || gracePeriodMillis > VerificationLimits.MAX_GRACE_PERIOD_MILLIS) {
      throw new VerificationException("verification.invalid-grace-period");
    }
    return new VerificationCheck(
        kind,
        name,
        timeoutSeconds,
        gracePeriodMillis,
        targetPlugin,
        regex,
        command,
        commandOutputMatch,
        expectedOutput,
        httpUrl,
        expectedHttpStatus,
        httpBodyRegex,
        bundleCheck);
  }

  private static String requireRegex(String value) {
    requireBound(value, 1, VerificationLimits.MAX_REGEX_LENGTH, "verification.invalid-regex");
    compile(value);
    return value;
  }

  private static Pattern compile(String regex) {
    try {
      return Pattern.compile(regex);
    } catch (PatternSyntaxException invalid) {
      throw new VerificationException("verification.invalid-regex", invalid);
    }
  }

  private static String requireTarget(String target) {
    requireBound(
        target,
        1,
        VerificationLimits.MAX_TARGET_PLUGIN_LENGTH,
        "verification.invalid-target-plugin");
    return target;
  }

  private static void requireBound(String value, int minimum, int maximum, String messageKey) {
    if (value == null) {
      throw new VerificationException(messageKey);
    }
    int length = value.getBytes(StandardCharsets.UTF_8).length;
    if (length < minimum || length > maximum) {
      throw new VerificationException(messageKey);
    }
  }

  public VerificationCheckKind kind() {
    return kind;
  }

  public String name() {
    return name;
  }

  public long timeoutSeconds() {
    return timeoutSeconds;
  }

  public long gracePeriodMillis() {
    return gracePeriodMillis;
  }

  public String targetPlugin() {
    return targetPlugin;
  }

  public String regex() {
    return regex;
  }

  public Pattern pattern() {
    return pattern;
  }

  public String command() {
    return command;
  }

  public CommandOutputMatch commandOutputMatch() {
    return commandOutputMatch;
  }

  public String expectedOutput() {
    return expectedOutput;
  }

  public String httpUrl() {
    return httpUrl;
  }

  public int expectedHttpStatus() {
    return expectedHttpStatus;
  }

  public String httpBodyRegex() {
    return httpBodyRegex;
  }

  public boolean bundleCheck() {
    return bundleCheck;
  }

  public boolean required() {
    // Every declared check is required; there is no silent NOT_RUN downgrade.
    return true;
  }
}
