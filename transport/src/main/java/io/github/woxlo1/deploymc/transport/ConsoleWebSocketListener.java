package io.github.woxlo1.deploymc.transport;

import io.github.woxlo1.deploymc.core.audit.AuditJson;
import io.github.woxlo1.deploymc.core.console.CommandOutcome;
import io.github.woxlo1.deploymc.core.console.CommandResult;
import io.github.woxlo1.deploymc.core.console.ConsoleCommandService;
import io.github.woxlo1.deploymc.core.console.LogFilter;
import io.github.woxlo1.deploymc.core.console.LogFilterException;
import io.github.woxlo1.deploymc.core.console.LogFilterParser;
import io.github.woxlo1.deploymc.core.rbac.RbacEvaluator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Transport WebSocket listener for the {@code console} event channel. Subscriptions are explicit,
 * filters use the shared expression language under {@code filters.expression}, console commands run
 * through the bounded command service, and malformed control frames are ignored fail-closed.
 */
public final class ConsoleWebSocketListener implements WebSocketListener {

  public static final String PERMISSION_CONSOLE_COMMAND = "console.command";
  private static final int MAX_REQUEST_ID_CHARS = 128;
  private static final int MIN_REQUEST_ID_CHARS = 8;

  private final ConsoleEventPublisher publisher;
  private final ConsoleCommandService commandService;
  private final RbacEvaluator rbac;

  public ConsoleWebSocketListener(ConsoleEventPublisher publisher) {
    this(publisher, null, null);
  }

  public ConsoleWebSocketListener(
      ConsoleEventPublisher publisher,
      ConsoleCommandService commandService,
      RbacEvaluator rbac) {
    this.publisher = Objects.requireNonNull(publisher, "publisher");
    this.commandService = commandService;
    this.rbac = rbac;
  }

  @Override
  public void onOpen(WebSocketSession session) {
    // Console delivery is opt-in; the client must subscribe explicitly.
  }

  @Override
  public void onText(WebSocketSession session, String text) {
    if (session == null || text == null) {
      return;
    }
    Map<String, Object> control;
    try {
      control = AuditJson.parseObject(text);
    } catch (RuntimeException failure) {
      return;
    }
    Object type = control.get("type");
    if ("ping".equals(type)) {
      publisher.pong(session);
      return;
    }
    if ("console.command".equals(type)) {
      handleCommand(session, control);
      return;
    }
    if (!"subscribe".equals(type) && !"unsubscribe".equals(type)) {
      return;
    }
    Object channelsValue = control.get("channels");
    if (!(channelsValue instanceof List)) {
      return;
    }
    boolean wantsConsole = false;
    for (Object channel : (List<?>) channelsValue) {
      if ("console".equals(channel)) {
        wantsConsole = true;
      }
    }
    if (!wantsConsole) {
      return;
    }
    if ("unsubscribe".equals(type)) {
      publisher.unsubscribe(session);
      return;
    }
    LogFilter filter = null;
    Object filtersValue = control.get("filters");
    if (filtersValue != null) {
      if (!(filtersValue instanceof Map)) {
        return;
      }
      Object expression = ((Map<?, ?>) filtersValue).get("expression");
      if (expression != null) {
        if (!(expression instanceof String)) {
          return;
        }
        try {
          filter = LogFilterParser.parse((String) expression);
        } catch (LogFilterException invalid) {
          // Fail closed: an invalid filter never widens into an unfiltered subscription.
          return;
        }
      }
    }
    if (!publisher.subscribe(session, filter)) {
      session.close();
    }
  }

  private void handleCommand(WebSocketSession session, Map<String, Object> control) {
    if (commandService == null || rbac == null || session.context() == null
        || session.context().identity() == null) {
      return;
    }
    Object idValue = control.get("id");
    if (!(idValue instanceof String)
        || ((String) idValue).length() < MIN_REQUEST_ID_CHARS
        || ((String) idValue).length() > MAX_REQUEST_ID_CHARS) {
      return;
    }
    Object commandValue = control.get("command");
    if (!(commandValue instanceof String)) {
      return;
    }
    Object confirmationValue = control.get("confirmation");
    if (confirmationValue != null && !(confirmationValue instanceof String)) {
      return;
    }
    String requestId = (String) idValue;
    if (!rbac.authorize(session.context().identity(), PERMISSION_CONSOLE_COMMAND, null).allowed()) {
      publisher.sendCommandResult(
          session, requestId, CommandResult.of(CommandOutcome.DENIED, "rbac denied"));
      return;
    }
    CommandResult result =
        commandService.execute(
            session.context().identity(),
            (String) commandValue,
            (String) confirmationValue);
    publisher.sendCommandResult(session, requestId, result);
  }

  @Override
  public void onClose(WebSocketSession session) {
    publisher.unsubscribe(session);
  }

  @Override
  public boolean onPermissionRevoked(WebSocketSession session) {
    publisher.unsubscribe(session);
    return false;
  }
}
