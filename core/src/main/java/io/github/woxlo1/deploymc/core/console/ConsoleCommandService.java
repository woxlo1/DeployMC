package io.github.woxlo1.deploymc.core.console;

import java.util.Locale;
import java.util.Objects;

/**
 * Command execution boundary: hard unsafe guard, per-identity rate limit, host command policy,
 * one-time confirmation for dangerous commands, platform dispatch, and an audit callback for every
 * attempt. RBAC for {@code console.command} is enforced by the caller before this service.
 */
public final class ConsoleCommandService {

  /** Platform dispatch result, mapped by the adapter from its own API. */
  public enum CommandDispatch {
    EXECUTED,
    SCHEDULED,
    NOT_FOUND,
    REJECTED
  }

  /** Dispatches on the correct platform thread; never blocks the caller. */
  public interface CommandDispatcher {
    CommandDispatch dispatch(String command);
  }

  /** Records every attempt. The host adapter writes a durable audit record. */
  public interface CommandAudit {
    void record(String identityId, String command, CommandOutcome outcome);
  }

  private final CommandPolicy policy;
  private final CommandRateLimiter rateLimiter;
  private final CommandConfirmationStore confirmations;
  private final CommandDispatcher dispatcher;
  private final CommandAudit audit;

  public ConsoleCommandService(
      CommandPolicy policy,
      CommandRateLimiter rateLimiter,
      CommandConfirmationStore confirmations,
      CommandDispatcher dispatcher,
      CommandAudit audit) {
    this.policy = Objects.requireNonNull(policy, "policy");
    this.rateLimiter = Objects.requireNonNull(rateLimiter, "rateLimiter");
    this.confirmations = Objects.requireNonNull(confirmations, "confirmations");
    this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher");
    this.audit = Objects.requireNonNull(audit, "audit");
  }

  public CommandResult execute(String identityId, String command, String confirmationToken) {
    if (identityId == null
        || identityId.isEmpty()
        || command == null
        || CommandPolicy.clean(command).isEmpty()
        || command.length() > CommandPolicy.MAX_COMMAND_LENGTH) {
      return finish(identityId, command, CommandOutcome.INVALID, "invalid command");
    }
    if (UnsafeCommandGuard.isUnsafe(command)) {
      return finish(identityId, command, CommandOutcome.UNSAFE, "command is blocked");
    }
    if (!rateLimiter.tryAcquire(identityId)) {
      return finish(identityId, command, CommandOutcome.RATE_LIMITED, "too many commands");
    }

    CommandPolicy.Decision decision = policy.decide(command);
    if (decision == CommandPolicy.Decision.DENY) {
      return finish(identityId, command, CommandOutcome.DENIED, "command is not allowed");
    }
    if (decision == CommandPolicy.Decision.CONFIRM) {
      if (confirmationToken == null) {
        String token = confirmations.issue(identityId, command);
        audit.record(identityId, command, CommandOutcome.CONFIRMATION_REQUIRED);
        return CommandResult.confirmationRequired(token);
      }
      CommandConfirmationStore.Status status =
          confirmations.consume(confirmationToken, identityId, command);
      if (status != CommandConfirmationStore.Status.CONFIRMED) {
        return finish(
            identityId,
            command,
            CommandOutcome.CONFIRMATION_INVALID,
            "confirmation " + status.name().toLowerCase(Locale.ROOT));
      }
    }

    CommandDispatch dispatch;
    try {
      dispatch = dispatcher.dispatch(CommandPolicy.clean(command));
    } catch (RuntimeException failure) {
      return finish(identityId, command, CommandOutcome.FAILED, "dispatch failed");
    }
    if (dispatch == CommandDispatch.EXECUTED) {
      return finish(identityId, command, CommandOutcome.EXECUTED, "executed");
    }
    if (dispatch == CommandDispatch.SCHEDULED) {
      return finish(identityId, command, CommandOutcome.SCHEDULED, "scheduled");
    }
    if (dispatch == CommandDispatch.NOT_FOUND) {
      return finish(identityId, command, CommandOutcome.FAILED, "command not found");
    }
    return finish(identityId, command, CommandOutcome.FAILED, "dispatch rejected");
  }

  private CommandResult finish(
      String identityId, String command, CommandOutcome outcome, String detail) {
    audit.record(identityId, command, outcome);
    return CommandResult.of(outcome, detail);
  }
}
