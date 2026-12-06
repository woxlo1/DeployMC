package io.github.woxlo1.deploymc.core.deploy;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Immutable persisted deployment transaction record. */
public final class DeploymentRecord {

  private final Map<String, Object> values;

  private DeploymentRecord(Map<String, Object> values) {
    this.values = values;
  }

  public static DeploymentRecord create(
      String id,
      String idempotencyKey,
      String idempotencyFingerprint,
      String requester,
      DeploymentSource source,
      Instant createdAt,
      List<DeploymentOperation> manifest)
      throws DeploymentException {
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    values.put("schemaVersion", Long.valueOf(1L));
    values.put("id", id);
    values.put("idempotencyKey", idempotencyKey);
    values.put("idempotencyFingerprint", idempotencyFingerprint);
    values.put("requester", requester);
    values.put("source", source.wire());
    values.put("state", DeploymentState.CREATED.name());
    values.put("createdAt", timestamp(createdAt));
    values.put("updatedAt", timestamp(createdAt));
    values.put("manifest", DeploymentOperation.toJsonObjects(manifest));
    values.put("validationReportRef", null);
    values.put("snapshots", new LinkedHashMap<String, Object>());
    values.put("approval", null);
    values.put("restart", null);
    values.put("history", initialHistory(requester, createdAt));
    values.put("verification", null);
    values.put("rollback", null);
    values.put("targetWritesOccurred", Boolean.FALSE);
    values.put("recovery", null);
    return validated(values);
  }

  public static DeploymentRecord parse(byte[] canonicalJson) throws DeploymentException {
    return fromValidated(DeploymentJson.parse(canonicalJson));
  }

  static DeploymentRecord fromValidated(Map<String, Object> values) {
    return new DeploymentRecord(values);
  }

  /** Minimal factory for host-controlled persisted records; no validation is performed. */
  public static DeploymentRecord fromValidatedRecord(Map<String, Object> values) {
    return new DeploymentRecord(values);
  }

  public Map<String, Object> values() {
    return values;
  }

  public String toJson() {
    return DeploymentJson.canonical(values);
  }

  public byte[] toJsonBytes() {
    return toJson().getBytes(java.nio.charset.StandardCharsets.UTF_8);
  }

  public String id() {
    return string("id");
  }

  public String idempotencyKey() {
    return string("idempotencyKey");
  }

  public String idempotencyFingerprint() {
    return string("idempotencyFingerprint");
  }

  public String requester() {
    return string("requester");
  }

  public DeploymentSource source() {
    return DeploymentSource.parse(string("source"));
  }

  public DeploymentState state() {
    return DeploymentState.parse(string("state"));
  }

  public Instant createdAt() {
    return Instant.parse(string("createdAt"));
  }

  public Instant updatedAt() {
    return Instant.parse(string("updatedAt"));
  }

  public List<DeploymentOperation> manifest() {
    return DeploymentOperation.fromJsonObjects(values.get("manifest"));
  }

  public Map<String, Object> snapshots() {
    @SuppressWarnings("unchecked")
    Map<String, Object> snapshots = (Map<String, Object>) values.get("snapshots");
    return snapshots;
  }

  public String validationReportRef() {
    return (String) values.get("validationReportRef");
  }

  public Map<String, Object> approval() {
    return object("approval");
  }

  public Map<String, Object> restart() {
    return object("restart");
  }

  public List<Map<String, Object>> history() {
    @SuppressWarnings("unchecked")
    List<Map<String, Object>> history = (List<Map<String, Object>>) values.get("history");
    return history;
  }

  public Map<String, Object> verification() {
    return object("verification");
  }

  public Map<String, Object> rollback() {
    return object("rollback");
  }

  public boolean targetWritesOccurred() {
    return ((Boolean) values.get("targetWritesOccurred")).booleanValue();
  }

  public Map<String, Object> recovery() {
    return object("recovery");
  }

