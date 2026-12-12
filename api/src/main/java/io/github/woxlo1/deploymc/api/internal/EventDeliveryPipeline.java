package io.github.woxlo1.deploymc.api.internal;

import io.github.woxlo1.deploymc.api.EventConsumer;
import io.github.woxlo1.deploymc.api.event.ApiEvent;
import io.github.woxlo1.deploymc.api.event.ApiEventType;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Bounded asynchronous delivery of {@link ApiEvent} values to registered subscriptions.
 *
 * <p>Each subscription gets one daemon worker and one bounded queue. The producer never blocks: an
 * event is either queued or dropped. On overflow the oldest queued events are dropped and one
 * {@link GapNotice} with the dropped count and sequence range is delivered before the next event.
 * Every filter-accepted event consumes a per-subscription sequence number, so dropped events leave
 * observable gaps. After {@code maxGapNotices} delivered notices the subscription is cancelled and
 * its registration is closed.
 *
 * <p>A throwing or slow consumer is contained: it can delay only its own subscription, never the
 * publisher or another subscription. A consumer that never returns cannot be stopped on Java 8; its
 * daemon worker stays blocked while the queue keeps dropping. Closing a registration discards its
 * queued events and stops its worker.
 *
 * <p>Queue bytes are estimated conservatively from the event type code, not serialized: {@code 64 +
 * 2 * type.length()} bytes per event. The estimate bounds memory without exposing payload
 * internals.
 *
 * <p>This type is an implementation detail and is excluded from the public API surface.
 */
public final class EventDeliveryPipeline implements AutoCloseable {

  /** Default maximum events per subscription queue. */
  public static final int DEFAULT_MAX_QUEUE_EVENTS = 256;

  /** Default maximum estimated bytes per subscription queue. */
  public static final long DEFAULT_MAX_QUEUE_BYTES = 256L * 1024L;

  /** Default number of gap notices before a subscription is cancelled. */
  public static final int DEFAULT_MAX_GAP_NOTICES = 3;

  /** Default delivery timeout in milliseconds. */
  public static final long DEFAULT_DELIVERY_TIMEOUT_MILLIS = 5000L;

  /** Hard maximum events per subscription queue. */
  public static final int MAX_QUEUE_EVENTS = 4096;

  /** Hard maximum estimated bytes per subscription queue. */
  public static final long MAX_QUEUE_BYTES = 16L * 1024L * 1024L;

  /** Hard maximum gap notices before cancellation. */
  public static final int MAX_GAP_NOTICES = 100;

  private static final long BASE_EVENT_BYTES = 64L;

  private final ExtensionRegistry registry;
  private final int maxQueueEvents;
  private final long maxQueueBytes;
  private final long deliveryTimeoutMillis;
  private final int maxGapNotices;

  private final Object lifecycleLock = new Object();
  private final Map<RegistrationHandle, SubscriptionState> states =
      new HashMap<RegistrationHandle, SubscriptionState>();
  private final ExtensionRegistry.RegistrationListener listener =
      new ExtensionRegistry.RegistrationListener() {
        @Override
        public void registrationClosed(RegistrationHandle handle) {
          onRegistrationClosed(handle);
        }
      };
  private boolean closed;

  /**
   * Creates a pipeline with the documented default bounds.
   *
   * @param registry source registry, not {@code null}
   */
  public EventDeliveryPipeline(ExtensionRegistry registry) {
    this(
        registry,
        DEFAULT_MAX_QUEUE_EVENTS,
        DEFAULT_MAX_QUEUE_BYTES,
        DEFAULT_DELIVERY_TIMEOUT_MILLIS,
        DEFAULT_MAX_GAP_NOTICES);
  }

