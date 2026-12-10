package io.github.woxlo1.deploymc.core.console;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.auth.Identity;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import org.junit.jupiter.api.Test;

class CommandExecutionTest {

  private static final Identity USER_1 = identity("user-1");
  private static final Identity USER_2 = identity("user-2");
  private static final Identity OTHER_USER = identity("other-user");

  private static Identity identity(String id) {
    return new Identity(id, id, "session", false, Collections.<String>emptyList());
  }

  @Test
  void policyEvaluationOrderIsDenyThenConfirmThenAllow() {
    CommandPolicy policy =
        CommandPolicy.of(
            Collections.singletonList("*"),
            Collections.singletonList("stop"),
            Arrays.asList("reload", "whitelist *"));

    assertEquals(CommandPolicy.Decision.DENY, policy.decide("stop"));
    assertEquals(CommandPolicy.Decision.DENY, policy.decide("/STOP"));
    assertEquals(CommandPolicy.Decision.CONFIRM, policy.decide("reload"));
    assertEquals(CommandPolicy.Decision.CONFIRM, policy.decide("whitelist add Steve"));
    assertEquals(CommandPolicy.Decision.ALLOW, policy.decide("say hello"));
    assertEquals(CommandPolicy.Decision.DENY, CommandPolicy.denyAll().decide("say hello"));
    assertEquals(CommandPolicy.Decision.DENY, policy.decide(""));
    assertEquals(CommandPolicy.Decision.DENY, policy.decide(null));

    assertTrue(CommandPolicy.matches("*", "anything"));
    assertTrue(CommandPolicy.matches("op *", "op Steve"));
    assertFalse(CommandPolicy.matches("op *", "deop Steve"));
    assertTrue(CommandPolicy.matches("whitelist *", "/whitelist   add  Steve"));
    assertTrue(CommandPolicy.matches("level?", "level?"));
  }

  @Test
  void unsafeGuardBlocksLifecycleCommands() {
    assertTrue(UnsafeCommandGuard.isUnsafe("stop"));
    assertTrue(UnsafeCommandGuard.isUnsafe("/restart"));
    assertTrue(UnsafeCommandGuard.isUnsafe("deploymc reload"));
    assertTrue(UnsafeCommandGuard.isUnsafe("dmc disable"));
    assertFalse(UnsafeCommandGuard.isUnsafe("say stop"));
    assertFalse(UnsafeCommandGuard.isUnsafe("deploymc status"));
  }

  @Test
  void unsafeCommandIsNeverDispatched() {
    RecordingDispatcher dispatcher = new RecordingDispatcher();
    RecordingAudit audit = new RecordingAudit();
    ConsoleCommandService service =
        service(CommandPolicy.of(Collections.singletonList("*"), null, null), dispatcher, audit);

    CommandResult result = service.execute(USER_1, "stop", null);

    assertEquals(CommandOutcome.UNSAFE, result.outcome());
    assertTrue(dispatcher.commands.isEmpty());
    assertEquals(Collections.singletonList(CommandOutcome.UNSAFE), audit.outcomes);
  }

  @Test
  void confirmationIsOneTimeBoundAndExpires() {
    MutableClock clock = new MutableClock(Instant.parse("2026-12-09T00:00:00Z"));
    RecordingDispatcher dispatcher = new RecordingDispatcher();
    ConsoleCommandService service =
        new ConsoleCommandService(
            CommandPolicy.of(
                Collections.singletonList("*"), null, Collections.singletonList("whitelist *")),
            new CommandRateLimiter(100, 10, clock),
            new CommandConfirmationStore(clock, new java.security.SecureRandom()),
            dispatcher,
            new RecordingAudit());

    CommandResult required = service.execute(USER_1, "whitelist add Steve", null);
    assertEquals(CommandOutcome.CONFIRMATION_REQUIRED, required.outcome());
    String token = required.confirmationToken();
    assertNotNull(token);

    assertEquals(
        CommandOutcome.EXECUTED, service.execute(USER_1, "whitelist add Steve", token).outcome());
    assertEquals(Collections.singletonList("whitelist add Steve"), dispatcher.commands);
    assertEquals(
        CommandOutcome.CONFIRMATION_INVALID,
        service.execute(USER_1, "whitelist add Steve", token).outcome());

    String bound = service.execute(USER_1, "whitelist add Steve", null).confirmationToken();
    assertEquals(
        CommandOutcome.CONFIRMATION_INVALID,
        service.execute(OTHER_USER, "whitelist add Steve", bound).outcome());
    assertEquals(
        CommandOutcome.EXECUTED, service.execute(USER_1, "whitelist add Steve", bound).outcome());

    String expiring = service.execute(USER_1, "whitelist add Steve", null).confirmationToken();
    clock.advance(CommandConfirmationStore.TTL_MILLIS + 1L);
    assertEquals(
        CommandOutcome.CONFIRMATION_INVALID,
        service.execute(USER_1, "whitelist add Steve", expiring).outcome());
  }

