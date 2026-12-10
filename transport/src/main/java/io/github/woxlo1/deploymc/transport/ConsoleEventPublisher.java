package io.github.woxlo1.deploymc.transport;

import io.github.woxlo1.deploymc.core.console.FilterEvent;
import io.github.woxlo1.deploymc.core.console.CommandResult;
import io.github.woxlo1.deploymc.core.console.LogFilter;
import io.github.woxlo1.deploymc.core.console.LogQuery;
import io.github.woxlo1.deploymc.core.console.LogQueryResult;
import io.github.woxlo1.deploymc.core.console.LogRingBuffer;
import io.github.woxlo1.deploymc.core.log.CapturedLogRecord;
import io.github.woxlo1.deploymc.core.log.LogSink;
import io.github.woxlo1.deploymc.core.rbac.RbacEvaluator;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Bounded in-memory console channel publisher. It is the log sink: every captured record enters the
 * ring buffer, then matching subscriptions receive a bounded {@code console.line}. A new
 * subscription is backfilled from the buffer before live delivery. Failed sends are dropped, never
 * converted to success.
 */
public final class ConsoleEventPublisher implements LogSink {

  public static final String PERMISSION_CONSOLE_READ = "console.read";
  public static final int MAX_SUBSCRIPTIONS = 1000;
  public static final int DEFAULT_BACKFILL_LIMIT = 500;

  private final RbacEvaluator rbac;
  private final LogRingBuffer buffer;
  private final WebSocketSessionSequences sequences;
  private final Clock clock;
  private final AtomicLong messageCounter = new AtomicLong(0L);
  private final Map<String, Subscription> subscriptions = new LinkedHashMap<String, Subscription>();

  public ConsoleEventPublisher(
      RbacEvaluator rbac, LogRingBuffer buffer, WebSocketSessionSequences sequences) {
    this(rbac, buffer, sequences, Clock.systemUTC());
  }

  ConsoleEventPublisher(
      RbacEvaluator rbac, LogRingBuffer buffer, WebSocketSessionSequences sequences, Clock clock) {
    this.rbac = Objects.requireNonNull(rbac, "rbac");
    this.buffer = Objects.requireNonNull(buffer, "buffer");
    this.sequences = Objects.requireNonNull(sequences, "sequences");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  /** Buffers the record and fans it out to matching subscriptions. */
  @Override
  public void accept(CapturedLogRecord record) {
    if (record == null) {
      return;
    }
    buffer.add(record);
    publish(record);
  }

  /** Subscribes a session with an optional filter and backfills from the ring buffer. */
  public synchronized boolean subscribe(WebSocketSession session, LogFilter filter) {
    Objects.requireNonNull(session, "session");
    if (session.context() == null || session.context().identity() == null) {
      return false;
    }
    if (!rbac.authorize(session.context().identity(), PERMISSION_CONSOLE_READ, null).allowed()) {
      return false;
    }
    Subscription existing = subscriptions.get(session.id());
    if (existing != null) {
      existing.filter = filter;
      return true;
    }
    if (subscriptions.size() >= MAX_SUBSCRIPTIONS) {
      return false;
    }
    LogQuery query =
        LogQuery.builder()
            .filter(filter)
            .now(clock.instant())
            .limit(DEFAULT_BACKFILL_LIMIT)
            .build();
    LogQueryResult backfill = buffer.query(query);
    for (CapturedLogRecord record : backfill.records()) {
      send(session, ConsoleEvent.line(record));
    }
    if (backfill.droppedBeforeOldest() > 0L) {
      send(session, ConsoleEvent.gap(cap(backfill.droppedBeforeOldest()), null));
    }
    subscriptions.put(session.id(), new Subscription(session, filter));
    sequences.retain(session.id());
    return true;
  }

  public synchronized void unsubscribe(WebSocketSession session) {
    if (session != null && subscriptions.remove(session.id()) != null) {
      sequences.release(session.id());
    }
  }

  /** Returns the number of accepted sends; failed sends are dropped. */
  public synchronized int publish(CapturedLogRecord record) {
    if (record == null) {
      return 0;
    }
    int accepted = 0;
    List<Subscription> snapshot = new ArrayList<Subscription>(subscriptions.values());
    for (Subscription subscription : snapshot) {
      WebSocketSession session = subscription.session;
      if (session.context() == null || session.context().identity() == null) {
        continue;
      }
      if (subscription.filter != null
          && !subscription.filter.matches(FilterEvent.from(record), clock.instant())) {
        continue;
      }
      if (!rbac.authorize(session.context().identity(), PERMISSION_CONSOLE_READ, null).allowed()) {
        continue;
      }
      if (send(session, ConsoleEvent.line(record))) {
        accepted++;
      }
    }
    return accepted;
  }

  /** Answers a client ping on a subscribed session; unsubscribed sessions get no pong. */
  public synchronized boolean pong(WebSocketSession session) {
    if (session == null || !subscriptions.containsKey(session.id())) {
      return false;
    }
    return send(session, ConsoleEvent.pong());
  }

  /** Sends one command result to the requesting session; false when the send failed. */
  public synchronized boolean sendCommandResult(
      WebSocketSession session, String requestId, CommandResult result) {
    if (session == null || requestId == null || result == null) {
      return false;
    }
    return send(session, ConsoleEvent.commandResult(requestId, result));
  }

  private boolean send(WebSocketSession session, ConsoleEvent event) {
    String messageId =
        String.format(Locale.ROOT, "evt-%08d", Long.valueOf(messageCounter.incrementAndGet()));
    return session.sendText(
        event.toEnvelopeJson(
            messageId, sequences.next(session.id()), Instant.ofEpochMilli(clock.millis())));
  }

  private static int cap(long value) {
    return value > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) value;
  }

  private static final class Subscription {
    private final WebSocketSession session;
    private LogFilter filter;

    private Subscription(WebSocketSession session, LogFilter filter) {
      this.session = session;
      this.filter = filter;
    }
  }
}
