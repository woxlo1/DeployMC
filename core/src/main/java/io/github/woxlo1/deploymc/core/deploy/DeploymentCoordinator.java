package io.github.woxlo1.deploymc.core.deploy;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Host-controlled transaction boundary for WP-5.2.
 *
 * <p>This coordinator owns the data-directory lock, idempotency reservation, and canonical record
 * commits. It does not stage files, replace targets, restart the server, verify plugins, or execute
 * rollback. Those operations belong to later work packages.
 */
public final class DeploymentCoordinator implements AutoCloseable {

  /** Bounded default from the configuration contract. */
  public static final int DEFAULT_MAX_ROLLBACK_ATTEMPTS = 2;

  private static final int MAX_ALLOWED_ATTEMPTS = 10;

  private final DeploymentRecordStore records;
  private final IdempotencyStore idempotency;
  private final DeploymentLock lock;
  private final Clock clock;
  private final int maxRollbackAttempts;
  private boolean closed;

  private DeploymentCoordinator(
      DeploymentRecordStore records,
      IdempotencyStore idempotency,
      DeploymentLock lock,
      Clock clock,
      int maxRollbackAttempts) {
    this.records = records;
    this.idempotency = idempotency;
    this.lock = lock;
    this.clock = clock;
    this.maxRollbackAttempts = maxRollbackAttempts;
  }

  public static DeploymentCoordinator open(Path dataRoot) throws DeploymentException {
    return open(dataRoot, Clock.systemUTC(), DEFAULT_MAX_ROLLBACK_ATTEMPTS);
  }

  public static DeploymentCoordinator open(Path dataRoot, Clock clock, int maxRollbackAttempts)
      throws DeploymentException {
    return openWith(
        dataRoot, clock, maxRollbackAttempts, DeploymentRecordStore.NOOP, IdempotencyStore.NOOP);
  }

  /**
   * Test-only seam for deterministic fault injection. Both hook types are package-private, so no
   * public API, configuration key, or system property can enable them in production.
   */
  static DeploymentCoordinator openForTest(
      Path dataRoot,
      Clock clock,
      int maxRollbackAttempts,
      DeploymentRecordStore.CommitHook recordHook,
      IdempotencyStore.EntryHook idempotencyHook)
      throws DeploymentException {
    return openWith(dataRoot, clock, maxRollbackAttempts, recordHook, idempotencyHook);
  }

  private static DeploymentCoordinator openWith(
      Path dataRoot,
      Clock clock,
      int maxRollbackAttempts,
      DeploymentRecordStore.CommitHook recordHook,
      IdempotencyStore.EntryHook idempotencyHook)
      throws DeploymentException {
    if (clock == null || maxRollbackAttempts < 0 || maxRollbackAttempts > MAX_ALLOWED_ATTEMPTS) {
      throw new DeploymentException(
          DeploymentException.Reason.INVALID_REQUEST, "deployment coordinator configuration");
    }
    DeploymentLock lock = DeploymentLock.acquire(dataRoot);
    try {
      return new DeploymentCoordinator(
          new DeploymentRecordStore(dataRoot, recordHook),
          new IdempotencyStore(dataRoot, idempotencyHook),
          lock,
          clock,
          maxRollbackAttempts);
    } catch (DeploymentException failure) {
      lock.close();
      throw failure;
    } catch (RuntimeException failure) {
      lock.close();
      throw failure;
    }
  }

  public String ownerToken() {
    return lock.ownerToken();
  }

  public boolean isOwnerTokenValid() {
    return lock.isHeld() && DeploymentHash.isLowerHex64(lock.ownerToken());
  }

