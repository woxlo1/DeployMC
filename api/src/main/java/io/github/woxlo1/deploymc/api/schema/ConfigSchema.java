package io.github.woxlo1.deploymc.api.schema;

/**
 * Describes one configuration section owned by a third-party plugin.
 *
 * <p>A schema lets DeployMC render and validate that plugin's own configuration. It does not grant
 * access to DeployMC configuration or secrets. Implementations must return an id that is unique
 * within the server and a root node no deeper than {@link SchemaNode#MAX_DEPTH}.
 *
 * @since 1.0.0
 */
public interface ConfigSchema {

  /**
   * Returns the namespaced schema id.
   *
   * @return the id, never {@code null}
   * @since 1.0.0
   */
  String id();

  /**
   * Returns the root node.
   *
   * @return the root, never {@code null}
   * @since 1.0.0
   */
  SchemaNode root();
}
