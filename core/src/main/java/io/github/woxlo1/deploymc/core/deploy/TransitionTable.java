package io.github.woxlo1.deploymc.core.deploy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The closed set of 29 transitions in the WP-5.2 normative data block. */
public final class TransitionTable {

  private static final List<Transition> TRANSITIONS = build();

  private TransitionTable() {}

  public static List<Transition> all() {
    return TRANSITIONS;
  }

  public static List<Transition> from(DeploymentState state) {
    List<Transition> result = new ArrayList<Transition>();
    for (Transition transition : TRANSITIONS) {
      if (transition.from() == state) {
        result.add(transition);
      }
    }
    return Collections.unmodifiableList(result);
  }

  public static Transition find(DeploymentState from, String trigger) {
    for (Transition transition : TRANSITIONS) {
      if (transition.from() == from && transition.trigger().equals(trigger)) {
        return transition;
      }
    }
    return null;
  }

  public static Transition require(DeploymentState from, String trigger)
      throws DeploymentException {
    Transition transition = find(from, trigger);
    if (transition == null) {
      throw new DeploymentException(DeploymentException.Reason.INVALID_STATE);
    }
    return transition;
  }

  public static boolean cancellable(DeploymentState state) {
    for (Transition transition : TRANSITIONS) {
      if (transition.from() == state && transition.cancels()) {
        return true;
      }
    }
    return false;
  }

  private static List<Transition> build() {
    List<Transition> result = new ArrayList<Transition>();
    add(
        result,
        DeploymentState.CREATED,
        DeploymentState.UPLOADING,
        "start-upload",
        "client",
        "idempotency-key-present");
    add(
        result,
        DeploymentState.CREATED,
        DeploymentState.CANCELLED,
        "requester-cancel",
        "client",
        "requester-or-admin");
    add(
        result,
        DeploymentState.UPLOADING,
        DeploymentState.VALIDATING,
        "artifacts-committed",
        "system",
        "all-artifact-hashes-recorded");
    add(
        result,
        DeploymentState.UPLOADING,
        DeploymentState.CANCELLED,
        "requester-cancel",
        "client",
        "requester-or-admin");
    add(
        result,
        DeploymentState.UPLOADING,
        DeploymentState.FAILED,
        "upload-error",
        "system",
        "none");
    add(
        result,
        DeploymentState.VALIDATING,
        DeploymentState.STAGED,
        "validation-passed",
        "system",
        "validation-report-persisted");
    add(
        result,
        DeploymentState.VALIDATING,
        DeploymentState.REJECTED,
        "validation-failed",
        "system",
        "validation-report-persisted");
    add(
        result,
        DeploymentState.VALIDATING,
        DeploymentState.FAILED,
        "validator-error",
        "system",
        "no-target-writes");
    add(
        result,
        DeploymentState.VALIDATING,
        DeploymentState.CANCELLED,
        "requester-cancel",
        "client",
        "requester-or-admin");
    add(
        result,
        DeploymentState.STAGED,
        DeploymentState.AWAITING_APPROVAL,
        "approval-required",
        "system",
        "policy-requires-approval");
    add(
        result,
        DeploymentState.STAGED,
        DeploymentState.SNAPSHOTTING,
        "approval-not-required",
        "system",
        "policy-does-not-require-approval");
    add(
        result,
        DeploymentState.STAGED,
        DeploymentState.CANCELLED,
        "requester-cancel",
        "client",
        "requester-or-admin");
    add(
        result,
        DeploymentState.AWAITING_APPROVAL,
        DeploymentState.APPROVED,
        "approve",
        "approver",
        "approver-authorized-and-not-requester");
    add(
        result,
        DeploymentState.AWAITING_APPROVAL,
        DeploymentState.CANCELLED,
        "requester-or-approver-cancel",
        "client",
        "requester-or-approver");
    add(
        result,
        DeploymentState.APPROVED,
        DeploymentState.SNAPSHOTTING,
        "engine-continues",
        "system",
        "none");
    add(
        result,
        DeploymentState.SNAPSHOTTING,
        DeploymentState.APPLYING,
        "snapshots-committed",
        "system",
        "every-target-snapshot-recorded");
    add(
        result,
        DeploymentState.SNAPSHOTTING,
        DeploymentState.FAILED,
        "snapshot-error",
        "system",
        "no-target-writes");
    add(
        result,
        DeploymentState.APPLYING,
        DeploymentState.RESTART_PENDING,
        "manifest-applied-restart-needed",
        "system",
        "every-operation-verified");
    add(
        result,
        DeploymentState.APPLYING,
        DeploymentState.VERIFYING,
        "manifest-applied-no-restart",
        "system",
        "every-operation-verified");
    add(
        result,
        DeploymentState.APPLYING,
        DeploymentState.FAILED,
        "operation-error",
        "system",
        "none");
    add(
        result,
        DeploymentState.RESTART_PENDING,
        DeploymentState.RESTARTING,
        "shutdown-accepted",
        "system",
        "countdown-finished-and-save-succeeded");
    add(
        result,
        DeploymentState.RESTART_PENDING,
        DeploymentState.FAILED,
        "restart-rejected",
        "system",
        "none");
    add(
        result,
        DeploymentState.RESTARTING,
        DeploymentState.VERIFYING,
        "startup-recovery",
        "system",
        "new-process-observes-persisted-restarting");
    add(
        result,
        DeploymentState.VERIFYING,
        DeploymentState.SUCCEEDED,
        "checks-passed",
        "system",
        "every-required-check-passed");
    add(
        result,
        DeploymentState.VERIFYING,
        DeploymentState.FAILED,
        "check-failed",
        "system",
        "check-failed-or-timeout");
    add(
        result,
        DeploymentState.FAILED,
        DeploymentState.ROLLING_BACK,
        "target-modified",
        "system",
        "target-writes-occurred");
    add(
        result,
        DeploymentState.ROLLING_BACK,
        DeploymentState.ROLLED_BACK,
        "restore-verified",
        "system",
        "previous-state-restored-and-verified");
    add(
        result,
        DeploymentState.ROLLING_BACK,
        DeploymentState.ROLLBACK_FAILED,
        "restore-error",
        "system",
        "restore-or-verification-failed");
    add(
        result,
        DeploymentState.ROLLBACK_FAILED,
        DeploymentState.SAFE_STATE,
        "safe-state-entered",
        "system",
        "attempt-limit-reached-or-unrecoverable");
    return Collections.unmodifiableList(result);
  }

  private static void add(
      List<Transition> result,
      DeploymentState from,
      DeploymentState to,
      String trigger,
      String actor,
      String guard) {
    Transition.ActorKind kind = Transition.ActorKind.parse(actor);
    if (kind == null) {
      throw new IllegalStateException("invalid actor in normative transition data");
    }
    result.add(new Transition(from, to, trigger, kind, guard));
  }
}
