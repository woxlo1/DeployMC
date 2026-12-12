package io.github.woxlo1.deploymc.api.internal;

import io.github.woxlo1.deploymc.api.ApiRegistration;
import java.util.concurrent.atomic.AtomicBoolean;

/** Bounded registration handle. */
final class RegistrationHandle implements ApiRegistration {

  private final ExtensionRegistry.Kind kind;
  private final String id;
  private final ExtensionRegistry registry;
  private final Object extension;
  private final AtomicBoolean active = new AtomicBoolean(true);

  RegistrationHandle(
      ExtensionRegistry.Kind kind, String id, ExtensionRegistry registry, Object extension) {
    this.kind = kind;
    this.id = id;
    this.registry = registry;
    this.extension = extension;
  }

  @Override
  public String id() {
    return id;
  }

  @Override
  public boolean isActive() {
    return active.get();
  }

  @Override
  public void close() {
    if (!active.compareAndSet(true, false)) {
      return;
    }
    registry.unregister(kind, id, this);
  }

  void invalidate() {
    active.set(false);
  }

  Object extension() {
    return extension;
  }

  @Override
  public String toString() {
    return "ApiRegistration{id='" + id + "', kind=" + kind + ", active=" + active.get() + '}';
  }
}
