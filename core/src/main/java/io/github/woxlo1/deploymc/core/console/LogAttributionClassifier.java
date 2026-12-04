package io.github.woxlo1.deploymc.core.console;

import io.github.woxlo1.deploymc.core.spi.ConsoleLine;
import io.github.woxlo1.deploymc.core.spi.LoadedPlugin;
import io.github.woxlo1.deploymc.core.verification.LogAttribution;
import java.util.List;
import java.util.Locale;

/** Ordered PART 33.7 heuristic attribution. Unknown is never treated as unattributed. */
public final class LogAttributionClassifier {
  private LogAttributionClassifier() {}

  public static LogAttribution classify(ConsoleLine line, List<LoadedPlugin> plugins) {
    if (line == null || plugins == null) {
      return LogAttribution.UNKNOWN;
    }
    String logger = line.loggerName();
    String message = line.message();
    for (LoadedPlugin plugin : plugins) {
      if (plugin == null || plugin.name() == null) {
        continue;
      }
      String name = plugin.name();
      if (name.equals(logger)
          || name.equals(bracketedName(message))
          || loggerNameMatches(logger, name)) {
        return LogAttribution.TARGET;
      }
      if (mainPackage(plugin).equals(logger)
          || (!mainPackage(plugin).isEmpty() && logger.startsWith(mainPackage(plugin) + "."))) {
        return LogAttribution.TARGET;
      }
    }
    // Unknown loaded-plugin snapshots cannot prove another plugin or an unattributed line.
    return plugins.isEmpty() ? LogAttribution.UNATTRIBUTED : LogAttribution.OTHER;
  }

  public static LogAttribution targetOnly(
      ConsoleLine line, List<LoadedPlugin> plugins, String targetPlugin) {
    LogAttribution attribution = classify(line, plugins);
    if (attribution != LogAttribution.TARGET) {
      return attribution;
    }
    return hasTarget(line, plugins, targetPlugin) ? LogAttribution.TARGET : LogAttribution.OTHER;
  }

  public static boolean exceptionLevel(String level) {
    if (level == null) {
      return false;
    }
    String normalized = level.toUpperCase(Locale.ROOT);
    return "ERROR".equals(normalized) || "SEVERE".equals(normalized);
  }

  private static boolean hasTarget(
      ConsoleLine line, List<LoadedPlugin> plugins, String targetPlugin) {
    if (targetPlugin == null || line == null || plugins == null) {
      return false;
    }
    for (LoadedPlugin plugin : plugins) {
      if (plugin != null && targetPlugin.equals(plugin.name())) {
        String name = plugin.name();
        return name.equals(line.loggerName())
            || name.equals(bracketedName(line.message()))
            || loggerNameMatches(line.loggerName(), name)
            || mainPackage(plugin).equals(line.loggerName())
            || (!mainPackage(plugin).isEmpty()
                && line.loggerName().startsWith(mainPackage(plugin) + "."));
      }
    }
    return false;
  }

  private static boolean loggerNameMatches(String logger, String name) {
    return logger != null
        && name != null
        && !name.isEmpty()
        && logger.toLowerCase(Locale.ROOT).startsWith(name.toLowerCase(Locale.ROOT) + ".");
  }

  private static String bracketedName(String message) {
    if (message == null || !message.startsWith("[")) {
      return "";
    }
    int end = message.indexOf(']');
    return end <= 1 ? "" : message.substring(1, end);
  }

  private static String mainPackage(LoadedPlugin plugin) {
    String main = plugin.mainClass();
    if (main == null) {
      return "";
    }
    int dot = main.lastIndexOf('.');
    return dot <= 0 ? "" : main.substring(0, dot);
  }
}
