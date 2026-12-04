package io.github.woxlo1.deploymc.core.verification;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Immutable complete/incomplete log evidence. Unknown never proves a negative. */
public final class LogEvidence {
  private final List<LogLine> lines;
  private final boolean complete;
  private final boolean attributionKnown;
  private final boolean exceptionAttributionKnown;
  private final boolean captureCoversEnable;
  private final boolean observationWindowComplete;

  public LogEvidence(
      List<LogLine> lines,
      boolean complete,
      boolean attributionKnown,
      boolean exceptionAttributionKnown,
      boolean captureCoversEnable,
      boolean observationWindowComplete) {
    Objects.requireNonNull(lines, "lines");
    if (lines.size() > VerificationLimits.MAX_LOG_LINES) {
      throw new VerificationException("verification.invalid-log-evidence");
    }
    for (LogLine line : lines) {
      if (line == null) {
        throw new VerificationException("verification.invalid-log-evidence");
      }
    }
    this.lines = Collections.unmodifiableList(new ArrayList<LogLine>(lines));
    this.complete = complete;
    this.attributionKnown = attributionKnown;
    this.exceptionAttributionKnown = exceptionAttributionKnown;
    this.captureCoversEnable = captureCoversEnable;
    this.observationWindowComplete = observationWindowComplete;
  }

  public List<LogLine> lines() {
    return lines;
  }

  public boolean complete() {
    return complete;
  }

  public boolean attributionKnown() {
    return attributionKnown;
  }

  public boolean exceptionAttributionKnown() {
    return exceptionAttributionKnown;
  }

  public boolean captureCoversEnable() {
    return captureCoversEnable;
  }

  public boolean observationWindowComplete() {
    return observationWindowComplete;
  }
}
