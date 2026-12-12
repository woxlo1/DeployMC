package io.github.woxlo1.deploymc.api.internal;

import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Runs one untrusted callback with a bounded wait.
 *
 * <p>This class is an implementation detail. A callback runs on a fresh daemon thread so that a
 * callback that never returns cannot block the caller or the next callback in a pipeline. Java 8
 * cannot forcibly stop a thread: on timeout the thread is interrupted and abandoned, and a callback
 * that ignores interrupts may keep running as a daemon until it returns. The number of abandoned
 * threads is bounded by the number of callbacks in one pipeline run.
 */
final class CallbackInvoker {

  /** Default per-callback timeout in milliseconds. */
  static final long DEFAULT_TIMEOUT_MILLIS = 5000L;

  /** Maximum accepted per-callback timeout in milliseconds. */
  static final long MAX_TIMEOUT_MILLIS = 60000L;

  /** Closed result of one bounded invocation. */
  enum Status {
    COMPLETED,
    THREW,
    TIMED_OUT;

    /**
     * Returns whether the callback returned a value.
     *
     * @return {@code true} only for {@link #COMPLETED}
     */
    boolean isSuccess() {
      return this == COMPLETED;
    }
  }

  /** Immutable invocation result. */
  static final class Invocation<T> {

    private final Status status;
    private final T value;
    private final Throwable failure;

    private Invocation(Status status, T value, Throwable failure) {
      this.status = status;
      this.value = value;
      this.failure = failure;
    }

    static <T> Invocation<T> completed(T value) {
      return new Invocation<T>(Status.COMPLETED, value, null);
    }

    static <T> Invocation<T> threw(Throwable failure) {
      return new Invocation<T>(Status.THREW, null, failure);
    }

    static <T> Invocation<T> timedOut(Throwable failure) {
      return new Invocation<T>(Status.TIMED_OUT, null, failure);
    }

    /**
     * Returns the closed status.
     *
     * @return the status, never {@code null}
     */
    Status status() {
      return status;
    }

    /**
     * Returns the callback value.
     *
     * @return the value, or {@code null} unless the status is {@link Status#COMPLETED}
     */
    T value() {
      return value;
    }

    /**
     * Returns the captured failure.
     *
     * @return the throwable, or {@code null} when the callback completed
     */
    Throwable failure() {
      return failure;
    }
  }

  private CallbackInvoker() {}

  /**
   * Invokes a callback with a bounded wait.
   *
   * @param id registration id used only for the daemon thread name
   * @param callback callback, not {@code null}
   * @param timeoutMillis positive timeout, at most {@link #MAX_TIMEOUT_MILLIS}
   * @param <T> callback return type
   * @return the immutable invocation result, never {@code null}
   * @throws NullPointerException if {@code callback} is {@code null}
   * @throws IllegalArgumentException if the timeout is out of range
   */
  static <T> Invocation<T> invoke(String id, Callable<T> callback, long timeoutMillis) {
    Objects.requireNonNull(callback, "callback");
    if (timeoutMillis <= 0L || timeoutMillis > MAX_TIMEOUT_MILLIS) {
      throw new IllegalArgumentException(
          "timeoutMillis must be between 1 and " + MAX_TIMEOUT_MILLIS);
    }
    FutureTask<T> task = new FutureTask<T>(callback);
    Thread worker = new Thread(task, threadName(id));
    worker.setDaemon(true);
    worker.start();
    try {
      return Invocation.completed(task.get(timeoutMillis, TimeUnit.MILLISECONDS));
    } catch (TimeoutException timeout) {
      task.cancel(true);
      return Invocation.timedOut(timeout);
    } catch (ExecutionException failure) {
      Throwable cause = failure.getCause() == null ? failure : failure.getCause();
      if (cause instanceof VirtualMachineError) {
        throw (VirtualMachineError) cause;
      }
      if (cause instanceof ThreadDeath) {
        throw (ThreadDeath) cause;
      }
      return Invocation.threw(cause);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      task.cancel(true);
      return Invocation.timedOut(interrupted);
    }
  }

  private static String threadName(String id) {
    StringBuilder safe = new StringBuilder("deploymc-api-callback-");
    if (id != null) {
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
    }
    return safe.toString();
  }
}
