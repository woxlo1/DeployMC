package io.github.woxlo1.deploymc.core.rollback;

/** Platform rollback restart boundary. Unknown capability is not restart support. */
public interface RollbackRestart {

  /** Fail-closed default. No restart is attempted and no success is claimed. */
  RollbackRestart NOT_IMPLEMENTED = new RollbackRestart() {};

  /**
   * Requests one bounded rollback restart attempt. `NOT_IMPLEMENTED` is never success.
   *
   * <p>The default returns `RollbackRestartResult.Status.NOT_IMPLEMENTED`.
   */
  default RollbackRestartResult restart(RollbackRequest request) {
    return RollbackRestartResult.notImplemented(
        request == null ? null : request.originalRestartMode());
  }
}
