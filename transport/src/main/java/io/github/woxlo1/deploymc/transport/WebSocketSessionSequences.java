package io.github.woxlo1.deploymc.transport;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Per-connection event envelope sequence shared by every channel publisher on the same WebSocket
 * session. Each accepted send consumes one number, starting at zero. Publishers retain the sequence
 * when they subscribe and release it when they unsubscribe, so it survives while any channel still
 * uses it and is removed when the connection has no subscribers left.
 */
public final class WebSocketSessionSequences {

  private final ConcurrentMap<String, Counter> counters = new ConcurrentHashMap<String, Counter>();

  public int next(String sessionId) {
    return counter(sessionId).next();
  }

  public void retain(String sessionId) {
    counter(sessionId).retain();
  }

  public void release(String sessionId) {
    if (sessionId == null) {
      return;
    }
    Counter counter = counters.get(sessionId);
    if (counter != null && counter.release()) {
      counters.remove(sessionId, counter);
    }
  }

  private Counter counter(String sessionId) {
    if (sessionId == null || sessionId.isEmpty()) {
      throw new IllegalArgumentException("sessionId");
    }
    Counter counter = counters.get(sessionId);
    if (counter == null) {
      Counter created = new Counter();
      counter = counters.putIfAbsent(sessionId, created);
      if (counter == null) {
        counter = created;
      }
    }
    return counter;
  }

  private static final class Counter {
    private final java.util.concurrent.atomic.AtomicInteger sequence =
        new java.util.concurrent.atomic.AtomicInteger();
    private int references;

    private int next() {
      return sequence.getAndIncrement();
    }

    private synchronized void retain() {
      references++;
    }

    /** Returns true when the last reference is gone. */
    private synchronized boolean release() {
      references--;
      return references <= 0;
    }
  }
}
