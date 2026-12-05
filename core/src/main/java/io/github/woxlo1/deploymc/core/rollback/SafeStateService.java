package io.github.woxlo1.deploymc.core.rollback;

import io.github.woxlo1.deploymc.core.audit.AuditActor;
import io.github.woxlo1.deploymc.core.audit.AuditEvent;
import io.github.woxlo1.deploymc.core.audit.AuditException;
import io.github.woxlo1.deploymc.core.audit.AuditRecord;
import io.github.woxlo1.deploymc.core.audit.AuditResult;
import io.github.woxlo1.deploymc.core.audit.AuditStore;
import io.github.woxlo1.deploymc.core.audit.AuditTarget;
import io.github.woxlo1.deploymc.core.auth.AuthContext;
import io.github.woxlo1.deploymc.core.auth.Identity;
import io.github.woxlo1.deploymc.core.deploy.DeploymentCoordinator;
import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentRecord;
import io.github.woxlo1.deploymc.core.deploy.DeploymentState;
import io.github.woxlo1.deploymc.core.rbac.RbacEvaluator;
import java.time.Clock;
import java.util.Objects;

/**
 * Authorized human acknowledgment for `SAFE_STATE`. Never clears, restores, restarts, or
 * transitions.
 */
public final class SafeStateService {

  public static final String REQUIRED_PERMISSION = "deployments.rollback";
  public static final String AUDIT_ACTION = "safe-state.acknowledge";

  private final DeploymentCoordinator coordinator;
  private final RbacEvaluator rbac;
  private final AuditStore audit;
  private final SafeStateAcknowledgmentStore acknowledgments;
  private final Clock clock;

  public SafeStateService(
      DeploymentCoordinator coordinator,
      RbacEvaluator rbac,
      AuditStore audit,
      SafeStateAcknowledgmentStore acknowledgments,
      Clock clock) {
    this.coordinator = Objects.requireNonNull(coordinator, "coordinator");
    this.rbac = Objects.requireNonNull(rbac, "rbac");
    this.audit = Objects.requireNonNull(audit, "audit");
    this.acknowledgments = Objects.requireNonNull(acknowledgments, "acknowledgments");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  /**
   * Requires verified human `deployments.rollback`, RBAC, audit, non-system/non-requester, known
   * non-invalid `SAFE_STATE` record. Appends acknowledgment atomically; `SAFE_STATE` remains.
   */
  public SafeStateAcknowledgment acknowledge(
      AuthContext context,
      String deploymentId,
      String reason,
      String scope,
      String acknowledgmentId,
      String evidenceDigest)
      throws SafeStateException, DeploymentException {
    Objects.requireNonNull(context, "context");
    requireText(deploymentId, "deploymentId", 128);
    requireText(reason, "reason", 256);
    requireText(scope, "scope", 128);
    requireText(acknowledgmentId, "acknowledgmentId", 256);
    requireText(evidenceDigest, "evidenceDigest", 256);
    if (!context.authenticated() || context.identity() == null) {
      throw new SafeStateException("authenticated human required");
    }
    Identity identity = context.identity();
    if ("system".equals(identity.id()) || "system".equals(rbac.identityKey(identity))) {
      throw new SafeStateException("system actor cannot acknowledge");
    }
    if (!rbac.authorize(context, REQUIRED_PERMISSION, null).allowed()) {
      throw new SafeStateException("deployments.rollback required");
    }

    DeploymentRecord record = coordinator.read(deploymentId);
    if (record == null || record.state() != DeploymentState.SAFE_STATE) {
      throw new SafeStateException("SAFE_STATE record required");
    }
    String requester = record.requester();
    if (requester == null
        || requester.isEmpty()
        || "UNKNOWN".equals(requester)
        || requester.equals(identity.id())
        || requester.equals(rbac.identityKey(identity))) {
      throw new SafeStateException("requester cannot acknowledge");
    }

    AuditRecord auditRecord;
    try {
      auditRecord =
          audit.append(
              AuditEvent.builder()
                  .timestamp(clock.instant())
                  .actor(AuditActor.fromIdentity(identity, rbac, null))
                  .action(AUDIT_ACTION)
                  .target(AuditTarget.path(deploymentId))
                  .result(AuditResult.SUCCESS)
                  .reason("safe-state-acknowledged")
                  .requestId(context.requestId())
                  .deploymentId(deploymentId)
                  .build());
    } catch (AuditException failure) {
      throw new SafeStateException("audit required", failure);
    } catch (RuntimeException failure) {
      throw new SafeStateException("audit required", failure);
    }
    if (auditRecord == null) {
      throw new SafeStateException("audit required");
    }

    SafeStateAcknowledgment acknowledgment =
        new SafeStateAcknowledgment(
            rbac.identityKey(identity),
            clock.instant(),
            reason,
            scope,
            acknowledgmentId,
            Long.toString(auditRecord.seq()),
            evidenceDigest);
    acknowledgments.append(toCanonicalJson(acknowledgment, deploymentId));
    if (coordinator.read(deploymentId).state() != DeploymentState.SAFE_STATE) {
      throw new SafeStateException("SAFE_STATE changed");
    }
    return acknowledgment;
  }

  private static void requireText(String value, String field, int maximum)
      throws SafeStateException {
    if (value == null || value.isEmpty() || value.length() > maximum) {
      throw new SafeStateException(field);
    }
  }

  private static String toCanonicalJson(
      SafeStateAcknowledgment acknowledgment, String deploymentId) {
    return "{\"actor\":\""
        + escape(acknowledgment.actor())
        + "\",\"at\":\""
        + acknowledgment.at().toString()
        + "\",\"reason\":\""
        + escape(acknowledgment.reason())
        + "\",\"scope\":\""
        + escape(acknowledgment.scope())
        + "\",\"acknowledgmentId\":\""
        + escape(acknowledgment.acknowledgmentId())
        + "\",\"auditRecordId\":\""
        + escape(acknowledgment.auditRecordId())
        + "\",\"evidenceDigest\":\""
        + escape(acknowledgment.evidenceDigest())
        + "\",\"deploymentId\":\""
        + escape(deploymentId)
        + "\"}";
  }

  private static String escape(String value) {
    StringBuilder result = new StringBuilder();
    for (int index = 0; index < value.length(); index++) {
      char c = value.charAt(index);
      switch (c) {
        case '\\':
          result.append("\\\\");
          break;
        case '"':
          result.append("\\\"");
          break;
        case '\n':
          result.append("\\n");
          break;
        case '\r':
          result.append("\\r");
          break;
        case '\t':
          result.append("\\t");
          break;
        default:
          result.append(c);
          break;
      }
    }
    return result.toString();
  }
}
