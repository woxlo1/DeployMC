package io.github.woxlo1.deploymc.core.restart;

/** Sends localized, legacy-compatible player notifications. No hard-coded prose. */
public interface RestartNotifier {

  RestartNotifier NOOP =
      new RestartNotifier() {
        @Override
        public void notifyPlayers(String messageKey, int secondsRemaining) {}
      };

  void notifyPlayers(String messageKey, int secondsRemaining);
}
