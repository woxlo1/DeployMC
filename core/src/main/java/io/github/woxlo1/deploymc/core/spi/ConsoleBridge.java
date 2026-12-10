package io.github.woxlo1.deploymc.core.spi;

import io.github.woxlo1.deploymc.core.console.ConsoleCommandService;
import java.util.function.Consumer;

/** Platform-independent access to server logs and command dispatch. */
public interface ConsoleBridge {

  /**
   * Subscribes to new console lines.
   *
   * @return a subscription that must be closed to detach the listener
   */
  AutoCloseable subscribe(Consumer<ConsoleLine> listener);

  /**
   * Dispatches a command on the correct platform thread and reports what the platform observed. A
   * scheduled dispatch cannot report the command result.
   */
  ConsoleCommandService.CommandDispatch dispatchCommand(String command);
}
