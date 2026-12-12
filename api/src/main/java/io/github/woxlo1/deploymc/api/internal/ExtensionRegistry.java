package io.github.woxlo1.deploymc.api.internal;

import io.github.woxlo1.deploymc.api.ApiRegistration;
import io.github.woxlo1.deploymc.api.DeployMCService;
import io.github.woxlo1.deploymc.api.EventConsumer;
import io.github.woxlo1.deploymc.api.EventFilter;
import io.github.woxlo1.deploymc.api.PostDeploymentHook;
import io.github.woxlo1.deploymc.api.PreDeploymentValidator;
import io.github.woxlo1.deploymc.api.ServerInfo;
import io.github.woxlo1.deploymc.api.schema.ConfigSchema;
import io.github.woxlo1.deploymc.api.schema.SchemaNode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Bounded, thread-safe extension registry used by the platform host.
 *
 * <p>This class is an implementation detail. It is excluded from Javadoc and from the
 * binary-compatibility gate. It stores registrations and hands immutable snapshots to the callback
 * and event delivery pipelines; it never runs consumer code itself.
 */
public final class ExtensionRegistry implements DeployMCService {

  /** Maximum number of registered pre-deployment validators. */
  public static final int MAX_VALIDATORS = 64;

  /** Maximum number of registered post-deployment hooks. */
  public static final int MAX_HOOKS = 64;

  /** Maximum number of registered configuration schemas. */
  public static final int MAX_SCHEMAS = 32;

  /** Maximum number of registered event subscriptions. */
  public static final int MAX_SUBSCRIPTIONS = 256;

  enum Kind {
    VALIDATOR(MAX_VALIDATORS),
    HOOK(MAX_HOOKS),
    SCHEMA(MAX_SCHEMAS),
    SUBSCRIPTION(MAX_SUBSCRIPTIONS);

    private final int maximum;

    Kind(int maximum) {
      this.maximum = maximum;
    }

    int maximum() {
      return maximum;
    }
  }

  /** Notified after a registration is released or invalidated by service shutdown. */
  interface RegistrationListener {

    /**
     * Handles one closed registration.
     *
     * @param handle the registration that is no longer active
     */
    void registrationClosed(RegistrationHandle handle);
  }

  /** Immutable snapshot entry of one active registration. */
  static final class RegisteredExtension {

    private final String id;
    private final Object extension;
    private final RegistrationHandle handle;

    RegisteredExtension(String id, Object extension, RegistrationHandle handle) {
      this.id = id;
      this.extension = extension;
      this.handle = handle;
    }

    String id() {
      return id;
    }

    Object extension() {
      return extension;
    }

    RegistrationHandle handle() {
      return handle;
    }
  }

  private final ServerInfo serverInfo;
  private final String javaApiVersion;
  private final Object lock = new Object();
  private final Map<Kind, LinkedHashMap<String, RegistrationHandle>> registrations =
      new EnumMap<Kind, LinkedHashMap<String, RegistrationHandle>>(Kind.class);
  private final CopyOnWriteArrayList<RegistrationListener> listeners =
      new CopyOnWriteArrayList<RegistrationListener>();
  private boolean closed;

  /**
   * Creates the registry.
   *
   * @param serverInfo immutable server information
   * @param javaApiVersion non-empty Java API version
   */
  public ExtensionRegistry(ServerInfo serverInfo, String javaApiVersion) {
    this.serverInfo = Objects.requireNonNull(serverInfo, "serverInfo");
    this.javaApiVersion = Checks.requireText(javaApiVersion, "javaApiVersion", 64);
    for (Kind kind : Kind.values()) {
      registrations.put(kind, new LinkedHashMap<String, RegistrationHandle>());
    }
  }

  @Override
  public ServerInfo serverInfo() {
    return serverInfo;
  }

  @Override
  public String javaApiVersion() {
    return javaApiVersion;
  }

  @Override
  public ApiRegistration registerPreDeploymentValidator(
      String id, PreDeploymentValidator validator) {
    Objects.requireNonNull(validator, "validator");
    return register(Kind.VALIDATOR, id, validator);
  }

  @Override
  public ApiRegistration registerPostDeploymentHook(String id, PostDeploymentHook hook) {
    Objects.requireNonNull(hook, "hook");
    return register(Kind.HOOK, id, hook);
  }

  @Override
  public ApiRegistration registerConfigSchema(ConfigSchema schema) {
    Objects.requireNonNull(schema, "schema");
    SchemaNode root = schema.root();
    if (root == null) {
      throw new IllegalArgumentException("schema root must not be null");
    }
    if (root.depth() > SchemaNode.MAX_DEPTH) {
      throw new IllegalArgumentException("schema depth must be at most " + SchemaNode.MAX_DEPTH);
    }
    return register(Kind.SCHEMA, schema.id(), schema);
  }

