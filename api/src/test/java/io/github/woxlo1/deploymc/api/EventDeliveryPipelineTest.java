package io.github.woxlo1.deploymc.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.api.event.ApiEvent;
import io.github.woxlo1.deploymc.api.event.DeploymentStateEvent;
import io.github.woxlo1.deploymc.api.event.ServerNoticeEvent;
import io.github.woxlo1.deploymc.api.internal.DeliveryOutcome;
import io.github.woxlo1.deploymc.api.internal.EventDeliveryPipeline;
import io.github.woxlo1.deploymc.api.internal.EventDeliveryReport;
import io.github.woxlo1.deploymc.api.internal.ExtensionRegistry;
import io.github.woxlo1.deploymc.api.internal.GapNotice;
import io.github.woxlo1.deploymc.api.internal.SubscriptionStats;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class EventDeliveryPipelineTest {

  private static final long ARRIVAL_TIMEOUT_MILLIS = 5000L;

  private ExtensionRegistry registry;
  private EventDeliveryPipeline pipeline;

  @AfterEach
  void tearDown() {
    if (pipeline != null) {
      pipeline.close();
      pipeline = null;
    }
    if (registry != null) {
      registry.close();
      registry = null;
    }
  }

  @Test
  void matchesFilterAndPreservesOrderAndSequence() throws Exception {
    start(256, 256L * 1024L, 1000L, 3);
    RecordingConsumer all = new RecordingConsumer();
    RecordingConsumer filtered = new RecordingConsumer();
    registry.subscribe("all", EventFilter.all(), all);
    registry.subscribe("filtered", EventFilter.ofTypes("deployment.state"), filtered);

    EventDeliveryReport first = pipeline.publish(stateEvent());
    EventDeliveryReport second = pipeline.publish(noticeEvent());

    assertEquals(2, first.deliveries().size());
    assertEquals(1L, first.deliveries().get(0).sequence());
    assertEquals(DeliveryOutcome.QUEUED, first.deliveries().get(0).outcome());
    assertEquals(DeliveryOutcome.QUEUED, first.deliveries().get(1).outcome());
    assertEquals(DeliveryOutcome.FILTERED, second.deliveries().get(1).outcome());
    assertEquals(0L, second.deliveries().get(1).sequence());
    assertEquals(1, second.filteredCount());

    all.awaitSize(2);
    filtered.awaitSize(1);
    awaitStats("all", stats -> stats.delivered() == 2);
    SubscriptionStats filteredStats = awaitStats("filtered", stats -> stats.delivered() == 1);
    assertEquals(1L, filteredStats.lastSequence());
    assertEquals(Arrays.asList("deployment.state", "server.notice"), types(all.events()));
    assertEquals(Collections.singletonList("deployment.state"), types(filtered.events()));
  }

  @Test
  void ignoresUnknownEventTypes() {
    start(256, 256L * 1024L, 1000L, 3);
    RecordingConsumer consumer = new RecordingConsumer();
    registry.subscribe("all", EventFilter.all(), consumer);

    EventDeliveryReport report =
        pipeline.publish(
            new ApiEvent() {
              @Override
              public String type() {
                return "custom.unknown";
              }

              @Override
              public long occurredAtEpochMillis() {
                return 1L;
              }
            });

    assertTrue(report.ignored());
    assertTrue(report.deliveries().isEmpty());
    assertFalse(pipeline.stats("all").isPresent());
    assertEquals(0, consumer.size());
  }

  @Test
  void countOverflowDropsOldestAndSignalsGap() throws Exception {
    start(1, 1024L * 1024L, 1000L, 3);
    final CountDownLatch started = new CountDownLatch(1);
    final CountDownLatch gate = new CountDownLatch(1);
    final AtomicBoolean first = new AtomicBoolean(true);
    final List<ApiEvent> received = Collections.synchronizedList(new ArrayList<ApiEvent>());
    registry.subscribe(
        "events",
        EventFilter.all(),
        event -> {
          if (first.compareAndSet(true, false)) {
            started.countDown();
            await(gate);
          }
          received.add(event);
        });

    pipeline.publish(stateEvent());
    assertTrue(started.await(ARRIVAL_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS));
    long second = pipeline.publish(stateEvent()).deliveries().get(0).sequence();
    long third = pipeline.publish(stateEvent()).deliveries().get(0).sequence();
    gate.countDown();

    SubscriptionStats stats =
        awaitStats("events", value -> value.gapNotices() == 1 && value.delivered() == 3);
    assertEquals(1L, stats.dropped());
    assertEquals(2L, second);
    assertEquals(3L, third);
    List<ApiEvent> events = copy(received);
    assertEquals(3, events.size());
    assertEquals("api.events-dropped", events.get(1).type());
    GapNotice gap = (GapNotice) events.get(1);
    assertEquals(1L, gap.droppedCount());
    assertEquals(2L, gap.firstDroppedSequence());
    assertEquals(2L, gap.lastDroppedSequence());
  }

  @Test
  void byteBoundDropsOldestQueuedEvent() throws Exception {
    start(100, 150L, 1000L, 3);
    final CountDownLatch started = new CountDownLatch(1);
    final CountDownLatch gate = new CountDownLatch(1);
    final AtomicBoolean first = new AtomicBoolean(true);
    registry.subscribe(
        "events",
        EventFilter.all(),
        event -> {
          if (first.compareAndSet(true, false)) {
            started.countDown();
            await(gate);
          }
        });

    pipeline.publish(stateEvent());
    assertTrue(started.await(ARRIVAL_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS));
    pipeline.publish(stateEvent());
    pipeline.publish(stateEvent());
    gate.countDown();

    SubscriptionStats stats =
        awaitStats(
            "events",
            value ->
                value.gapNotices() == 1
                    && value.dropped() == 1
                    && value.delivered() == 3
                    && value.queuedCount() == 0);
  }

  @Test
  void eventLargerThanByteBoundIsDroppedAndSignaled() throws Exception {
    start(100, 10L, 1000L, 3);
    RecordingConsumer consumer = new RecordingConsumer();
    registry.subscribe("events", EventFilter.all(), consumer);

    EventDeliveryReport report = pipeline.publish(stateEvent());

    assertEquals(1, report.deliveries().size());
    assertEquals(DeliveryOutcome.DROPPED_OVERFLOW, report.deliveries().get(0).outcome());
    assertEquals(1L, report.deliveries().get(0).sequence());
    consumer.awaitSize(1);
    assertTrue(consumer.events().get(0) instanceof GapNotice);
    SubscriptionStats stats = awaitStats("events", value -> value.gapNotices() == 1);
    assertEquals(1L, stats.dropped());
    assertEquals(1L, stats.delivered());
  }

  @Test
  void consumerExceptionIsContained() throws Exception {
    start(256, 256L * 1024L, 1000L, 3);
    RecordingConsumer ok = new RecordingConsumer();
    registry.subscribe(
        "boom",
        EventFilter.all(),
        event -> {
          throw new IllegalStateException("consumer detail");
        });
    registry.subscribe("ok", EventFilter.all(), ok);

    pipeline.publish(stateEvent());
    awaitStats("boom", stats -> stats.failed() == 1);
    ok.awaitSize(1);

    pipeline.publish(noticeEvent());
    awaitStats("boom", stats -> stats.failed() == 2);
    ok.awaitSize(2);
  }

  @Test
  void filterExceptionIsContainedAndReported() throws Exception {
    start(256, 256L * 1024L, 1000L, 3);
    RecordingConsumer ok = new RecordingConsumer();
    registry.subscribe(
        "bad-filter",
        event -> {
          throw new IllegalStateException("filter detail");
        },
        event -> {});
    registry.subscribe("ok", EventFilter.all(), ok);

    EventDeliveryReport report = pipeline.publish(stateEvent());

    assertEquals(DeliveryOutcome.FILTER_FAILED, report.deliveries().get(0).outcome());
    assertEquals(DeliveryOutcome.QUEUED, report.deliveries().get(1).outcome());
    ok.awaitSize(1);
  }

  @Test
  void unsubscribeStopsDeliveryAndCleansUp() throws Exception {
    start(256, 256L * 1024L, 1000L, 3);
    RecordingConsumer consumer = new RecordingConsumer();
    ApiRegistration handle = registry.subscribe("events", EventFilter.all(), consumer);

    pipeline.publish(stateEvent());
    consumer.awaitSize(1);
    awaitStats("events", stats -> stats.delivered() == 1);

    handle.close();

    assertFalse(pipeline.stats("events").isPresent());
    EventDeliveryReport report = pipeline.publish(stateEvent());
    assertTrue(report.deliveries().isEmpty());
    consumer.awaitSize(1);
  }

  @Test
  void publisherIsReentrantFromAConsumer() throws Exception {
    start(256, 256L * 1024L, 1000L, 3);
    final AtomicBoolean republished = new AtomicBoolean();
    RecordingConsumer second = new RecordingConsumer();
    registry.subscribe(
        "first",
        EventFilter.all(),
        event -> {
          if (republished.compareAndSet(false, true)) {
            pipeline.publish(noticeEvent());
          }
        });
    registry.subscribe("second", EventFilter.all(), second);

    pipeline.publish(stateEvent());

    second.awaitSize(2);
    awaitStats("first", stats -> stats.delivered() == 2);
    awaitStats("second", stats -> stats.delivered() == 2);
  }

  @Test
  void slowConsumerIsReportedAsTimeoutAndNeverSuccess() throws Exception {
    start(256, 256L * 1024L, 20L, 3);
    registry.subscribe(
        "slow",
        EventFilter.all(),
        event -> {
          sleep(80L);
        });

    pipeline.publish(stateEvent());

    SubscriptionStats stats = awaitStats("slow", value -> value.timedOut() == 1);
    assertEquals(0L, stats.delivered());
    assertFalse(DeliveryOutcome.TIMED_OUT.isSuccess());
    assertFalse(DeliveryOutcome.TIMED_OUT.isAccepted());
  }

  @Test
  void repeatedOverflowCancelsTheSubscription() throws Exception {
    start(1, 1024L * 1024L, 1000L, 1);
    final CountDownLatch started = new CountDownLatch(1);
    final CountDownLatch gate = new CountDownLatch(1);
    final AtomicBoolean first = new AtomicBoolean(true);
    final List<ApiEvent> received = Collections.synchronizedList(new ArrayList<ApiEvent>());
    ApiRegistration handle =
        registry.subscribe(
            "events",
            EventFilter.all(),
            event -> {
              if (first.compareAndSet(true, false)) {
                started.countDown();
                await(gate);
              }
              received.add(event);
            });

    pipeline.publish(stateEvent());
    assertTrue(started.await(ARRIVAL_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS));
    pipeline.publish(stateEvent());
    pipeline.publish(stateEvent());
    gate.countDown();

    long deadline = System.currentTimeMillis() + ARRIVAL_TIMEOUT_MILLIS;
    while (handle.isActive() && System.currentTimeMillis() < deadline) {
      Thread.sleep(5L);
    }

    assertFalse(handle.isActive());
    assertFalse(pipeline.stats("events").isPresent());
    assertEquals(2, copy(received).size());
    assertEquals("api.events-dropped", copy(received).get(1).type());
  }

  private void start(
      int maxQueueEvents, long maxQueueBytes, long timeoutMillis, int maxGapNotices) {
    registry = new ExtensionRegistry(TestSupport.serverInfo(), "1.0.0");
    pipeline =
        new EventDeliveryPipeline(
            registry, maxQueueEvents, maxQueueBytes, timeoutMillis, maxGapNotices);
  }

  private SubscriptionStats awaitStats(String id, Predicate<SubscriptionStats> condition)
      throws InterruptedException {
    long deadline = System.currentTimeMillis() + ARRIVAL_TIMEOUT_MILLIS;
    SubscriptionStats last = null;
    while (System.currentTimeMillis() < deadline) {
      Optional<SubscriptionStats> stats = pipeline.stats(id);
      if (stats.isPresent()) {
        last = stats.get();
        if (condition.test(last)) {
          return last;
        }
      }
      Thread.sleep(5L);
    }
    throw new AssertionError("stats for " + id + " did not match; last=" + last);
  }

  private static ApiEvent stateEvent() {
    return DeploymentStateEvent.of("deploy-1", "APPLYING", 1000L);
  }

  private static ApiEvent noticeEvent() {
    return ServerNoticeEvent.of("test.notice", "hello", 1000L);
  }

  private static List<String> types(List<ApiEvent> events) {
    List<String> types = new ArrayList<String>();
    for (ApiEvent event : events) {
      types.add(event.type());
    }
    return types;
  }

  private static List<ApiEvent> copy(List<ApiEvent> events) {
    synchronized (events) {
      return new ArrayList<ApiEvent>(events);
    }
  }

  private static void await(CountDownLatch latch) {
    try {
      latch.await(ARRIVAL_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
    }
  }

  private static void sleep(long millis) {
    try {
      Thread.sleep(millis);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
    }
  }

  private static final class RecordingConsumer implements EventConsumer {

    private final List<ApiEvent> events = Collections.synchronizedList(new ArrayList<ApiEvent>());

    @Override
    public void onEvent(ApiEvent event) {
      events.add(event);
    }

    List<ApiEvent> events() {
      return copy(events);
    }

    int size() {
      return events.size();
    }

    void awaitSize(int expected) throws InterruptedException {
      long deadline = System.currentTimeMillis() + ARRIVAL_TIMEOUT_MILLIS;
      while (events.size() < expected && System.currentTimeMillis() < deadline) {
        Thread.sleep(5L);
      }
      assertEquals(expected, events.size(), "recorded events");
    }
  }
}
