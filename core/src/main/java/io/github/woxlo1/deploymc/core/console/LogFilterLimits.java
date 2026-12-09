package io.github.woxlo1.deploymc.core.console;

/** Declared filter limits shared with the cross-implementation vectors. */
public final class LogFilterLimits {

  public static final int MAX_EXPRESSION_LENGTH = 4096;
  public static final int MAX_REGEX_LENGTH = 256;
  public static final int MAX_NESTING_DEPTH = 16;
  public static final long MAX_DURATION_MILLIS = 365L * 24L * 60L * 60L * 1000L;

  private LogFilterLimits() {}
}