  @Override
  public ApiRegistration subscribe(String id, EventFilter filter, EventConsumer consumer) {
    Objects.requireNonNull(filter, "filter");
    Objects.requireNonNull(consumer, "consumer");
    return register(Kind.SUBSCRIPTION, id, new Subscription(filter, consumer));
  }

  /**
   * Closes the registry and invalidates every remaining registration.
   *
   * <p>Safe to call more than once. Subsequent registration attempts fail closed.
   */
  public void close() {
    List<RegistrationHandle> invalidated = new ArrayList<RegistrationHandle>();
    synchronized (lock) {
      if (closed) {
        return;
      }
      closed = true;
      for (LinkedHashMap<String, RegistrationHandle> entries : registrations.values()) {
        for (RegistrationHandle handle : entries.values()) {
          handle.invalidate();
          invalidated.add(handle);
        }
        entries.clear();
      }
    }
    for (RegistrationHandle handle : invalidated) {
      notifyClosed(handle);
    }
  }

  /**
   * Returns an immutable snapshot of the active registrations of one kind in registration order.
   *
   * <p>The snapshot is taken under the registry lock. Later registrations or closures do not change
   * it, so a pipeline can run every callback of one snapshot without observing a concurrent
   * registry mutation.
   *
   * @param kind registration kind
   * @return an unmodifiable list in registration order, never {@code null}
   */
  List<RegisteredExtension> snapshot(Kind kind) {
    synchronized (lock) {
      LinkedHashMap<String, RegistrationHandle> entries = registrations.get(kind);
      List<RegisteredExtension> snapshot = new ArrayList<RegisteredExtension>(entries.size());
      for (Map.Entry<String, RegistrationHandle> entry : entries.entrySet()) {
        RegistrationHandle handle = entry.getValue();
        if (handle.isActive()) {
          snapshot.add(new RegisteredExtension(entry.getKey(), handle.extension(), handle));
        }
      }
      return Collections.unmodifiableList(snapshot);
    }
  }

  /**
   * Adds a listener notified after a registration becomes inactive.
   *
   * @param listener listener, not {@code null}
   */
  void addRegistrationListener(RegistrationListener listener) {
    listeners.addIfAbsent(Objects.requireNonNull(listener, "listener"));
  }

  /**
   * Removes a previously added listener. Idempotent.
   *
   * @param listener listener, may be {@code null}
   */
  void removeRegistrationListener(RegistrationListener listener) {
    if (listener != null) {
      listeners.remove(listener);
    }
  }

  private ApiRegistration register(Kind kind, String id, Object extension) {
    String key = Checks.requireText(id, "id", ApiRegistration.MAX_ID_LENGTH);
    synchronized (lock) {
      if (closed) {
        throw new IllegalStateException("the DeployMC service is closed");
      }
      LinkedHashMap<String, RegistrationHandle> entries = registrations.get(kind);
      if (entries.containsKey(key)) {
        throw new IllegalArgumentException(
            "duplicate " + kind.name().toLowerCase() + " id: " + key);
      }
      if (entries.size() >= kind.maximum()) {
        throw new IllegalStateException(kind.name().toLowerCase() + " registration limit reached");
      }
      RegistrationHandle handle = new RegistrationHandle(kind, key, this, extension);
      entries.put(key, handle);
      return handle;
    }
  }

  void unregister(Kind kind, String id, RegistrationHandle handle) {
    boolean removed;
    synchronized (lock) {
      LinkedHashMap<String, RegistrationHandle> entries = registrations.get(kind);
      removed = entries != null && entries.get(id) == handle;
      if (removed) {
        entries.remove(id);
      }
    }
    if (removed) {
      notifyClosed(handle);
    }
  }

  private void notifyClosed(RegistrationHandle handle) {
    for (RegistrationListener listener : listeners) {
      try {
        listener.registrationClosed(handle);
      } catch (RuntimeException ignored) {
        // A listener failure must not break registration cleanup or another listener.
      }
    }
  }

  /** Immutable subscription payload retained for a future delivery pipeline. */
  static final class Subscription {

    private final EventFilter filter;
    private final EventConsumer consumer;

    Subscription(EventFilter filter, EventConsumer consumer) {
      this.filter = filter;
      this.consumer = consumer;
    }

    EventFilter filter() {
      return filter;
    }

    EventConsumer consumer() {
      return consumer;
    }
  }
}
