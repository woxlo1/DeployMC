package io.github.woxlo1.deploymc.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.console.LogRingBuffer;
import io.github.woxlo1.deploymc.core.log.CapturedLogRecord;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * WP-6.6 slow-client smoke test: a producer must never block on a client whose outbound queue is
 * full, and the shared buffer stays bounded. The elapsed bound is a smoke bound, not a benchmark.
 */
class ConsoleChannelLoadTest {

  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-10T00:00:00Z"), ZoneOffset.UTC);
  private static final int CLIENTS = 200;
  private static final int RECORDS = 20_000;
  private static final long SMOKE_BOUND_MILLIS = 120_000L;

  @Test
  void slowClientsNeverBlockTheProducer() {
    LogRingBuffer buffer = new LogRingBuffer();
    ConsoleEventPublisher publisher =
        new ConsoleEventPublisher(
            RbacTestSupport.permitAll(), buffer, new WebSocketSessionSequences(), CLOCK);
    List<SlowSession> clients = new ArrayList<SlowSession>();
    for (int index = 0; index < CLIENTS; index++) {
      SlowSession client = new SlowSession("ws-slow-" + index);
      assertTrue(publisher.subscribe(client, null));
      clients.add(client);
    }

    long started = System.nanoTime();
    for (int index = 0; index < RECORDS; index++) {
      publisher.accept(
          CapturedLogRecord.of(
              index,
              "INFO",
              "load.logger",
              "Server thread",
              "line " + index,
              "",
              Collections.emptyList()));
    }
    long elapsedMillis = (System.nanoTime() - started) / 1_000_000L;

    assertEquals(LogRingBuffer.DEFAULT_MAX_RECORDS, buffer.size());
    assertTrue(buffer.bytes() <= LogRingBuffer.DEFAULT_MAX_BYTES);
    assertEquals((long) RECORDS - LogRingBuffer.DEFAULT_MAX_RECORDS, buffer.dropped());
    assertTrue(
        elapsedMillis < SMOKE_BOUND_MILLIS,
        "flood took " + elapsedMillis + " ms (smoke bound " + SMOKE_BOUND_MILLIS + " ms)");
    for (SlowSession client : clients) {
      assertTrue(client.attempts > 0);
    }
  }

  /** A client whose bounded queue is always full; it can never slow the producer down. */
  private static final class SlowSession implements WebSocketSession {

    private final String id;
    private int attempts;

    private SlowSession(String id) {
      this.id = id;
    }

    @Override
    public String id() {
      return id;
    }

    @Override
    public String remoteAddress() {
      return "127.0.0.1";
    }

    @Override
    public io.github.woxlo1.deploymc.core.auth.AuthContext context() {
      return io.github.woxlo1.deploymc.core.auth.AuthContext.authenticated(
          "req_load_01",
          new io.github.woxlo1.deploymc.core.auth.Identity(
              "load-owner", "Owner", "session", false, Collections.<String>emptyList()));
    }

    @Override
    public boolean sendText(String text) {
      attempts++;
      return false;
    }

    @Override
    public void close() {}
  }
}
