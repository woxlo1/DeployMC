package io.github.woxlo1.deploymc.api.schema;

/**
 * Closed node type of a {@link SchemaNode}.
 *
 * @since 1.0.0
 */
public enum SchemaType {
  /** An object with named, ordered properties. */
  OBJECT,
  /** An array with one item schema. */
  ARRAY,
  /** A text value with optional length bounds. */
  STRING,
  /** An integral number with optional numeric bounds. */
  INTEGER,
  /** A decimal number with optional numeric bounds. */
  NUMBER,
  /** A boolean value. */
  BOOLEAN,
  /** One value from a closed list of strings. */
  ENUM
}