  /**
   * Creates a pipeline with explicit bounds.
   *
   * @param registry source registry, not {@code null}
   * @param maxQueueEvents events per subscription queue, from 1 to {@link #MAX_QUEUE_EVENTS}
   * @param maxQueueBytes estimated bytes per subscription queue, from 1 to {@link #MAX_QUEUE_BYTES}
   * @param deliveryTimeoutMillis positive timeout used to classify a slow consumer, at most {@link
   *     CallbackInvoker#MAX_TIMEOUT_MILLIS}
   * @param maxGapNotices gap notices before cancellation, from 1 to {@link #MAX_GAP_NOTICES}
   * @throws NullPointerException if {@code registry} is {@code null}
   * @throws IllegalArgumentException if a bound is out of range
   */
  public EventDeliveryPipeline(
      ExtensionRegistry registry,
      int maxQueueEvents,
      long maxQueueBytes,
      long deliveryTimeoutMillis,
      int maxGapNotices) {
    this.registry = Objects.requireNonNull(registry, "registry");
    if (maxQueueEvents < 1 || maxQueueEvents > MAX_QUEUE_EVENTS) {
      throw new IllegalArgumentException(
          "maxQueueEvents must be between 1 and " + MAX_QUEUE_EVENTS);
    }
    if (maxQueueBytes < 1L || maxQueueBytes > MAX_QUEUE_BYTES) {
      throw new IllegalArgumentException("maxQueueBytes must be between 1 and " + MAX_QUEUE_BYTES);
    }
    if (deliveryTimeoutMillis <= 0L || deliveryTimeoutMillis > CallbackInvoker.MAX_TIMEOUT_MILLIS) {
      throw new IllegalArgumentException(
          "deliveryTimeoutMillis must be between 1 and " + CallbackInvoker.MAX_TIMEOUT_MILLIS);
    }
    if (maxGapNotices < 1 || maxGapNotices > MAX_GAP_NOTICES) {
      throw new IllegalArgumentException("maxGapNotices must be between 1 and " + MAX_GAP_NOTICES);
    }
    this.maxQueueEvents = maxQueueEvents;
    this.maxQueueBytes = maxQueueBytes;
    this.deliveryTimeoutMillis = deliveryTimeoutMillis;
    this.maxGapNotices = maxGapNotices;
    registry.addRegistrationListener(listener);
  }

  /**
   * Publishes one event to the subscriptions whose filter accepts it.
   *
   * <p>Never blocks on a consumer and never throws because of a consumer or filter failure. An
   * event whose type is not in the closed registry is ignored.
   *
   * @param event event, not {@code null}
   * @return the enqueue report, never {@code null}
   * @throws NullPointerException if {@code event} is {@code null}
   */
  public EventDeliveryReport publish(ApiEvent event) {
    Objects.requireNonNull(event, "event");
    String type;
    try {
      type = event.type();
    } catch (RuntimeException failure) {
      return EventDeliveryReport.ignoredEvent();
    }
    if (type == null || !ApiEventType.fromCode(type).isPresent()) {
      return EventDeliveryReport.ignoredEvent();
    }

    List<ExtensionRegistry.RegisteredExtension> subscriptions =
        registry.snapshot(ExtensionRegistry.Kind.SUBSCRIPTION);
    List<SubscriptionDelivery> deliveries =
        new ArrayList<SubscriptionDelivery>(subscriptions.size());
    for (ExtensionRegistry.RegisteredExtension registration : subscriptions) {
      ExtensionRegistry.Subscription subscription =
          (ExtensionRegistry.Subscription) registration.extension();
      boolean accepted;
      try {
        accepted = subscription.filter().accepts(event);
      } catch (RuntimeException failure) {
        deliveries.add(
            new SubscriptionDelivery(registration.id(), 0L, DeliveryOutcome.FILTER_FAILED));
        continue;
      }
      if (!accepted) {
        deliveries.add(new SubscriptionDelivery(registration.id(), 0L, DeliveryOutcome.FILTERED));
        continue;
      }
      SubscriptionState state = stateFor(registration);
      if (state == null) {
        deliveries.add(new SubscriptionDelivery(registration.id(), 0L, DeliveryOutcome.INACTIVE));
        continue;
      }
      Enqueue enqueue = state.enqueue(event, BASE_EVENT_BYTES + 2L * type.length());
      deliveries.add(
          new SubscriptionDelivery(registration.id(), enqueue.sequence, enqueue.outcome));
    }
    return new EventDeliveryReport(deliveries, false);
  }

