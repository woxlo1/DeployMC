package io.github.woxlo1.deploymc.core.console;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Hard block for commands that would re-enter DeployMC's own lifecycle or stop the server while a
 * command is being dispatched. This is independent of the configurable policy and cannot be allowed
 * away. The list is closed and intentionally small.
 */
public final class UnsafeCommandGuard {

  private static final Set<String> SERVER_LIFECYCLE =
      Collections.unmodifiableSet(
          new HashSet<String>(Arrays.asList("stop", "restart", "reload", "end")));
  private static final Set<String> DEPLOYMC_LIFECYCLE =
      Collections.unmodifiableSet(
          new HashSet<String>(
              Arrays.asList("reload", "restart", "stop", "disable", "unload", "shutdown")));

  private UnsafeCommandGuard() {}

  /** True when the command is on the closed unsafe list. */
  public static boolean isUnsafe(String command) {
    String normalized = CommandPolicy.normalize(command);
    if (normalized.isEmpty()) {
      return false;
    }
    String[] tokens = normalized.split(" ");
    String first = tokens[0].toLowerCase(Locale.ROOT);
    if (SERVER_LIFECYCLE.contains(first)) {
      return true;
    }
    if (("deploymc".equals(first) || "dmc".equals(first)) && tokens.length > 1) {
      return DEPLOYMC_LIFECYCLE.contains(tokens[1].toLowerCase(Locale.ROOT));
    }
    return false;
  }

  public static List<String> serverLifecycle() {
    return Collections.unmodifiableList(Arrays.asList("stop", "restart", "reload", "end"));
  }
}
