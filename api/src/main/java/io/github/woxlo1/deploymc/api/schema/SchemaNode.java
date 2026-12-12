package io.github.woxlo1.deploymc.api.schema;

import io.github.woxlo1.deploymc.api.internal.Checks;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable, JDK-only node of a {@link ConfigSchema} tree.
 *
 * <p>A node has a closed {@link SchemaType}, an optional description, a required flag, and only the
 * members that its type allows: ordered object properties, an array item schema, enum values,
 * numeric bounds, or length bounds. Instances are created through {@link #builder(SchemaType)} and
 * are safe to share between threads.
 *
 * @since 1.0.0
 */
public final class SchemaNode {

  /** Maximum supported tree depth. */
  public static final int MAX_DEPTH = 32;

  /** Maximum number of properties on one object node. */
  public static final int MAX_PROPERTIES = 256;

  /** Maximum number of values on one enum node. */
  public static final int MAX_ENUM_VALUES = 256;

  /** Maximum length of a description in characters. */
  public static final int MAX_DESCRIPTION_LENGTH = 1024;

  /** Maximum length of a property name in characters. */
  public static final int MAX_PROPERTY_NAME_LENGTH = 128;

  private final SchemaType type;
  private final String description;
  private final boolean required;
  private final Map<String, SchemaNode> properties;
  private final SchemaNode items;
  private final List<String> enumValues;
  private final BigDecimal minimum;
  private final BigDecimal maximum;
  private final Integer minLength;
  private final Integer maxLength;
  private final int depth;

  private SchemaNode(Builder builder) {
    this.type = builder.type;
    this.description = builder.description;
    this.required = builder.required;
    this.properties =
        Collections.unmodifiableMap(new LinkedHashMap<String, SchemaNode>(builder.properties));
    this.items = builder.items;
    this.enumValues = Collections.unmodifiableList(new ArrayList<String>(builder.enumValues));
    this.minimum = builder.minimum;
    this.maximum = builder.maximum;
    this.minLength = builder.minLength;
    this.maxLength = builder.maxLength;
    this.depth = builder.depth();
  }

  /**
   * Starts a builder for one node type.
   *
   * @param type node type, not {@code null}
   * @return a new mutable builder, never {@code null}
   * @since 1.0.0
   */
  public static Builder builder(SchemaType type) {
    return new Builder(type);
  }

  /**
   * Returns the node type.
   *
   * @return the type, never {@code null}
   * @since 1.0.0
   */
  public SchemaType type() {
    return type;
  }

  /**
   * Returns the optional description.
   *
   * @return the description, or {@code null}
   * @since 1.0.0
   */
  public String description() {
    return description;
  }

  /**
   * Returns whether this node is required when it is an object property.
   *
   * @return the required flag
   * @since 1.0.0
   */
  public boolean required() {
    return required;
  }

  /**
   * Returns ordered object properties.
   *
   * @return an unmodifiable map, empty when the type is not {@link SchemaType#OBJECT}
   * @since 1.0.0
   */
  public Map<String, SchemaNode> properties() {
    return properties;
  }

  /**
   * Returns the array item schema.
   *
   * @return the item node, or {@code null} when the type is not {@link SchemaType#ARRAY}
   * @since 1.0.0
   */
  public SchemaNode items() {
    return items;
  }

  /**
   * Returns the enum values.
   *
   * @return an unmodifiable list, empty when the type is not {@link SchemaType#ENUM}
   * @since 1.0.0
   */
  public List<String> enumValues() {
    return enumValues;
  }

  /**
   * Returns the inclusive numeric minimum.
   *
   * @return the minimum, or {@code null}
   * @since 1.0.0
   */
  public BigDecimal minimum() {
    return minimum;
  }

  /**
   * Returns the inclusive numeric maximum.
   *
   * @return the maximum, or {@code null}
   * @since 1.0.0
   */
  public BigDecimal maximum() {
    return maximum;
  }

  /**
   * Returns the inclusive length minimum for strings or array items.
   *
   * @return the minimum, or {@code null}
   * @since 1.0.0
   */
  public Integer minLength() {
    return minLength;
  }

  /**
   * Returns the inclusive length maximum for strings or array items.
   *
   * @return the maximum, or {@code null}
   * @since 1.0.0
   */
  public Integer maxLength() {
    return maxLength;
  }

  /**
   * Returns the depth of this subtree, counting this node as one.
   *
   * @return a value between 1 and {@link #MAX_DEPTH}
   * @since 1.0.0
   */
  public int depth() {
    return depth;
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof SchemaNode)) {
      return false;
    }
    SchemaNode that = (SchemaNode) other;
    return required == that.required
        && type == that.type
        && Objects.equals(description, that.description)
        && properties.equals(that.properties)
        && Objects.equals(items, that.items)
        && enumValues.equals(that.enumValues)
        && Objects.equals(minimum, that.minimum)
        && Objects.equals(maximum, that.maximum)
        && Objects.equals(minLength, that.minLength)
        && Objects.equals(maxLength, that.maxLength);
  }

  @Override
  public int hashCode() {
    return Objects.hash(
        type,
        description,
        Boolean.valueOf(required),
        properties,
        items,
        enumValues,
        minimum,
        maximum,
        minLength,
        maxLength);
  }

  @Override
  public String toString() {
    return "SchemaNode{type="
        + type
        + ", required="
        + required
        + ", properties="
        + properties.keySet()
        + ", hasItems="
        + (items != null)
        + ", enumValues="
        + enumValues.size()
        + ", minimum="
        + minimum
        + ", maximum="
        + maximum
        + ", minLength="
        + minLength
        + ", maxLength="
        + maxLength
        + ", depth="
        + depth
        + '}';
  }

  /** Mutable builder that validates the node when {@link #build()} is called. */
  public static final class Builder {

    private final SchemaType type;
    private final Map<String, SchemaNode> properties = new LinkedHashMap<String, SchemaNode>();
    private final List<String> enumValues = new ArrayList<String>();
    private String description;
    private boolean required;
    private SchemaNode items;
    private BigDecimal minimum;
    private BigDecimal maximum;
    private Integer minLength;
    private Integer maxLength;

    private Builder(SchemaType type) {
      this.type = Objects.requireNonNull(type, "type");
    }

    /**
     * Sets the optional description.
     *
     * @param value description, at most {@value SchemaNode#MAX_DESCRIPTION_LENGTH} characters, or
     *     {@code null}
     * @return this builder
     * @since 1.0.0
     */
    public Builder description(String value) {
      this.description =
          value == null
              ? null
              : Checks.requireBoundedText(value, "description", SchemaNode.MAX_DESCRIPTION_LENGTH);
      return this;
    }

    /**
     * Sets whether the node is required as an object property.
     *
     * @param value required flag
     * @return this builder
     * @since 1.0.0
     */
    public Builder required(boolean value) {
      this.required = value;
      return this;
    }

    /**
     * Adds one object property.
     *
     * @param name property name, non-empty and at most 128 characters
     * @param node property schema, not {@code null}
     * @return this builder
     * @throws IllegalArgumentException if the name is invalid or already present
     * @since 1.0.0
     */
    public Builder property(String name, SchemaNode node) {
      String key = Checks.requireText(name, "property name", MAX_PROPERTY_NAME_LENGTH);
      Objects.requireNonNull(node, "node");
      if (properties.containsKey(key)) {
        throw new IllegalArgumentException("duplicate property name: " + key);
      }
      if (properties.size() >= MAX_PROPERTIES) {
        throw new IllegalArgumentException(
            "an object node supports at most " + MAX_PROPERTIES + " properties");
      }
      properties.put(key, node);
      return this;
    }

    /**
     * Sets the array item schema.
     *
     * @param node item schema, not {@code null}
     * @return this builder
     * @since 1.0.0
     */
    public Builder items(SchemaNode node) {
      this.items = Objects.requireNonNull(node, "node");
      return this;
    }

    /**
     * Adds one enum value.
     *
     * @param value non-empty value, at most 256 characters
     * @return this builder
     * @since 1.0.0
     */
    public Builder enumValue(String value) {
      if (enumValues.size() >= MAX_ENUM_VALUES) {
        throw new IllegalArgumentException(
            "an enum node supports at most " + MAX_ENUM_VALUES + " values");
      }
      enumValues.add(Checks.requireText(value, "enum value", 256));
      return this;
    }

    /**
     * Sets the inclusive numeric minimum.
     *
     * @param value minimum, not {@code null}
     * @return this builder
     * @since 1.0.0
     */
    public Builder minimum(BigDecimal value) {
      this.minimum = Objects.requireNonNull(value, "value");
      return this;
    }

    /**
     * Sets the inclusive numeric maximum.
     *
     * @param value maximum, not {@code null}
     * @return this builder
     * @since 1.0.0
     */
    public Builder maximum(BigDecimal value) {
      this.maximum = Objects.requireNonNull(value, "value");
      return this;
    }

    /**
     * Sets the inclusive length minimum.
     *
     * @param value non-negative minimum
     * @return this builder
     * @since 1.0.0
     */
    public Builder minLength(int value) {
      if (value < 0) {
        throw new IllegalArgumentException("minLength must not be negative");
      }
      this.minLength = Integer.valueOf(value);
      return this;
    }

    /**
     * Sets the inclusive length maximum.
     *
     * @param value non-negative maximum
     * @return this builder
     * @since 1.0.0
     */
    public Builder maxLength(int value) {
      if (value < 0) {
        throw new IllegalArgumentException("maxLength must not be negative");
      }
      this.maxLength = Integer.valueOf(value);
      return this;
    }

    /**
     * Builds and validates the immutable node.
     *
     * @return the node, never {@code null}
     * @throws IllegalArgumentException if members do not match the node type, bounds are
     *     inconsistent, or the subtree is deeper than {@link SchemaNode#MAX_DEPTH}
     * @since 1.0.0
     */
    public SchemaNode build() {
      validateMembers();
      SchemaNode node = new SchemaNode(this);
      if (node.depth > MAX_DEPTH) {
        throw new IllegalArgumentException(
            "schema depth must be at most " + MAX_DEPTH + " (was " + node.depth + ")");
      }
      return node;
    }

    private void validateMembers() {
      boolean hasProperties = !properties.isEmpty();
      boolean hasEnum = !enumValues.isEmpty();
      boolean hasNumericBounds = minimum != null || maximum != null;
      boolean hasLengthBounds = minLength != null || maxLength != null;

      switch (type) {
        case OBJECT:
          reject(items != null, "object nodes must not have an item schema");
          reject(hasEnum, "object nodes must not have enum values");
          reject(hasNumericBounds, "object nodes must not have numeric bounds");
          reject(hasLengthBounds, "object nodes must not have length bounds");
          break;
        case ARRAY:
          reject(items == null, "array nodes require an item schema");
          reject(hasProperties, "array nodes must not have properties");
          reject(hasEnum, "array nodes must not have enum values");
          reject(hasNumericBounds, "array nodes must not have numeric bounds");
          break;
        case STRING:
          reject(items != null, "string nodes must not have an item schema");
          reject(hasProperties, "string nodes must not have properties");
          reject(hasEnum, "string nodes must not have enum values");
          reject(hasNumericBounds, "string nodes must not have numeric bounds");
          break;
        case INTEGER:
        case NUMBER:
          reject(items != null, "numeric nodes must not have an item schema");
          reject(hasProperties, "numeric nodes must not have properties");
          reject(hasEnum, "numeric nodes must not have enum values");
          reject(hasLengthBounds, "numeric nodes must not have length bounds");
          break;
        case BOOLEAN:
          reject(items != null, "boolean nodes must not have an item schema");
          reject(hasProperties, "boolean nodes must not have properties");
          reject(hasEnum, "boolean nodes must not have enum values");
          reject(hasNumericBounds, "boolean nodes must not have numeric bounds");
          reject(hasLengthBounds, "boolean nodes must not have length bounds");
          break;
        case ENUM:
          reject(items != null, "enum nodes must not have an item schema");
          reject(hasProperties, "enum nodes must not have properties");
          reject(enumValues.isEmpty(), "enum nodes require at least one value");
          reject(hasNumericBounds, "enum nodes must not have numeric bounds");
          reject(hasLengthBounds, "enum nodes must not have length bounds");
          break;
        default:
          throw new IllegalArgumentException("unsupported schema type: " + type);
      }
      if (minimum != null && maximum != null && minimum.compareTo(maximum) > 0) {
        throw new IllegalArgumentException("minimum must not exceed maximum");
      }
      if (minLength != null && maxLength != null && minLength.intValue() > maxLength.intValue()) {
        throw new IllegalArgumentException("minLength must not exceed maxLength");
      }
      if (type != SchemaType.OBJECT && hasProperties) {
        throw new IllegalArgumentException("only object nodes may have properties");
      }
      if (type != SchemaType.ARRAY && items != null) {
        throw new IllegalArgumentException("only array nodes may have an item schema");
      }
      if (type != SchemaType.ENUM && hasEnum) {
        throw new IllegalArgumentException("only enum nodes may have enum values");
      }
      if (type != SchemaType.INTEGER && type != SchemaType.NUMBER && hasNumericBounds) {
        throw new IllegalArgumentException("only numeric nodes may have numeric bounds");
      }
      if (type != SchemaType.STRING && type != SchemaType.ARRAY && hasLengthBounds) {
        throw new IllegalArgumentException("only string and array nodes may have length bounds");
      }
      if (type == SchemaType.ENUM) {
        Set<String> unique = new java.util.LinkedHashSet<String>(enumValues);
        if (unique.size() != enumValues.size()) {
          throw new IllegalArgumentException("enum values must be unique");
        }
      }
    }

    private int depth() {
      int childDepth = 0;
      if (items != null) {
        childDepth = Math.max(childDepth, items.depth);
      }
      for (SchemaNode property : properties.values()) {
        childDepth = Math.max(childDepth, property.depth);
      }
      return childDepth + 1;
    }

    private static void reject(boolean condition, String message) {
      if (condition) {
        throw new IllegalArgumentException(message);
      }
    }
  }
}
