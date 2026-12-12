package io.github.woxlo1.deploymc.api;

import io.github.woxlo1.deploymc.api.event.ApiEvent;

/**
 * Receives one delivered event.
 *
 * <p>Callbacks run asynchronously on a bounded worker, never on the server main thread. A consumer
 * must return promptly, must not block on a network call or the deployment lock, and must tolerate
 * duplicate delivery after a restart (at-least-once). Exceptions are isolated and recorded; they
 * cannot block other subscriptions or the deployment path.
 *
 * @since 1.0.0
 */
@FunctionalInterface
public interface EventConsumer {

  /**
   * Handles one event.
   *
   * @param event the delivered event, never {@code null}
   * @since 1.0.0
   */
  void onEvent(ApiEvent event);
}
