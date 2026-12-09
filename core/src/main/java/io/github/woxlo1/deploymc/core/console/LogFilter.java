package io.github.woxlo1.deploymc.core.console;

import java.time.Instant;
import java.util.Map;

/** Parsed log filter expression shared by the server, CLI, and UI. */
public interface LogFilter {

  boolean matches(FilterEvent event, Instant now);

  /** Canonical fixture-notation AST; the shape is documented in the filter specification. */
  Map<String, Object> canonicalAst();
}