  public DeploymentBeginResult begin(DeploymentBeginRequest request) throws DeploymentException {
    ensureOpen();
    if (request == null) {
      throw new DeploymentException(
          DeploymentException.Reason.INVALID_REQUEST, "deployment begin request");
    }
    String key = request.idempotencyKey();
    IdempotencyStore.Entry existing = idempotency.find(key);
    if (existing != null) {
      return reuse(existing, request.idempotencyFingerprint());
    }
    if (records.hasActiveDeployment()) {
      throw new DeploymentException(DeploymentException.Reason.BUSY);
    }

    String id = DeploymentIds.generate();
    Instant at = clock.instant();
    DeploymentRecord record =
        DeploymentRecord.create(
            id,
            key,
            request.idempotencyFingerprint(),
            request.requester(),
            request.source(),
            at,
            request.manifest());
    idempotency.reserve(key, request.idempotencyFingerprint(), id, at);
    try {
      records.create(record);
    } catch (DeploymentException failure) {
      try {
        idempotency.release(key, id);
      } catch (DeploymentException releaseFailure) {
        failure.addSuppressed(releaseFailure);
      }
      throw failure;
    }
    return new DeploymentBeginResult(record, false);
  }

  public DeploymentRecord read(String id) throws DeploymentException {
    ensureOpen();
    return records.read(DeploymentIds.requireValid(id));
  }

  public List<DeploymentRecord> list() throws DeploymentException {
    ensureOpen();
    return records.list();
  }

  public DeploymentRecord withValidationReport(String id, String reference)
      throws DeploymentException {
    ensureOpen();
    DeploymentRecord next = read(id).withValidationReport(reference, clock.instant());
    records.save(next);
    return next;
  }

  public DeploymentRecord withSnapshots(String id, Map<String, Object> snapshots)
      throws DeploymentException {
    ensureOpen();
    DeploymentRecord next = read(id).withSnapshots(snapshots, clock.instant());
    records.save(next);
    return next;
  }

  public DeploymentRecord withVerification(
      String id, long timeoutSeconds, List<Map<String, Object>> checks) throws DeploymentException {
    ensureOpen();
    DeploymentRecord next = read(id).withVerification(timeoutSeconds, checks, clock.instant());
    records.save(next);
    return next;
  }

  public DeploymentRecord withRollback(
      String id, List<String> snapshotIds, long attempts, String result)
      throws DeploymentException {
    ensureOpen();
    requireAttempts(attempts);
    DeploymentRecord next = read(id).withRollback(snapshotIds, attempts, result, clock.instant());
    records.save(next);
    return next;
  }

  public DeploymentRecord markTargetWrite(String id) throws DeploymentException {
    ensureOpen();
    DeploymentRecord next = read(id).markTargetWrites(clock.instant());
    records.save(next);
    return next;
  }

  public DeploymentRecord transition(
      String id, String trigger, String actor, long attempts, String role)
      throws DeploymentException {
    ensureOpen();
    requireActor(actor);
    requireAttempts(attempts);
    requireRole(role);
    DeploymentRecord current = read(id);
    Transition transition = TransitionTable.require(current.state(), trigger);
    if (transition.to() == DeploymentState.ROLLING_BACK && attempts > maxRollbackAttempts) {
      throw new DeploymentException(DeploymentException.Reason.RECOVERY_BLOCKED);
    }
    DeploymentRecord next = current.transition(transition, actor, clock.instant(), attempts, role);
    records.save(next);
    return next;
  }

