package io.github.woxlo1.deploymc.core.deploy;

/** One normative deployment transition. Instances are immutable. */
public final class Transition {

  /** Actor category declared by the normative transition data. */
  public enum ActorKind {
    CLIENT("client"),
    SYSTEM("system"),
    APPROVER("approver");

    private final String wire;

    ActorKind(String wire) {
      this.wire = wire;
    }

    public String wire() {
      return wire;
    }

    public static ActorKind parse(String value) {
      for (ActorKind kind : values()) {
        if (kind.wire.equals(value)) {
          return kind;
        }
      }
      return null;
    }
  }

  private final DeploymentState from;
  private final DeploymentState to;
  private final String trigger;
  private final ActorKind actor;
  private final String guard;
  private final String emits;

  Transition(
      DeploymentState from, DeploymentState to, String trigger, ActorKind actor, String guard) {
    this.from = from;
    this.to = to;
    this.trigger = trigger;
    this.actor = actor;
    this.guard = guard;
    this.emits = "deployment.state";
  }

  public DeploymentState from() {
    return from;
  }

  public DeploymentState to() {
    return to;
  }

  public String trigger() {
    return trigger;
  }

  public ActorKind actor() {
    return actor;
  }

  public String guard() {
    return guard;
  }

  public String emits() {
    return emits;
  }

  public String reasonCode() {
    return "deploy." + trigger;
  }

  public boolean cancels() {
    return to == DeploymentState.CANCELLED;
  }
}
