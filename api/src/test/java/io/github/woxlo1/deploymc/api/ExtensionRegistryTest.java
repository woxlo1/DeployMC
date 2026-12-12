package io.github.woxlo1.deploymc.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.api.internal.ExtensionRegistry;
import io.github.woxlo1.deploymc.api.schema.ConfigSchema;
import io.github.woxlo1.deploymc.api.schema.SchemaNode;
import io.github.woxlo1.deploymc.api.schema.SchemaType;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import org.junit.jupiter.api.Test;

class ExtensionRegistryTest {

  private static final SchemaNode ROOT = SchemaNode.builder(SchemaType.OBJECT).build();

  @Test
  void exposesServerInfoAndApiVersion() {
    ServerInfo info = TestSupport.serverInfo();
    ExtensionRegistry registry = new ExtensionRegistry(info, "1.0.0");

    assertSame(info, registry.serverInfo());
    assertEquals("1.0.0", registry.javaApiVersion());
  }

  @Test
  void rejectsDuplicateIdsPerKindAndAllowsReuseAfterClose() {
    ExtensionRegistry registry = new ExtensionRegistry(TestSupport.serverInfo(), "1.0.0");
    ApiRegistration first =
        registry.registerPreDeploymentValidator(
            "example_plugin_check", context -> ValidationResult.ok());

    assertThrows(
        IllegalArgumentException.class,
        () ->
            registry.registerPreDeploymentValidator(
                "example_plugin_check", context -> ValidationResult.ok()));

    first.close();
    ApiRegistration second =
        registry.registerPreDeploymentValidator(
            "example_plugin_check", context -> ValidationResult.ok());
    assertTrue(second.isActive());
  }

  @Test
  void allowsTheSameIdInDifferentKinds() {
    ExtensionRegistry registry = new ExtensionRegistry(TestSupport.serverInfo(), "1.0.0");

    ApiRegistration validator =
        registry.registerPreDeploymentValidator(
            "example_plugin_shared", context -> ValidationResult.ok());
    ApiRegistration hook =
        registry.registerPostDeploymentHook("example_plugin_shared", outcome -> {});
    ApiRegistration subscription =
        registry.subscribe("example_plugin_shared", EventFilter.all(), event -> {});

    assertTrue(validator.isActive());
    assertTrue(hook.isActive());
    assertTrue(subscription.isActive());
  }

  @Test
  void enforcesEveryRegistrationBoundWithoutEviction() {
    assertBound(
        ExtensionRegistry.MAX_VALIDATORS,
        registry ->
            index ->
                registry.registerPreDeploymentValidator(
                    "validator-" + index, context -> ValidationResult.ok()));
    assertBound(
        ExtensionRegistry.MAX_HOOKS,
        registry -> index -> registry.registerPostDeploymentHook("hook-" + index, outcome -> {}));
    assertBound(
        ExtensionRegistry.MAX_SCHEMAS,
        registry -> index -> registry.registerConfigSchema(new SimpleSchema("schema-" + index)));
    assertBound(
        ExtensionRegistry.MAX_SUBSCRIPTIONS,
        registry ->
            index -> registry.subscribe("subscription-" + index, EventFilter.all(), event -> {}));
  }

  @Test
  void closeIsIdempotentAndInvalidatesHandles() {
    ExtensionRegistry registry = new ExtensionRegistry(TestSupport.serverInfo(), "1.0.0");
    ApiRegistration handle =
        registry.registerPreDeploymentValidator(
            "example_plugin_check", context -> ValidationResult.ok());
    assertTrue(handle.isActive());

    handle.close();
    handle.close();
    assertFalse(handle.isActive());

    registry.close();
    registry.close();
    assertThrows(
        IllegalStateException.class,
        () ->
            registry.registerPreDeploymentValidator(
                "example_plugin_other", context -> ValidationResult.ok()));
  }

  @Test
  void serviceCloseInvalidatesRemainingHandles() {
    ExtensionRegistry registry = new ExtensionRegistry(TestSupport.serverInfo(), "1.0.0");
    ApiRegistration handle =
        registry.subscribe("example_plugin_events", EventFilter.all(), event -> {});

    registry.close();

    assertFalse(handle.isActive());
    assertEquals("example_plugin_events", handle.id());
  }

  @Test
  void rejectsInvalidIds() {
    ExtensionRegistry registry = new ExtensionRegistry(TestSupport.serverInfo(), "1.0.0");
    StringBuilder tooLong = new StringBuilder();
    for (int index = 0; index < ApiRegistration.MAX_ID_LENGTH + 1; index++) {
      tooLong.append('a');
    }

    assertThrows(
        NullPointerException.class,
        () -> registry.registerPreDeploymentValidator(null, context -> ValidationResult.ok()));
    assertThrows(
        IllegalArgumentException.class,
        () -> registry.registerPreDeploymentValidator(" ", context -> ValidationResult.ok()));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            registry.registerPreDeploymentValidator(
                tooLong.toString(), context -> ValidationResult.ok()));
  }

  @Test
  void rejectsNullExtensionsAndSchemaRoots() {
    ExtensionRegistry registry = new ExtensionRegistry(TestSupport.serverInfo(), "1.0.0");

    assertThrows(
        NullPointerException.class,
        () -> registry.registerPreDeploymentValidator("example_plugin_check", null));
    assertThrows(
        NullPointerException.class,
        () -> registry.registerPostDeploymentHook("example_plugin_hook", null));
    assertThrows(NullPointerException.class, () -> registry.registerConfigSchema(null));
    assertThrows(
        IllegalArgumentException.class,
        () -> registry.registerConfigSchema(new SimpleSchema("example_plugin_schema", null)));
    assertThrows(
        NullPointerException.class,
        () -> registry.subscribe("example_plugin_events", null, event -> {}));
    assertThrows(
        NullPointerException.class,
        () -> registry.subscribe("example_plugin_events", EventFilter.all(), null));
  }

  private static void assertBound(
      int maximum,
      java.util.function.Function<ExtensionRegistry, IntFunction<ApiRegistration>> factory) {
    ExtensionRegistry registry = new ExtensionRegistry(TestSupport.serverInfo(), "1.0.0");
    IntFunction<ApiRegistration> registration = factory.apply(registry);
    List<ApiRegistration> handles = new ArrayList<ApiRegistration>();
    for (int index = 0; index < maximum; index++) {
      handles.add(registration.apply(index));
    }

    assertThrows(IllegalStateException.class, () -> registration.apply(maximum));

    handles.get(0).close();
    assertNotNull(registration.apply(maximum));
  }

  private static final class SimpleSchema implements ConfigSchema {

    private final String id;
    private final SchemaNode root;

    SimpleSchema(String id) {
      this(id, ROOT);
    }

    SimpleSchema(String id, SchemaNode root) {
      this.id = id;
      this.root = root;
    }

    @Override
    public String id() {
      return id;
    }

    @Override
    public SchemaNode root() {
      return root;
    }
  }
}
