package io.github.woxlo1.deploymc.core.verification;

/** Closed WP-5.6 safety bounds. */
public final class VerificationLimits {
  public static final int MAX_CHECKS = 100;
  public static final int MAX_NAME_LENGTH = 128;
  public static final int MAX_TARGET_PLUGIN_LENGTH = 256;
  public static final int MAX_REGEX_LENGTH = 256;
  public static final int MAX_COMMAND_LENGTH = 4096;
  public static final int MAX_EXPECTED_OUTPUT_LENGTH = 1_048_576;
  public static final int MAX_LOG_MESSAGE_LENGTH = 1_048_576;
  public static final int MAX_CONSOLE_OUTPUT_LENGTH = 1_048_576;
  public static final int MAX_HTTP_RESPONSE_LENGTH = 1_048_576;
  public static final long MAX_TIMEOUT_SECONDS = 1800L;
  public static final long MAX_BUNDLE_TIMEOUT_SECONDS = 600L;
  public static final long MAX_GRACE_PERIOD_MILLIS = 60_000L;
  public static final long DEFAULT_SERVER_READY_TIMEOUT_SECONDS = 180L;
  public static final int MAX_HTTP_URL_LENGTH = 4096;
  public static final int MAX_LOG_LINES = 10_000;

  private VerificationLimits() {}
}
