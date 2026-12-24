package io.github.woxlo1.deploymc.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.core.audit.AuditConfig;
import io.github.woxlo1.deploymc.core.audit.AuditPage;
import io.github.woxlo1.deploymc.core.audit.AuditRecord;
import io.github.woxlo1.deploymc.core.audit.AuditStore;
import io.github.woxlo1.deploymc.core.auth.Identity;
import io.github.woxlo1.deploymc.core.config.ConfigException;
import io.github.woxlo1.deploymc.core.config.ConfigYamlParser;
import io.github.woxlo1.deploymc.core.config.YamlValue;
import io.github.woxlo1.deploymc.core.rbac.RbacEvaluator;
import io.github.woxlo1.deploymc.core.webhook.SendResult;
import io.github.woxlo1.deploymc.core.webhook.WebhookDeliveryStore;
import io.github.woxlo1.deploymc.core.webhook.WebhookDispatcher;
import io.github.woxlo1.deploymc.core.webhook.WebhookRegistrationStore;
import io.github.woxlo1.deploymc.core.webhook.WebhookRetryPolicy;
import io.github.woxlo1.deploymc.core.webhook.WebhookSender;
import io.github.woxlo1.deploymc.core.webhook.WebhookTarget;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WebhookApiHandlerTest {

  private static final Identity ACTOR =
      new Identity("owner", "owner", "cloudflare-access", false, Collections.<String>emptyList());
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-12T00:00:00Z"), ZoneOffset.UTC);
  private static final String TARGET = "http://127.0.0.1:9/hook";

  @TempDir Path tempDir;

  private WebhookRegistrationStore registrations;
  private WebhookDeliveryStore deliveries;
  private AuditStore auditStore;
  private FakeSender sender;
  private WebhookApiHandler handler;

  @BeforeEach
  void setUp() throws Exception {
    registrations = WebhookRegistrationStore.load(tempDir.resolve("webhooks.d"));
    deliveries = WebhookDeliveryStore.load(tempDir.resolve("deliveries.d"));
    auditStore =
        AuditStore.open(
            tempDir.resolve("audit"),
            AuditConfig.of("audit", 1024L * 1024L, 365, AuditConfig.FsyncPolicy.RECORD, 1),
            Clock.systemUTC());
    sender = new FakeSender();
    RbacEvaluator rbac = RbacTestSupport.permitAll();
    WebhookDispatcher dispatcher =
        new WebhookDispatcher(sender, deliveries, CLOCK, new WebhookRetryPolicy(), true, 16);
    handler =
        new WebhookApiHandler(
            registrations,
            deliveries,
            dispatcher,
            rbac,
            AuditRecorder.of(auditStore, rbac),
            Locale.ENGLISH,
            CLOCK);
  }

  @AfterEach
  void tearDown() throws Exception {
    if (auditStore != null) {
      auditStore.close();
    }
  }

  @Test
  void requiresAuthentication() throws Exception {
    HttpResponse response =
        handler.handle(request(null, "GET", WebhookApiHandler.PREFIX, "", null));

    assertEquals(401, response.status());
    assertEquals("auth.required", code(response));
  }

  @Test
  void deniesWithoutTheManagePermission() throws Exception {
    RbacEvaluator rbac = RbacTestSupport.permitting("files.read");
    WebhookApiHandler denied =
        new WebhookApiHandler(
            registrations,
            deliveries,
            new WebhookDispatcher(sender, deliveries, CLOCK),
            rbac,
            AuditRecorder.of(auditStore, rbac),
            Locale.ENGLISH,
            CLOCK);

    HttpResponse response =
        denied.handle(request(ACTOR, "GET", WebhookApiHandler.PREFIX, "", null));

    assertEquals(403, response.status());
    assertEquals("rbac.denied", code(response));
  }

  @Test
  void createsAndListsWithoutLeakingTheSecret() throws Exception {
    HttpResponse created = create("[\"deployment.state\"]", true);

    assertEquals(201, created.status());
    assertEquals(WebhookApiHandler.PREFIX + "/" + idOf(created), header(created, "location"));
    YamlValue body = parse(created);
    String secret = (String) body.get("secret").raw();
    assertTrue(secret.matches("^[0-9a-f]{64}$"));
    assertFalse(body.entries().containsKey("target"));
    assertEquals(1, registrations.list().size());

    HttpResponse listed = handler.handle(request(ACTOR, "GET", WebhookApiHandler.PREFIX, "", null));
    assertEquals(200, listed.status());
    String listing = new String(listed.body(), StandardCharsets.UTF_8);
    assertFalse(listing.contains("secret"));
    assertFalse(listing.contains(secret));
    assertEquals(1, parse(listed).get("items").items().size());
    assertEquals(idOf(created), parse(listed).get("items").items().get(0).get("id").raw());
  }

  @Test
  void rejectsAnInvalidTarget() throws Exception {
    HttpResponse response =
        post("{\"url\":\"ftp://example.invalid/hook\",\"events\":[\"file.changed\"]}");

    assertEquals(422, response.status());
    assertEquals("webhooks.invalid-target", code(response));
  }

  @Test
  void deletesAndRejectsUnknownIds() throws Exception {
    String id = idOf(create("[\"file.changed\"]", true));

    HttpResponse deleted =
        handler.handle(request(ACTOR, "DELETE", WebhookApiHandler.PREFIX + "/" + id, "", null));
    assertEquals(204, deleted.status(), new String(deleted.body(), StandardCharsets.UTF_8));
    assertTrue(registrations.list().isEmpty());

    HttpResponse unknown =
        handler.handle(request(ACTOR, "DELETE", WebhookApiHandler.PREFIX + "/" + id, "", null));
    assertEquals(404, unknown.status());
    assertEquals("webhooks.not-found", code(unknown));
  }

  @Test
  void sendsATestEventAndListsTheDelivery() throws Exception {
    String id = idOf(create("[\"deployment.state\"]", true));

    HttpResponse tested =
        handler.handle(
            request(ACTOR, "POST", WebhookApiHandler.PREFIX + "/" + id + "/test", "", new byte[0]));
    assertEquals(200, tested.status(), new String(tested.body(), StandardCharsets.UTF_8));
    YamlValue result = parse(tested);
    assertEquals("DELIVERED", result.get("state").raw());
    assertEquals(1L, result.get("attempts").raw());
    assertEquals(204L, result.get("lastStatusCode").raw());
    assertEquals(1, sender.calls);

    HttpResponse page =
        handler.handle(
            request(
                ACTOR,
                "GET",
                WebhookApiHandler.PREFIX + "/" + id + "/deliveries",
                "limit=10",
                null));
    assertEquals(200, page.status());
    assertEquals(1, parse(page).get("items").items().size());
    assertNull(parse(page).get("nextCursor").raw());
    assertFalse(new String(page.body(), StandardCharsets.UTF_8).contains("secret"));
  }

  @Test
  void paginatesRegistrationsWithABoundCursor() throws Exception {
    List<String> ids = new ArrayList<String>();
    for (int index = 0; index < 3; index++) {
      ids.add(idOf(create("[\"file.changed\"]", true)));
    }

    HttpResponse first =
        handler.handle(request(ACTOR, "GET", WebhookApiHandler.PREFIX, "limit=2", null));
    assertEquals(200, first.status());
    YamlValue firstPage = parse(first);
    assertEquals(2, firstPage.get("items").items().size());
    assertEquals(3L, firstPage.get("total").raw());
    String cursor = (String) firstPage.get("nextCursor").raw();
    assertNotNull(cursor);

    HttpResponse second =
        handler.handle(
            request(ACTOR, "GET", WebhookApiHandler.PREFIX, "limit=2&cursor=" + cursor, null));
    assertEquals(200, second.status());
    YamlValue secondPage = parse(second);
    assertEquals(1, secondPage.get("items").items().size());
    assertNull(secondPage.get("nextCursor").raw());

    HttpResponse tampered =
        handler.handle(request(ACTOR, "GET", WebhookApiHandler.PREFIX, "limit=2&cursor=bad", null));
    assertEquals(400, tampered.status());
    assertEquals("request.invalid-cursor", code(tampered));
  }

  @Test
  void auditsMutationsWithoutRecordingTheSecretOrTheTarget() throws Exception {
    HttpResponse created = create("[\"deployment.state\"]", true);
    String id = idOf(created);
    String secret = (String) parse(created).get("secret").raw();
    handler.handle(
        request(ACTOR, "POST", WebhookApiHandler.PREFIX + "/" + id + "/test", "", new byte[0]));

    AuditPage register = auditStore.query(Collections.singletonMap("action", "webhooks.register"));
    assertTrue(register.total() >= 2);
    for (AuditRecord record : register.items()) {
      assertFalse(record.canonicalJson().contains(secret));
      assertFalse(record.canonicalJson().contains(TARGET));
    }
    AuditPage deliver = auditStore.query(Collections.singletonMap("action", "webhooks.deliver"));
    assertTrue(deliver.total() >= 2);
    for (AuditRecord record : deliver.items()) {
      assertFalse(record.canonicalJson().contains(secret));
    }
  }

  private HttpResponse create(String events, boolean enabled) throws Exception {
    return post(
        "{\"url\":\"" + TARGET + "\",\"events\":" + events + ",\"enabled\":" + enabled + "}");
  }

  private HttpResponse post(String body) throws Exception {
    return handler.handle(
        request(
            ACTOR, "POST", WebhookApiHandler.PREFIX, "", body.getBytes(StandardCharsets.UTF_8)));
  }

  private static String idOf(HttpResponse response) throws ConfigException {
    assertEquals(201, response.status(), new String(response.body(), StandardCharsets.UTF_8));
    return (String) parse(response).get("id").raw();
  }

  private static String code(HttpResponse response) throws ConfigException {
    return (String) parse(response).get("code").raw();
  }

  private static HttpRequest request(
      Identity identity, String method, String path, String query, byte[] body) {
    Map<String, List<String>> headers = new LinkedHashMap<String, List<String>>();
    headers.put("accept-language", Arrays.asList("en"));
    return new HttpRequest(
        "req-00000001", method, path, query, headers, body == null ? new byte[0] : body, identity);
  }

  private static YamlValue parse(HttpResponse response) throws ConfigException {
    return ConfigYamlParser.parseSingleDocument(
        new String(response.body(), StandardCharsets.UTF_8));
  }

  private static String header(HttpResponse response, String name) {
    List<String> values = response.headers().get(name);
    return values == null || values.isEmpty() ? null : values.get(0);
  }

  private static final class FakeSender implements WebhookSender {

    private int calls;

    @Override
    public SendResult send(WebhookTarget target, byte[] body, int timeoutMillis) {
      calls++;
      return SendResult.delivered(204);
    }
  }
}
