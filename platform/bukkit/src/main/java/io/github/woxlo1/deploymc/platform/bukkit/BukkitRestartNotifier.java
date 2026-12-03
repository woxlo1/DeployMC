package io.github.woxlo1.deploymc.platform.bukkit;

import io.github.woxlo1.deploymc.core.restart.RestartMessages;
import io.github.woxlo1.deploymc.core.restart.RestartNotifier;
import io.github.woxlo1.deploymc.core.spi.PlatformScheduler;
import java.util.Locale;
import org.bukkit.Server;
import org.bukkit.entity.Player;

/** Broadcasts localized legacy-compatible restart messages on the platform scheduler. */
public final class BukkitRestartNotifier implements RestartNotifier {

  private final Server server;
  private final PlatformScheduler scheduler;
  private final Locale defaultLocale;

  public BukkitRestartNotifier(Server server, PlatformScheduler scheduler, Locale defaultLocale) {
    if (server == null) {
      throw new IllegalArgumentException("server");
    }
    if (scheduler == null) {
      throw new IllegalArgumentException("scheduler");
    }
    this.server = server;
    this.scheduler = scheduler;
    this.defaultLocale = defaultLocale == null ? Locale.ROOT : defaultLocale;
  }

  @Override
  public void notifyPlayers(final String messageKey, final int secondsRemaining) {
    scheduler.runGlobal(
        new Runnable() {
          @Override
          public void run() {
            String consoleMessage =
                RestartMessages.format(
                    defaultLocale, messageKey, Integer.valueOf(secondsRemaining));
            server.getConsoleSender().sendMessage(consoleMessage);
            for (Player player : server.getOnlinePlayers()) {
              Locale locale = SenderLocaleResolver.resolve(player).orElse(defaultLocale);
              player.sendMessage(
                  RestartMessages.format(locale, messageKey, Integer.valueOf(secondsRemaining)));
            }
          }
        });
  }
}