  public DeploymentRecord cancel(String id, String actor, String role) throws DeploymentException {
    ensureOpen();
    requireActor(actor);
    requireRole(role);
    DeploymentRecord current = read(id);
    if (current.state().terminal()) {
      return current;
    }
    String trigger =
        current.state() == DeploymentState.AWAITING_APPROVAL
            ? "requester-or-approver-cancel"
            : "requester-cancel";
    boolean allowed =
        actor.equals(current.requester())
            || "admin".equals(role)
            || (current.state() == DeploymentState.AWAITING_APPROVAL && "approver".equals(role));
    if (!allowed) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE);
    }
    Transition transition = TransitionTable.require(current.state(), trigger);
    DeploymentRecord next = current.transition(transition, actor, clock.instant(), 0L, role);
    records.save(next);
    return next;
  }

  public DeploymentRecord approve(String id, String actor, String role) throws DeploymentException {
    ensureOpen();
    requireActor(actor);
    requireRole(role);
    if (!"admin".equals(role) && !"approver".equals(role)) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE);
    }
    DeploymentRecord current = read(id);
    Transition transition = TransitionTable.require(current.state(), "approve");
    if (actor.equals(current.requester())) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE);
    }
    DeploymentRecord next = current.transition(transition, actor, clock.instant(), 0L, role);
    records.save(next);
    return next;
  }

  /** Persists the pure planner decision before any host executes the plan. */
  public DeploymentRecord recordRecoveryPlan(String id, RecoveryContext context)
      throws DeploymentException {
    ensureOpen();
    if (context == null) {
      throw new DeploymentException(
          DeploymentException.Reason.INVALID_REQUEST, "recovery context is null");
    }
    DeploymentRecord current = read(id);
    if (current.state().terminal()) {
      return current;
    }
    RecoveryPlan plan = RecoveryPlanner.plan(current, context);
    DeploymentRecord next = current.recordRecoveryPlan(plan, clock.instant());
    records.save(next);
    return next;
  }

  /** Enters SAFE_STATE only from the single terminal recovery transition. */
  public DeploymentRecord enterSafeState(String id, String actor) throws DeploymentException {
    ensureOpen();
    requireActor(actor);
    DeploymentRecord current = read(id);
    if (current.state() == DeploymentState.SAFE_STATE) {
      return current;
    }
    Transition transition = TransitionTable.require(current.state(), "safe-state-entered");
    if (transition.to() != DeploymentState.SAFE_STATE) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE);
    }
    DeploymentRecord next = current.transition(transition, actor, clock.instant(), 0L, null);
    records.save(next);
    return next;
  }

  @Override
  public void close() {
    if (closed) {
      return;
    }
    lock.close();
    closed = true;
  }

  private DeploymentBeginResult reuse(IdempotencyStore.Entry entry, String fingerprint)
      throws DeploymentException {
    if (!entry.idempotencyFingerprint().equals(fingerprint)) {
      throw new DeploymentException(DeploymentException.Reason.IDEMPOTENCY_CONFLICT);
    }
    DeploymentRecord record;
    try {
      record = records.read(entry.deploymentId());
    } catch (DeploymentException failure) {
      if (DeploymentException.Reason.NOT_FOUND == failure.reason()) {
        throw new DeploymentException(
            DeploymentException.Reason.RECORD_CORRUPT, failure, entry.deploymentId());
      }
      throw failure;
    }
    return new DeploymentBeginResult(record, true);
  }

  private void ensureOpen() throws DeploymentException {
    if (closed || !lock.isHeld()) {
      throw new DeploymentException(DeploymentException.Reason.RECOVERY_BLOCKED);
    }
  }

  private static void requireActor(String actor) throws DeploymentException {
    if (actor == null || actor.isEmpty() || actor.length() > 256) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE);
    }
    for (int index = 0; index < actor.length(); index++) {
      char character = actor.charAt(index);
      if ((character < 0x20 && character != '\t') || character == 0x7f) {
        throw new DeploymentException(DeploymentException.Reason.INVALID_STATE);
      }
    }
  }

  private static void requireRole(String role) throws DeploymentException {
    if (role == null) {
      return;
    }
    if (role.isEmpty() || role.length() > 128) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE);
    }
    for (int index = 0; index < role.length(); index++) {
      char character = role.charAt(index);
      if ((character < 0x20 && character != '\t') || character == 0x7f) {
        throw new DeploymentException(DeploymentException.Reason.INVALID_STATE);
      }
    }
  }

  private static void requireAttempts(long attempts) throws DeploymentException {
    if (attempts < 0L || attempts > MAX_ALLOWED_ATTEMPTS) {
      throw new DeploymentException(DeploymentException.Reason.RECOVERY_BLOCKED);
    }
  }
}
