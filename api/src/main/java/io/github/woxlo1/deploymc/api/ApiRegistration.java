package io.github.woxlo1.deploymc.api;

/**
 * Idempotent handle for one extension registration made through {@link DeployMCService}.
 *
 * <p>The handle is owned by the consumer that registered the extension. Implementations are
 * thread-safe. {@link #close()} releases the registration immediately and is idempotent: a second
 * call does nothing. Closing a registration never throws.
 *
 * @since 1.0.0
 */
public interface ApiRegistration extends AutoCloseable {

  /** Maximum length of a registration id in characters. */
  int MAX_ID_LENGTH = 128;

  /**
   * Returns the registration id supplied by the consumer.
   *
   * @return the non-empty id, never {@code null}
   * @since 1.0.0
   */
  String id();

  /**
   * Returns whether this registration still delivers its extension.
   *
   * <p>A handle becomes inactive after {@link #close()} or after the service closes all remaining
   * registrations during shutdown.
   *
   * @return {@code true} while the registration is active
   * @since 1.0.0
   */
  boolean isActive();

  /**
   * Releases this registration. The call is idempotent and never throws.
   *
   * <p>After it returns, {@link #isActive()} reports {@code false} and the id may be registered
   * again.
   *
   * @since 1.0.0
   */
  @Override
  void close();
}