  @Test
  void rateLimitBoundsAttemptsPerIdentity() {
    MutableClock clock = new MutableClock(Instant.parse("2026-12-09T00:00:00Z"));
    ConsoleCommandService service =
        new ConsoleCommandService(
            CommandPolicy.of(Collections.singletonList("*"), null, null),
            new CommandRateLimiter(2, 10, clock),
            new CommandConfirmationStore(clock, new java.security.SecureRandom()),
            new RecordingDispatcher(),
            new RecordingAudit());

    assertEquals(CommandOutcome.EXECUTED, service.execute(USER_1, "say one", null).outcome());
    assertEquals(CommandOutcome.EXECUTED, service.execute(USER_1, "say two", null).outcome());
    assertEquals(
        CommandOutcome.RATE_LIMITED, service.execute(USER_1, "say three", null).outcome());
    assertEquals(CommandOutcome.EXECUTED, service.execute(USER_2, "say one", null).outcome());

    clock.advance(60_000L);
    assertEquals(CommandOutcome.EXECUTED, service.execute(USER_1, "say four", null).outcome());
  }

  @Test
  void dispatchResultsMapToClosedOutcomes() {
    RecordingDispatcher dispatcher = new RecordingDispatcher();
    ConsoleCommandService service =
        service(
            CommandPolicy.of(Collections.singletonList("*"), null, null),
            dispatcher,
            new RecordingAudit());

    dispatcher.results.add(ConsoleCommandService.CommandDispatch.NOT_FOUND);
    assertEquals(CommandOutcome.FAILED, service.execute(USER_1, "say one", null).outcome());
    dispatcher.results.add(ConsoleCommandService.CommandDispatch.REJECTED);
    assertEquals(CommandOutcome.FAILED, service.execute(USER_1, "say two", null).outcome());
    dispatcher.results.add(ConsoleCommandService.CommandDispatch.SCHEDULED);
    assertEquals(CommandOutcome.SCHEDULED, service.execute(USER_1, "say three", null).outcome());
    dispatcher.failure = true;
    assertEquals(CommandOutcome.FAILED, service.execute(USER_1, "say four", null).outcome());
  }

  @Test
  void everyAttemptIsAuditedAndDetailNeverRepeatsTheCommand() {
    RecordingAudit audit = new RecordingAudit();
    ConsoleCommandService service =
        service(
            CommandPolicy.of(Collections.singletonList("say *"), null, null),
            new RecordingDispatcher(),
            audit);

    CommandResult denied = service.execute(USER_1, "op Steve", null);
    CommandResult executed = service.execute(USER_1, "say secret-value", null);

    assertEquals(CommandOutcome.DENIED, denied.outcome());
    assertEquals(CommandOutcome.EXECUTED, executed.outcome());
    assertEquals(Arrays.asList(CommandOutcome.DENIED, CommandOutcome.EXECUTED), audit.outcomes);
    assertFalse(executed.detail().contains("secret-value"));
    assertNull(executed.confirmationToken());
  }

  @Test
  void confirmationStoreStaysBounded() {
    MutableClock clock = new MutableClock(Instant.parse("2026-12-09T00:00:00Z"));
    CommandConfirmationStore store =
        new CommandConfirmationStore(clock, new java.security.SecureRandom());
    String first = store.issue("user-1", "reload");
    for (int index = 0; index < CommandConfirmationStore.MAX_PENDING_PER_IDENTITY; index++) {
      store.issue("user-1", "reload");
    }
    assertTrue(store.size() <= CommandConfirmationStore.MAX_PENDING_PER_IDENTITY);
    assertEquals(CommandConfirmationStore.Status.UNKNOWN, store.consume(first, "user-1", "reload"));
    String expiring = store.issue("user-1", "reload");
    clock.advance(CommandConfirmationStore.TTL_MILLIS + 1L);
    assertEquals(
        CommandConfirmationStore.Status.EXPIRED, store.consume(expiring, "user-1", "reload"));
  }

  private static ConsoleCommandService service(
      CommandPolicy policy, RecordingDispatcher dispatcher, RecordingAudit audit) {
    return new ConsoleCommandService(
        policy,
        new CommandRateLimiter(100, 10, Clock.systemUTC()),
        new CommandConfirmationStore(),
        dispatcher,
        audit);
  }

  private static final class RecordingDispatcher
      implements ConsoleCommandService.CommandDispatcher {
    private final List<String> commands = new ArrayList<String>();
    private final Deque<ConsoleCommandService.CommandDispatch> results =
        new ArrayDeque<ConsoleCommandService.CommandDispatch>();
    private boolean failure;

    @Override
    public ConsoleCommandService.CommandDispatch dispatch(String command) {
      if (failure) {
        throw new IllegalStateException("dispatch failure");
      }
      commands.add(command);
      ConsoleCommandService.CommandDispatch result = results.poll();
      return result == null ? ConsoleCommandService.CommandDispatch.EXECUTED : result;
    }
  }

  private static final class RecordingAudit implements ConsoleCommandService.CommandAudit {
    private final List<CommandOutcome> outcomes = new ArrayList<CommandOutcome>();

    @Override
    public void record(Identity identity, String command, CommandOutcome outcome) {
      outcomes.add(outcome);
    }
  }

  private static final class MutableClock extends Clock {
    private Instant instant;

    private MutableClock(Instant instant) {
      this.instant = instant;
    }

    private void advance(long millis) {
      instant = instant.plusMillis(millis);
    }

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return instant;
    }
  }
}
