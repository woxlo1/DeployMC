package io.github.woxlo1.deploymc.core.deploy;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;

/**
 * Deterministic fault script for the package-private deployment commit hooks.
 *
 * <p>This class lives only in test sources. Production code has no system property, configuration
 * key, or public entry point that can install it.
 */
final class FaultInjection implements DeploymentRecordStore.CommitHook, IdempotencyStore.EntryHook {

  /** How the scripted failure manifests. */
  enum Mode {
    IO,
    DISK_FULL,
    ACCESS_DENIED,
    KILL
  }

  /**
   * Simulated process death; an {@link Error} that no fail-closed catch block converts to success.
   */
  static final class SimulatedKill extends Error {
    private static final long serialVersionUID = 1L;
  }

  private DeploymentRecordStore.CommitStage recordStage;
  private IdempotencyStore.EntryStage entryStage;
  private boolean after;
  private Mode mode = Mode.IO;
  private int remaining;

  static FaultInjection script() {
    return new FaultInjection();
  }

  FaultInjection atRecord(
      DeploymentRecordStore.CommitStage stage, boolean afterCommit, Mode failureMode) {
    this.recordStage = stage;
    this.entryStage = null;
    this.after = afterCommit;
    this.mode = failureMode;
    return this;
  }

  FaultInjection atEntry(IdempotencyStore.EntryStage stage, boolean afterCommit, Mode failureMode) {
    this.entryStage = stage;
    this.recordStage = null;
    this.after = afterCommit;
    this.mode = failureMode;
    return this;
  }

  /** Arms exactly {@code times} failures; recovery retries then proceed normally. */
  FaultInjection arm(int times) {
    this.remaining = times;
    return this;
  }

  void disarm() {
    this.remaining = 0;
  }

  @Override
  public void before(DeploymentRecordStore.CommitStage stage) throws IOException {
    trigger(stage == recordStage && !after);
  }

  @Override
  public void after(DeploymentRecordStore.CommitStage stage) throws IOException {
    trigger(stage == recordStage && after);
  }

  @Override
  public void before(IdempotencyStore.EntryStage stage) throws IOException {
    trigger(stage == entryStage && !after);
  }

  @Override
  public void after(IdempotencyStore.EntryStage stage) throws IOException {
    trigger(stage == entryStage && after);
  }

  private void trigger(boolean matches) throws IOException {
    if (!matches || remaining <= 0) {
      return;
    }
    remaining--;
    switch (mode) {
      case DISK_FULL:
        throw new FileSystemException("injected", null, "No space left on device");
      case ACCESS_DENIED:
        throw new AccessDeniedException("injected");
      case KILL:
        throw new SimulatedKill();
      case IO:
      default:
        throw new IOException("injected");
    }
  }
}
