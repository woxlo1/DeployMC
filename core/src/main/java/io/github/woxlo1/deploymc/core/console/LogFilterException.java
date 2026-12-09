package io.github.woxlo1.deploymc.core.console;

/** Stable filter rejection with a code shared across implementations. */
public final class LogFilterException extends Exception {

  private static final long serialVersionUID = 1L;

  private final String code;

  public LogFilterException(String code, String detail) {
    super(code + (detail == null || detail.isEmpty() ? "" : ": " + detail));
    this.code = code;
  }

  public String code() {
    return code;
  }
}
