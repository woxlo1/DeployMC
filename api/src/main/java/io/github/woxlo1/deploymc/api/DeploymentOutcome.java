package io.github.woxlo1.deploymc.api;

import io.github.woxlo1.deploymc.api.internal.Checks;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable outcome of a finished deployment passed to a {@link PostDeploymentHook}.
 *
 * <p>The outcome contains references, closed states, and sandbox-relative paths only. It never
 * contains file contents, tokens, or stack traces.
 *
 * @since 1.0.0
 */
public final class DeploymentOutcome {

  /** Maximum number of changed paths. */
  public static final int MAX_CHANGED_PATHS = 4096;

  /** Maximum length of a sandbox-relative path in characters. */
  public static final int MAX_PATH_LENGTH = 1024;

  /** Maximum length of a deployment id in characters. */
  public static final int MAX_DEPLOYMENT_ID_LENGTH = 128;

  private final String deploymentId;
  private final DeploymentOutcomeState state;
  private final List<String> changedPaths;
  private final long finishedAtEpochMillis;

  /**
   * Creates an outcome.
   *
   * @param deploymentId opaque deployment id
   * @param state terminal state
   * @param changedPaths sandbox-relative changed paths; copied defensively
   * @param finishedAtEpochMillis UTC epoch milliseconds, not negative
   * @throws NullPointerException if an argument or path is {@code null}
   * @throws IllegalArgumentException if a bound is exceeded or a path is malformed
   * @since 1.0.0
   */
  public DeploymentOutcome(
      String deploymentId,
      DeploymentOutcomeState state,
      List<String> changedPaths,
      long finishedAtEpochMillis) {
    this.deploymentId = Checks.requireText(deploymentId, "deploymentId", MAX_DEPLOYMENT_ID_LENGTH);
    this.state = Objects.requireNonNull(state, "state");
    Objects.requireNonNull(changedPaths, "changedPaths");
    if (changedPaths.size() > MAX_CHANGED_PATHS) {
      throw new IllegalArgumentException(
          "changedPaths must contain at most " + MAX_CHANGED_PATHS + " entries");
    }
    List<String> copy = new ArrayList<String>(changedPaths.size());
    for (String path : changedPaths) {
      copy.add(Checks.requireSandboxPath(path, "changed path", MAX_PATH_LENGTH));
    }
    this.changedPaths = Collections.unmodifiableList(copy);
    if (finishedAtEpochMillis < 0L) {
      throw new IllegalArgumentException("finishedAtEpochMillis must not be negative");
    }
    this.finishedAtEpochMillis = finishedAtEpochMillis;
  }

  /**
   * Returns the opaque deployment id.
   *
   * @return the id, never {@code null}
   * @since 1.0.0
   */
  public String deploymentId() {
    return deploymentId;
  }

  /**
   * Returns the terminal state.
   *
   * @return the state, never {@code null}
   * @since 1.0.0
   */
  public DeploymentOutcomeState state() {
    return state;
  }

  /**
   * Returns the sandbox-relative changed paths.
   *
   * @return an unmodifiable list, never {@code null}
   * @since 1.0.0
   */
  public List<String> changedPaths() {
    return changedPaths;
  }

  /**
   * Returns when the deployment finished.
   *
   * @return UTC epoch milliseconds, not negative
   * @since 1.0.0
   */
  public long finishedAtEpochMillis() {
    return finishedAtEpochMillis;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof DeploymentOutcome)) {
      return false;
    }
    DeploymentOutcome that = (DeploymentOutcome) other;
    return finishedAtEpochMillis == that.finishedAtEpochMillis
        && deploymentId.equals(that.deploymentId)
        && state == that.state
        && changedPaths.equals(that.changedPaths);
  }

  @Override
  public int hashCode() {
    return Objects.hash(deploymentId, state, changedPaths, Long.valueOf(finishedAtEpochMillis));
  }

  @Override
  public String toString() {
    return "DeploymentOutcome{deploymentId='"
        + deploymentId
        + "', state="
        + state
        + ", changedPaths="
        + changedPaths.size()
        + ", finishedAtEpochMillis="
        + finishedAtEpochMillis
        + '}';
  }
}
