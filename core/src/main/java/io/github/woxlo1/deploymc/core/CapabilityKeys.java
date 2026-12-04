package io.github.woxlo1.deploymc.core;

/** Stable capability keys reported by platform adapters. */
public final class CapabilityKeys {

  public static final String LOG_CAPTURE = "log.capture";
  public static final String LOG_CAPTURE_STRUCTURED = "log.capture.structured";
  public static final String LOG_ATTRIBUTION = "log.attribution";
  public static final String CONSOLE_COMMAND = "console.command";
  public static final String COMMAND_DISPATCH = "command.dispatch";
  public static final String COMMAND_OUTPUT = "command.output";
  public static final String LOCAL_HTTP_PROBE = "local.http-probe";
  public static final String SERVER_READY = "server.ready";
  public static final String SERVER_SAVE = "server.save";
  public static final String SERVER_SHUTDOWN = "server.shutdown";
  public static final String SERVER_RESTART_SCRIPT = "server.restart.script";
  public static final String PLUGINS_ENUMERATE = "plugins.enumerate";
  public static final String PLUGINS_ENABLE_STATE = "plugins.enable-state";
  public static final String PLUGINS_LOAD_ERRORS = "plugins.load-errors";
  public static final String UPDATE_FOLDER = "update-folder";
  public static final String SCHEDULER_REGION = "scheduler.region";
  public static final String PLAYERS_LOCALE = "players.locale";
  public static final String PLAYERS_BROADCAST = "players.broadcast";

  private CapabilityKeys() {}
}