  /** Returns the next record after a committed transition; this instance is unchanged. */
  public DeploymentRecord transition(
      Transition transition, String actor, Instant at, long attempts, String approvalRole)
      throws DeploymentException {
    if (state().terminal()) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE);
    }
    requireActor(actor);
    if (transition.cancels() && (targetWritesOccurred() || !TransitionTable.cancellable(state()))) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE);
    }
    boolean privilegedClient =
        "admin".equals(approvalRole)
            || (state() == DeploymentState.AWAITING_APPROVAL && "approver".equals(approvalRole));
    if (transition.actor() == Transition.ActorKind.CLIENT
        && !actor.equals(requester())
        && !"admin".equals(actor)
        && !privilegedClient) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE);
    }
    if (transition.actor() == Transition.ActorKind.APPROVER && actor.equals(requester())) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE);
    }
    if ("no-target-writes".equals(transition.guard()) && targetWritesOccurred()) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE);
    }
    if ("target-writes-occurred".equals(transition.guard()) && !targetWritesOccurred()) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE);
    }
    if ("validation-report-persisted".equals(transition.guard()) && validationReportRef() == null) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE);
    }
    if (transition.to() == DeploymentState.APPLYING && !allSnapshotsRecorded()) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE);
    }

    Map<String, Object> next = copy(values);
    next.put("state", transition.to().name());
    next.put("updatedAt", timestamp(at));
    appendHistory(next, transition.to(), at, actor, transition.reasonCode(), attempts);
    if (transition.trigger().equals("approve")) {
      Map<String, Object> approval = new LinkedHashMap<String, Object>();
      approval.put("actor", actor);
      approval.put("role", approvalRole == null ? "approver" : approvalRole);
      approval.put("at", timestamp(at));
      next.put("approval", approval);
    }
    if (transition.to() == DeploymentState.SUCCEEDED
        || transition.to() == DeploymentState.ROLLED_BACK) {
      next.put("recovery", null);
    }
    return validated(next);
  }

  public DeploymentRecord withValidationReport(String reference, Instant at)
      throws DeploymentException {
    Map<String, Object> next = copy(values);
    next.put("validationReportRef", reference);
    next.put("updatedAt", timestamp(at));
    return validated(next);
  }

  public DeploymentRecord withSnapshots(Map<String, Object> snapshots, Instant at)
      throws DeploymentException {
    Map<String, Object> next = copy(values);
    next.put("snapshots", snapshots);
    next.put("updatedAt", timestamp(at));
    return validated(next);
  }

  /** Records bounded operation observations and declared health-check results. */
  public DeploymentRecord withVerification(
      long timeoutSeconds, List<Map<String, Object>> checks, Instant at)
      throws DeploymentException {
    Map<String, Object> verification = new LinkedHashMap<String, Object>();
    verification.put("timeoutSeconds", Long.valueOf(timeoutSeconds));
    verification.put("checks", checks);
    Map<String, Object> next = copy(values);
    next.put("verification", verification);
    next.put("updatedAt", timestamp(at));
    return validated(next);
  }

  /** Records the bundle rollback scope, attempts, and closed result. */
  public DeploymentRecord withRollback(
      List<String> snapshotIds, long attempts, String result, Instant at)
      throws DeploymentException {
    Map<String, Object> rollback = new LinkedHashMap<String, Object>();
    rollback.put("snapshotIds", snapshotIds);
    rollback.put("attempts", Long.valueOf(attempts));
    rollback.put("result", result);
    Map<String, Object> next = copy(values);
    next.put("rollback", rollback);
    next.put("updatedAt", timestamp(at));
    return validated(next);
  }

  /** Marks the first committed target-file write. Data-directory writes do not set this flag. */
  public DeploymentRecord markTargetWrites(Instant at) throws DeploymentException {
    if (targetWritesOccurred()) {
      return this;
    }
    if (state().targetWrites() != DeploymentState.TargetWrites.YES) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE);
    }
    Map<String, Object> next = copy(values);
    next.put("targetWritesOccurred", Boolean.TRUE);
    next.put("updatedAt", timestamp(at));
    return validated(next);
  }

  /** Records a pure planner decision without executing it. */
  public DeploymentRecord recordRecoveryPlan(RecoveryPlan plan, Instant at)
      throws DeploymentException {
    if (plan == null) {
      throw new DeploymentException(DeploymentException.Reason.RECOVERY_BLOCKED);
    }
    Map<String, Object> next = copy(values);
    Map<String, Object> recovery = new LinkedHashMap<String, Object>();
    recovery.put("plan", plan.name());
    recovery.put("evaluatedAt", timestamp(at));
    next.put("recovery", recovery);
    next.put("updatedAt", timestamp(at));
    appendHistory(next, state(), at, "system", "deploy.recovery-plan", 0L);
    return validated(next);
  }

  private boolean allSnapshotsRecorded() {
    for (DeploymentOperation operation : manifest()) {
      if (!snapshots().containsKey(operation.path())) {
        return false;
      }
    }
    return true;
  }

  private static void requireActor(String actor) throws DeploymentException {
    if (actor == null || actor.isEmpty() || actor.length() > 256) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE);
    }
  }

  private static List<Map<String, Object>> initialHistory(String actor, Instant at) {
    List<Map<String, Object>> history = new ArrayList<Map<String, Object>>();
    history.add(historyEntry(DeploymentState.CREATED, at, actor, "deploy.created", 0L));
    return Collections.unmodifiableList(history);
  }

  private static void appendHistory(
      Map<String, Object> values,
      DeploymentState state,
      Instant at,
      String actor,
      String reasonCode,
      long attempts) {
    @SuppressWarnings("unchecked")
    List<Map<String, Object>> history =
        new ArrayList<Map<String, Object>>((List<Map<String, Object>>) values.get("history"));
    history.add(historyEntry(state, at, actor, reasonCode, attempts));
    values.put("history", Collections.unmodifiableList(history));
  }

  private static Map<String, Object> historyEntry(
      DeploymentState state, Instant at, String actor, String reasonCode, long attempts) {
    Map<String, Object> entry = new LinkedHashMap<String, Object>();
    entry.put("state", state.name());
    entry.put("at", timestamp(at));
    entry.put("actor", actor);
    entry.put("reasonCode", reasonCode);
    entry.put("attempts", Long.valueOf(attempts));
    return entry;
  }

  private static Map<String, Object> copy(Map<String, Object> values) {
    return new LinkedHashMap<String, Object>(values);
  }

  private static String timestamp(Instant at) {
    if (at == null) {
      throw new IllegalArgumentException("deployment timestamp is null");
    }
    return at.toString();
  }

  private static DeploymentRecord validated(Map<String, Object> values) throws DeploymentException {
    try {
      return new DeploymentRecord(DeploymentJson.validate(values));
    } catch (IllegalArgumentException invalid) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE, invalid);
    }
  }

  private String string(String key) {
    return (String) values.get(key);
  }

  @SuppressWarnings("unchecked")
  private Map<String, Object> object(String key) {
    return (Map<String, Object>) values.get(key);
  }
}
