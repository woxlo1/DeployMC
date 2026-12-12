package io.github.woxlo1.deploymc.api.internal;

/**
 * Immutable counter snapshot of one active event subscription.
 *
 * <p>This type is an implementation detail and is excluded from the public API surface.
 */
public final class SubscriptionStats {

  private final String id;
  private final boolean active;
  private final boolean cancelled;
  private final int queuedCount;
  private final long queuedBytes;
  private final long lastSequence;
  private final long delivered;
  private final long failed;
  private final long timedOut;
  private final long dropped;
  private final long gapNotices;

  SubscriptionStats(
      String id,
      boolean active,
      boolean cancelled,
      int queuedCount,
      long queuedBytes,
      long lastSequence,
      long delivered,
      long failed,
      long timedOut,
      long dropped,
      long gapNotices) {
    this.id = id;
    this.active = active;
    this.cancelled = cancelled;
    this.queuedCount = queuedCount;
    this.queuedBytes = queuedBytes;
    this.lastSequence = lastSequence;
    this.delivered = delivered;
    this.failed = failed;
    this.timedOut = timedOut;
    this.dropped = dropped;
    this.gapNotices = gapNotices;
  }

  /**
   * Returns the subscription id.
   *
   * @return the id, never {@code null}
   */
  public String id() {
    return id;
  }

  /**
   * Returns whether the subscription still accepts events.
   *
   * @return {@code true} while active
   */
  public boolean active() {
    return active;
  }

  /**
   * Returns whether the subscription was cancelled after repeated overflow.
   *
   * @return {@code true} when cancelled
   */
  public boolean cancelled() {
    return cancelled;
  }

  /**
   * Returns the number of events waiting in the queue.
   *
   * @return the queued count
   */
  public int queuedCount() {
    return queuedCount;
  }

  /**
   * Returns the estimated bytes waiting in the queue.
   *
   * @return the queued byte estimate
   */
  public long queuedBytes() {
    return queuedBytes;
  }

  /**
   * Returns the highest sequence assigned so far.
   *
   * @return the last assigned sequence, or {@code 0} before the first accepted event
   */
  public long lastSequence() {
    return lastSequence;
  }

  /**
   * Returns how many events the consumer delivered within the timeout.
   *
   * @return the delivered count
   */
  public long delivered() {
    return delivered;
  }

  /**
   * Returns how many consumer calls threw.
   *
   * @return the failed count
   */
  public long failed() {
    return failed;
  }

  /**
   * Returns how many consumer calls returned after the timeout.
   *
   * @return the timed-out count
   */
  public long timedOut() {
    return timedOut;
  }

  /**
   * Returns how many queued or newly accepted events were dropped on overflow.
   *
   * @return the dropped count
   */
  public long dropped() {
    return dropped;
  }

  /**
   * Returns how many gap notices were delivered.
   *
   * @return the gap notice count
   */
  public long gapNotices() {
    return gapNotices;
  }

  @Override
  public String toString() {
    return "SubscriptionStats{id='"
        + id
        + "', active="
        + active
        + ", cancelled="
        + cancelled
        + ", queuedCount="
        + queuedCount
        + ", queuedBytes="
        + queuedBytes
        + ", lastSequence="
        + lastSequence
        + ", delivered="
        + delivered
        + ", failed="
        + failed
        + ", timedOut="
        + timedOut
        + ", dropped="
        + dropped
        + ", gapNotices="
        + gapNotices
        + '}';
  }
}
