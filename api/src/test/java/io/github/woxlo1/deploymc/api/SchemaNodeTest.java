package io.github.woxlo1.deploymc.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.api.schema.SchemaNode;
import io.github.woxlo1.deploymc.api.schema.SchemaType;
import java.math.BigDecimal;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class SchemaNodeTest {

  @Test
  void objectPropertiesAreOrderedAndUnmodifiable() {
    SchemaNode node =
        SchemaNode.builder(SchemaType.OBJECT)
            .description("Example configuration")
            .property("name", SchemaNode.builder(SchemaType.STRING).required(true).build())
            .property("enabled", SchemaNode.builder(SchemaType.BOOLEAN).build())
            .build();

    assertEquals(
        Arrays.asList("name", "enabled"),
        new java.util.ArrayList<String>(node.properties().keySet()));
    assertEquals("Example configuration", node.description());
    assertTrue(node.properties().get("name").required());
    assertThrows(
        UnsupportedOperationException.class,
        () -> node.properties().put("other", SchemaNode.builder(SchemaType.STRING).build()));
  }

  @Test
  void rejectsDuplicatePropertyNamesAndTypeMismatches() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            SchemaNode.builder(SchemaType.OBJECT)
                .property("name", SchemaNode.builder(SchemaType.STRING).build())
                .property("name", SchemaNode.builder(SchemaType.STRING).build()));
    assertThrows(
        IllegalArgumentException.class, () -> SchemaNode.builder(SchemaType.ARRAY).build());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            SchemaNode.builder(SchemaType.STRING)
                .items(SchemaNode.builder(SchemaType.STRING).build())
                .build());
    assertThrows(
        IllegalArgumentException.class,
        () -> SchemaNode.builder(SchemaType.BOOLEAN).enumValue("true").build());
    assertThrows(
        IllegalArgumentException.class,
        () -> SchemaNode.builder(SchemaType.OBJECT).minLength(1).build());
  }

  @Test
  void enforcesTheDepthBound() {
    SchemaNode node = SchemaNode.builder(SchemaType.STRING).build();
    for (int depth = 1; depth < SchemaNode.MAX_DEPTH; depth++) {
      node = SchemaNode.builder(SchemaType.ARRAY).items(node).build();
    }
    assertEquals(SchemaNode.MAX_DEPTH, node.depth());

    SchemaNode tooDeep = node;
    assertThrows(
        IllegalArgumentException.class,
        () -> SchemaNode.builder(SchemaType.ARRAY).items(tooDeep).build());
  }

  @Test
  void enumValuesAreRequiredUniqueAndUnmodifiable() {
    SchemaNode node = SchemaNode.builder(SchemaType.ENUM).enumValue("one").enumValue("two").build();

    assertEquals(Arrays.asList("one", "two"), node.enumValues());
    assertThrows(UnsupportedOperationException.class, () -> node.enumValues().add("three"));
    assertThrows(
        IllegalArgumentException.class,
        () -> SchemaNode.builder(SchemaType.ENUM).enumValue("one").enumValue("one").build());
    assertThrows(IllegalArgumentException.class, () -> SchemaNode.builder(SchemaType.ENUM).build());
  }

  @Test
  void validatesNumericAndLengthBounds() {
    SchemaNode numeric =
        SchemaNode.builder(SchemaType.INTEGER)
            .minimum(BigDecimal.ONE)
            .maximum(BigDecimal.TEN)
            .build();
    assertEquals(BigDecimal.ONE, numeric.minimum());
    assertEquals(BigDecimal.TEN, numeric.maximum());

    assertThrows(
        IllegalArgumentException.class,
        () ->
            SchemaNode.builder(SchemaType.NUMBER)
                .minimum(BigDecimal.TEN)
                .maximum(BigDecimal.ONE)
                .build());
    assertThrows(
        IllegalArgumentException.class,
        () -> SchemaNode.builder(SchemaType.STRING).minLength(5).maxLength(2).build());
    assertThrows(
        IllegalArgumentException.class, () -> SchemaNode.builder(SchemaType.STRING).minLength(-1));
  }

  @Test
  void equalityUsesTheWholeTree() {
    SchemaNode first =
        SchemaNode.builder(SchemaType.OBJECT)
            .property("name", SchemaNode.builder(SchemaType.STRING).build())
            .build();
    SchemaNode second =
        SchemaNode.builder(SchemaType.OBJECT)
            .property("name", SchemaNode.builder(SchemaType.STRING).build())
            .build();
    SchemaNode third =
        SchemaNode.builder(SchemaType.OBJECT)
            .property("name", SchemaNode.builder(SchemaType.STRING).required(true).build())
            .build();

    assertEquals(first, second);
    assertEquals(first.hashCode(), second.hashCode());
    assertEquals(false, first.equals(third));
  }
}
