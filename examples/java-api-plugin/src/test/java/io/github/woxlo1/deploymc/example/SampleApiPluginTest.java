package io.github.woxlo1.deploymc.example;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.api.ApiRegistration;
import io.github.woxlo1.deploymc.api.CandidateFile;
import io.github.woxlo1.deploymc.api.CapabilityState;
import io.github.woxlo1.deploymc.api.DeployMCService;
import io.github.woxlo1.deploymc.api.DeploymentOutcome;
import io.github.woxlo1.deploymc.api.DeploymentOutcomeState;
import io.github.woxlo1.deploymc.api.EventConsumer;
import io.github.woxlo1.deploymc.api.EventFilter;
import io.github.woxlo1.deploymc.api.PlatformInfo;
import io.github.woxlo1.deploymc.api.PostDeploymentHook;
import io.github.woxlo1.deploymc.api.PreDeploymentValidator;
import io.github.woxlo1.deploymc.api.ServerInfo;
import io.github.woxlo1.deploymc.api.ValidationContext;
import io.github.woxlo1.deploymc.api.ValidationResult;
import io.github.woxlo1.deploymc.api.event.DeploymentCompletedEvent;
import io.github.woxlo1.deploymc.api.schema.ConfigSchema;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SampleApiPluginTest {

  private static final PlatformInfo PLATFORM =
      new PlatformInfo("Paper", "26.3", "1.21.4", "21", "Windows 11");

  @Test
  void enableRegistersEveryExtensionAndCloseReleasesThem() {
    FakeService service = new FakeService();
    SampleApiPlugin plugin = new SampleApiPlugin(service);

    plugin.enable();
    plugin.enable();

    assertTrue(plugin.isEnabled());
    assertEquals(3, plugin.registrations().size());
    assertEquals(
        Arrays.asList(
            SampleApiPlugin.VALIDATOR_ID, SampleApiPlugin.HOOK_ID, SampleApiPlugin.SUBSCRIPTION_ID),
        service.registeredIds());
    assertEquals(Collections.singletonList("deployment.completed"), service.filteredTypes());

    plugin.close();
    plugin.close();

    assertFalse(plugin.isEnabled());
    assertTrue(plugin.registrations().isEmpty());
    assertEquals(3, service.closedRegistrations());
  }

  @Test
  void validatorBlocksYamlWithoutHeader() throws Exception {
    FakeService service = new FakeService();
    SampleApiPlugin plugin = new SampleApiPlugin(service);
    plugin.enable();

    ValidationResult result =
        service.validator.validate(
            context("config.yml", "key: value\n".getBytes(StandardCharsets.UTF_8)));

    assertTrue(result.hasErrors());
    assertEquals(1, result.findings().size());
    assertEquals(SampleApiPlugin.HEADER_MISSING_CODE, result.findings().get(0).code());
    assertEquals("config.yml", result.findings().get(0).path());
  }

  @Test
  void validatorAcceptsYamlWithHeaderAndIgnoresOtherFiles() throws Exception {
    FakeService service = new FakeService();
    SampleApiPlugin plugin = new SampleApiPlugin(service);
    plugin.enable();

    ValidationResult yaml =
        service.validator.validate(
            context("config.yml", "# header\nkey: value\n".getBytes(StandardCharsets.UTF_8)));
    ValidationResult other =
        service.validator.validate(
            context("notes.txt", "no header".getBytes(StandardCharsets.UTF_8)));

    assertFalse(yaml.hasErrors());
    assertTrue(yaml.findings().isEmpty());
    assertFalse(other.hasErrors());
  }

  @Test
  void hookRecordsTheLatestOutcome() {
    FakeService service = new FakeService();
    SampleApiPlugin plugin = new SampleApiPlugin(service);
    plugin.enable();
    DeploymentOutcome outcome =
        new DeploymentOutcome(
            "deploy-1",
            DeploymentOutcomeState.SUCCEEDED,
            Collections.singletonList("plugins/example.jar"),
            1_700_000_000_000L);

    assertNull(plugin.lastOutcome());
    service.hook.afterDeployment(outcome);

    assertSame(outcome, plugin.lastOutcome());
  }

  @Test
  void subscriptionCountsCompletedEvents() {
    FakeService service = new FakeService();
    SampleApiPlugin plugin = new SampleApiPlugin(service);
    plugin.enable();

    service.consumer.onEvent(
        DeploymentCompletedEvent.of(
            "deploy-1",
            DeploymentOutcomeState.SUCCEEDED,
            Collections.singletonList("plugins/example.jar"),
            1_700_000_000_000L));

    assertEquals(1, plugin.completedEvents());
  }

  @Test
  void attachIfAvailableHandlesAnAbsentService() {
    assertFalse(SampleApiPlugin.attachIfAvailable(() -> null).isPresent());

    FakeService service = new FakeService();
    Optional<SampleApiPlugin> attached = SampleApiPlugin.attachIfAvailable(() -> service);

    assertTrue(attached.isPresent());
    assertTrue(attached.get().isEnabled());
    attached.get().close();
  }

  private static ValidationContext context(String path, byte[] content) throws Exception {
    Map<String, String> attributes = new LinkedHashMap<String, String>();
    attributes.put("server", "test");
    return new ValidationContext(
        "deploy-1",
        PLATFORM,
        Collections.singletonList(new CandidateFile(path, content, revision(content))),
        attributes);
  }

  private static String revision(byte[] content) throws Exception {
    byte[] digest = MessageDigest.getInstance("SHA-256").digest(content);
    StringBuilder hex = new StringBuilder("sha256:");
    for (byte value : digest) {
      hex.append(String.format("%02x", value));
    }
    return hex.toString();
  }

  private static final class FakeService implements DeployMCService {

    private final List<RecordingRegistration> registrations =
        new ArrayList<RecordingRegistration>();
    private PreDeploymentValidator validator;
    private PostDeploymentHook hook;
    private EventFilter filter;
    private EventConsumer consumer;

    @Override
    public ServerInfo serverInfo() {
      Map<String, CapabilityState> capabilities = new LinkedHashMap<String, CapabilityState>();
      capabilities.put("deployments", CapabilityState.AVAILABLE);
      return new ServerInfo("0.1.0-SNAPSHOT", "v1", PLATFORM, capabilities);
    }

    @Override
    public String javaApiVersion() {
      return "1.0.0";
    }

    @Override
    public ApiRegistration registerPreDeploymentValidator(
        String id, PreDeploymentValidator validator) {
      this.validator = validator;
      return record(id);
    }

    @Override
    public ApiRegistration registerPostDeploymentHook(String id, PostDeploymentHook hook) {
      this.hook = hook;
      return record(id);
    }

    @Override
    public ApiRegistration registerConfigSchema(ConfigSchema schema) {
      return record(schema.id());
    }

    @Override
    public ApiRegistration subscribe(String id, EventFilter filter, EventConsumer consumer) {
      this.filter = filter;
      this.consumer = consumer;
      return record(id);
    }

    private ApiRegistration record(String id) {
      RecordingRegistration registration = new RecordingRegistration(id);
      registrations.add(registration);
      return registration;
    }

    List<String> registeredIds() {
      List<String> ids = new ArrayList<String>();
      for (RecordingRegistration registration : registrations) {
        ids.add(registration.id());
      }
      return ids;
    }

    List<String> filteredTypes() {
      List<String> types = new ArrayList<String>();
      if (filter.accepts(
          DeploymentCompletedEvent.of(
              "d", DeploymentOutcomeState.SUCCEEDED, Collections.<String>emptyList(), 0L))) {
        types.add("deployment.completed");
      }
      return types;
    }

    int closedRegistrations() {
      int closed = 0;
      for (RecordingRegistration registration : registrations) {
        if (!registration.isActive()) {
          closed += 1;
        }
      }
      return closed;
    }
  }

  private static final class RecordingRegistration implements ApiRegistration {

    private final String id;
    private boolean active = true;

    RecordingRegistration(String id) {
      this.id = id;
    }

    @Override
    public String id() {
      return id;
    }

    @Override
    public boolean isActive() {
      return active;
    }

    @Override
    public void close() {
      active = false;
    }
  }
}