  /**
   * Returns a counter snapshot for one subscription.
   *
   * @param subscriptionId registration id, not {@code null}
   * @return the snapshot, or empty when the subscription is closed or was never active
   * @throws NullPointerException if {@code subscriptionId} is {@code null}
   */
  public Optional<SubscriptionStats> stats(String subscriptionId) {
    Objects.requireNonNull(subscriptionId, "subscriptionId");
    synchronized (lifecycleLock) {
      for (SubscriptionState state : states.values()) {
        if (state.id.equals(subscriptionId)) {
          return Optional.of(state.snapshot());
        }
      }
    }
    return Optional.empty();
  }

  /**
   * Stops every worker and discards queued events.
   *
   * <p>Idempotent. It does not unregister the consumers' registrations; the registry owner closes
   * them separately.
   */
  @Override
  public void close() {
    List<SubscriptionState> toClose;
    synchronized (lifecycleLock) {
      if (closed) {
        return;
      }
      closed = true;
      registry.removeRegistrationListener(listener);
      toClose = new ArrayList<SubscriptionState>(states.values());
      states.clear();
    }
    for (SubscriptionState state : toClose) {
      state.close();
    }
  }

  private SubscriptionState stateFor(ExtensionRegistry.RegisteredExtension registration) {
    RegistrationHandle handle = registration.handle();
    synchronized (lifecycleLock) {
      SubscriptionState existing = states.get(handle);
      if (existing != null) {
        return existing;
      }
      if (closed || !handle.isActive()) {
        return null;
      }
      ExtensionRegistry.Subscription subscription =
          (ExtensionRegistry.Subscription) registration.extension();
      SubscriptionState state =
          new SubscriptionState(registration.id(), subscription.consumer(), handle);
      states.put(handle, state);
      state.start();
      return state;
    }
  }

  private void onRegistrationClosed(RegistrationHandle handle) {
    SubscriptionState state;
    synchronized (lifecycleLock) {
      state = states.remove(handle);
    }
    if (state != null) {
      state.close();
    }
  }

  private static String threadName(String id) {
    StringBuilder safe = new StringBuilder("deploymc-api-events-");
    for (int index = 0; index < id.length() && safe.length() < 64; index++) {
      char character = id.charAt(index);
      boolean allowed =
          (character >= 'a' && character <= 'z')
              || (character >= 'A' && character <= 'Z')
              || (character >= '0' && character <= '9')
              || character == '-'
              || character == '_'
              || character == '.';
      safe.append(allowed ? character : '_');
    }
    return safe.toString();
  }

  private static final class QueuedEvent {

    private final ApiEvent event;
    private final long sequence;
    private final long bytes;

    QueuedEvent(ApiEvent event, long sequence, long bytes) {
      this.event = event;
      this.sequence = sequence;
      this.bytes = bytes;
    }
  }

  private static final class Enqueue {

    private final DeliveryOutcome outcome;
    private final long sequence;

    Enqueue(DeliveryOutcome outcome, long sequence) {
      this.outcome = outcome;
      this.sequence = sequence;
    }
  }

  private final class SubscriptionState {

    private final String id;
    private final EventConsumer consumer;
    private final RegistrationHandle handle;
    private final Object lock = new Object();
    private final ArrayDeque<QueuedEvent> queue = new ArrayDeque<QueuedEvent>();

    private long queuedBytes;
    private long nextSequence = 1L;
    private long delivered;
    private long failed;
    private long timedOut;
    private long dropped;
    private long gapNotices;
    private long droppedSinceNotice;
    private long firstDroppedSequence;
    private long lastDroppedSequence;
    private boolean gapPending;
    private boolean active = true;
    private boolean cancelled;
    private Thread worker;

    SubscriptionState(String id, EventConsumer consumer, RegistrationHandle handle) {
      this.id = id;
      this.consumer = consumer;
      this.handle = handle;
    }

    void start() {
      synchronized (lock) {
        if (!active || worker != null) {
          return;
        }
        Thread thread =
            new Thread(
                new Runnable() {
                  @Override
                  public void run() {
                    SubscriptionState.this.run();
                  }
                },
                threadName(id));
        thread.setDaemon(true);
        worker = thread;
        thread.start();
      }
    }

