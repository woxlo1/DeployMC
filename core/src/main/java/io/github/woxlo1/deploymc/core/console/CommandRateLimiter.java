package io.github.woxlo1.deploymc.core.console;

import java.time.Clock;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bounded per-identity fixed-window command budget. The default is ten commands per minute, and the
 * key map is capped so it cannot grow without bound.
 */
public final class CommandRateLimiter {

  public static final int DEFAULT_PER_MINUTE = 10;
  public static final int DEFAULT_MAX_KEYS = 1024;
  private static final long WINDOW_MILLIS = 60_000L;

  private final int perMinute;
  private final int maxKeys;
  private final Clock clock;
  private final Map<String, Window> windows = new LinkedHashMap<String, Window>();

  public CommandRateLimiter() {
    this(DEFAULT_PER_MINUTE, DEFAULT_MAX_KEYS, Clock.systemUTC());
  }

  public CommandRateLimiter(int perMinute, int maxKeys, Clock clock) {
    if (perMinute < 1 || maxKeys < 1 || clock == null) {
      throw new IllegalArgumentException("rate limiter");
    }
    this.perMinute = perMinute;
    this.maxKeys = maxKeys;
    this.clock = clock;
  }

  public synchronized boolean tryAcquire(String identityId) {
    if (identityId == null || identityId.isEmpty()) {
      return false;
    }
    long window = clock.millis() / WINDOW_MILLIS;
    Window current = windows.get(identityId);
    if (current == null || current.window != window) {
      current = new Window(window);
      windows.put(identityId, current);
    }
    if (current.count >= perMinute) {
      return false;
    }
    current.count++;
    evict();
    return true;
  }

  public synchronized int trackedIdentities() {
    return windows.size();
  }

  private void evict() {
    Iterator<Map.Entry<String, Window>> iterator = windows.entrySet().iterator();
    while (windows.size() > maxKeys && iterator.hasNext()) {
      iterator.next();
      iterator.remove();
    }
  }

  private static final class Window {
    private final long window;
    private int count;

    private Window(long window) {
      this.window = window;
    }
  }
}
