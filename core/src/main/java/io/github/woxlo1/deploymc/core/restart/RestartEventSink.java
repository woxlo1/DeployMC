package io.github.woxlo1.deploymc.core.restart;

/**
 * Receives restart notifications for deployment events/WebSocket fan-out. No success is implied.
 */
public interface RestartEventSink {

  RestartEventSink NOOP =
      new RestartEventSink() {
        @Override
        public void publish(RestartEvent event) {}
      };

  void publish(RestartEvent event);
}