    Enqueue enqueue(ApiEvent event, long bytes) {
      synchronized (lock) {
        if (!active) {
          return new Enqueue(DeliveryOutcome.INACTIVE, 0L);
        }
        long sequence = nextSequence++;
        boolean overflow = false;
        while (!queue.isEmpty()
            && (queue.size() >= maxQueueEvents || queuedBytes + bytes > maxQueueBytes)) {
          QueuedEvent oldest = queue.removeFirst();
          queuedBytes -= oldest.bytes;
          recordDrop(oldest.sequence);
          overflow = true;
        }
        if (bytes > maxQueueBytes) {
          recordDrop(sequence);
          gapPending = true;
          lock.notifyAll();
          return new Enqueue(DeliveryOutcome.DROPPED_OVERFLOW, sequence);
        }
        if (overflow) {
          gapPending = true;
        }
        queue.addLast(new QueuedEvent(event, sequence, bytes));
        queuedBytes += bytes;
        lock.notifyAll();
        return new Enqueue(DeliveryOutcome.QUEUED, sequence);
      }
    }

    private void recordDrop(long sequence) {
      dropped++;
      droppedSinceNotice++;
      if (firstDroppedSequence == 0L) {
        firstDroppedSequence = sequence;
      }
      lastDroppedSequence = sequence;
    }

    void close() {
      Thread toInterrupt;
      synchronized (lock) {
        active = false;
        queue.clear();
        queuedBytes = 0L;
        gapPending = false;
        lock.notifyAll();
        toInterrupt = worker;
      }
      if (toInterrupt != null && toInterrupt != Thread.currentThread()) {
        toInterrupt.interrupt();
      }
    }

    SubscriptionStats snapshot() {
      synchronized (lock) {
        return new SubscriptionStats(
            id,
            active,
            cancelled,
            queue.size(),
            queuedBytes,
            nextSequence - 1L,
            delivered,
            failed,
            timedOut,
            dropped,
            gapNotices);
      }
    }

    private void run() {
      while (true) {
        GapNotice notice = null;
        QueuedEvent item = null;
        synchronized (lock) {
          while (active && queue.isEmpty() && !gapPending) {
            try {
              lock.wait();
            } catch (InterruptedException interrupted) {
              // close() and cancellation set active to false; the loop rechecks.
            }
          }
          if (!active) {
            return;
          }
          if (gapPending) {
            notice =
                new GapNotice(
                    System.currentTimeMillis(),
                    droppedSinceNotice,
                    firstDroppedSequence,
                    lastDroppedSequence);
            droppedSinceNotice = 0L;
            firstDroppedSequence = 0L;
            lastDroppedSequence = 0L;
            gapPending = false;
          } else {
            item = queue.removeFirst();
            queuedBytes -= item.bytes;
          }
        }
        if (notice != null) {
          if (!deliver(notice)) {
            return;
          }
        } else if (!deliver(item.event)) {
          return;
        }
      }
    }

    private boolean deliver(ApiEvent event) {
      long started = System.nanoTime();
      DeliveryOutcome outcome;
      try {
        consumer.onEvent(event);
        long elapsedMillis = (System.nanoTime() - started) / 1000000L;
        outcome =
            elapsedMillis > deliveryTimeoutMillis
                ? DeliveryOutcome.TIMED_OUT
                : DeliveryOutcome.DELIVERED;
      } catch (Throwable failure) {
        outcome = DeliveryOutcome.FAILED;
      }

      boolean cancel = false;
      synchronized (lock) {
        if (outcome == DeliveryOutcome.DELIVERED) {
          delivered++;
        } else if (outcome == DeliveryOutcome.TIMED_OUT) {
          timedOut++;
        } else {
          failed++;
        }
        if (event instanceof GapNotice) {
          gapNotices++;
          if (gapNotices >= maxGapNotices) {
            cancelled = true;
            active = false;
            queue.clear();
            queuedBytes = 0L;
            gapPending = false;
            lock.notifyAll();
            cancel = true;
          }
        }
      }
      if (cancel) {
        handle.close();
        return false;
      }
      return true;
    }
  }
}
