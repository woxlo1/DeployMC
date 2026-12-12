package io.github.woxlo1.deploymc.transport;

import io.github.woxlo1.deploymc.core.audit.AuditActions;
import io.github.woxlo1.deploymc.core.audit.AuditException;
import io.github.woxlo1.deploymc.core.audit.AuditJson;
import io.github.woxlo1.deploymc.core.audit.AuditRecord;
import io.github.woxlo1.deploymc.core.audit.AuditResult;
import io.github.woxlo1.deploymc.core.audit.AuditTarget;
import io.github.woxlo1.deploymc.core.config.YamlValue;
import io.github.woxlo1.deploymc.core.rbac.RbacEvaluator;
import io.github.woxlo1.deploymc.core.webhook.WebhookDelivery;
import io.github.woxlo1.deploymc.core.webhook.WebhookDeliveryLog;
import io.github.woxlo1.deploymc.core.webhook.WebhookDeliveryLogException;
import io.github.woxlo1.deploymc.core.webhook.WebhookDeliveryPage;
import io.github.woxlo1.deploymc.core.webhook.WebhookDeliveryQuery;
import io.github.woxlo1.deploymc.core.webhook.WebhookDeliveryStore;
import io.github.woxlo1.deploymc.core.webhook.WebhookDispatchException;
import io.github.woxlo1.deploymc.core.webhook.WebhookDispatcher;
import io.github.woxlo1.deploymc.core.webhook.WebhookEvent;
import io.github.woxlo1.deploymc.core.webhook.WebhookEventType;
import io.github.woxlo1.deploymc.core.webhook.WebhookRegistration;
import io.github.woxlo1.deploymc.core.webhook.WebhookRegistrationStore;
import io.github.woxlo1.deploymc.core.webhook.WebhookRegistrationStoreException;
import io.github.woxlo1.deploymc.core.webhook.WebhookTarget;
import io.github.woxlo1.deploymc.core.webhook.WebhookTargetException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Authenticated webhook management boundary.
 *
 * <p>Every route requires {@code webhooks.manage}. Registration summaries never include the signing
 * secret: it is generated for one create request and returned exactly once in that 201 response.
 * Mutation audit records carry only bounded ids, never the target URL or the secret.
 */
public final class WebhookApiHandler implements HttpHandler {

  public static final String PREFIX = "/api/v1/webhooks";
  public static final String PERMISSION = "webhooks.manage";

  private static final Pattern WEBHOOK_ID = Pattern.compile("^wh_[0-9a-z]{26}$");
  private static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyz";
  private static final String CURSOR_SCOPE = "webhooks";
  private static final int DEFAULT_LIMIT = 50;
  private static final int MAX_LIMIT = 500;
  private static final int MAX_CURSOR_LENGTH = 512;
  private static final int MAX_QUERY_LENGTH = 8192;
  private static final int MAX_QUERY_PAIRS = 32;
  private static final int MAX_BODY_BYTES = 16 * 1024;

  /** Stable list order: newest created time first, then ascending opaque id. */
  private static final Comparator<WebhookRegistration> NEWEST_FIRST =
      new Comparator<WebhookRegistration>() {
        @Override
        public int compare(WebhookRegistration first, WebhookRegistration second) {
          int byCreated = second.createdAt().compareTo(first.createdAt());
          return byCreated != 0 ? byCreated : first.id().compareTo(second.id());
        }
      };

  private final WebhookRegistrationStore registrations;
  private final WebhookDeliveryLog deliveryLog;
  private final WebhookDispatcher dispatcher;
  private final RbacEvaluator rbac;
  private final AuditRecorder audit;
  private final Locale defaultLocale;
  private final Clock clock;
  private final SecureRandom random = new SecureRandom();

  public WebhookApiHandler(
      WebhookRegistrationStore registrations,
      WebhookDeliveryStore deliveries,
      WebhookDispatcher dispatcher,
      RbacEvaluator rbac,
      AuditRecorder audit,
      Locale defaultLocale,
      Clock clock) {
    this.registrations = Objects.requireNonNull(registrations, "registrations");
    this.deliveryLog = new WebhookDeliveryLog(Objects.requireNonNull(deliveries, "deliveries"));
    this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher");
    this.rbac = Objects.requireNonNull(rbac, "rbac");
    this.audit = Objects.requireNonNull(audit, "audit");
    this.defaultLocale = Objects.requireNonNull(defaultLocale, "defaultLocale");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  @Override
  public HttpResponse handle(HttpRequest request) throws Exception {
    Objects.requireNonNull(request, "request");
    TransportMessages messages = TransportMessages.of(negotiateLocale(request));
    String method = request.method().toUpperCase(Locale.ROOT);
    String path = request.path();
    if (!isWebhookPath(path)) {
      return problem(
          request,
          messages,
          404,
          "request.invalid",
          MessageKeys.REQUEST_INVALID_TITLE,
          MessageKeys.REQUEST_INVALID_DETAIL,
          false);
    }
    if (request.context().identity() == null) {
      return problem(
          request,
          messages,
          401,
          "auth.required",
          MessageKeys.AUTH_REQUIRED_TITLE,
          MessageKeys.AUTH_REQUIRED_DETAIL,
          false);
    }
    if (!allowed(request)) {
      return TransportProblems.authorizationDenied(request.id(), messages);
    }
    if (PREFIX.equals(path) || (PREFIX + "/").equals(path)) {
      if ("GET".equals(method)) {
        return list(request, messages);
      }
      if ("POST".equals(method)) {
        return create(request, messages);
      }
      return methodNotAllowed(request, messages, "GET, POST");
    }
    String rest = path.substring(PREFIX.length() + 1);
    int slash = rest.indexOf('/');
    String id = slash < 0 ? rest : rest.substring(0, slash);
    String suffix = slash < 0 ? "" : rest.substring(slash);
    if ("/".equals(suffix)) {
      suffix = "";
    }
    if (!WEBHOOK_ID.matcher(id).matches()) {
      return notFound(request, messages);
    }
    if (suffix.isEmpty()) {
      if ("DELETE".equals(method)) {
        return delete(request, messages, id);
      }
      return methodNotAllowed(request, messages, "DELETE");
    }
    if ("/test".equals(suffix)) {
      if ("POST".equals(method)) {
        return test(request, messages, id);
      }
      return methodNotAllowed(request, messages, "POST");
    }
    if ("/deliveries".equals(suffix)) {
      if ("GET".equals(method)) {
        return deliveries(request, messages, id);
      }
      return methodNotAllowed(request, messages, "GET");
    }
    return notFound(request, messages);
  }

  private HttpResponse list(HttpRequest request, TransportMessages messages) {
    int limit;
    int offset = 0;
    try {
      Map<String, String> query = query(request.query());
      rejectUnknown(query, "cursor", "limit");
      limit = intQuery(query, "limit", DEFAULT_LIMIT, 1, MAX_LIMIT);
      String cursor = optionalQuery(query, "cursor", MAX_CURSOR_LENGTH);
      if (cursor != null) {
        offset = decodeCursor(cursor, limit);
      }
    } catch (RequestProblem invalid) {
      return requestProblem(request, messages, invalid);
    }
    List<WebhookRegistration> records = new ArrayList<WebhookRegistration>(registrations.list());
    Collections.sort(records, NEWEST_FIRST);
    int total = records.size();
    int start = (int) Math.min((long) total, (long) offset);
    int end = (int) Math.min((long) total, (long) offset + (long) limit);
    List<Object> items = new ArrayList<Object>();
    for (WebhookRegistration registration : records.subList(start, end)) {
      items.add(summaryValues(registration));
    }
    String nextCursor = end < total ? encodeCursor(limit, end) : null;
    Map<String, Object> body = new LinkedHashMap<String, Object>();
    body.put("items", items);
    body.put("nextCursor", nextCursor);
    body.put("total", Integer.valueOf(total));
    return HttpResponse.json(200, AuditJson.canonical(body));
  }

  private HttpResponse create(HttpRequest request, TransportMessages messages) {
    String url;
    Set<WebhookEventType> events;
    boolean enabled;
    try {
      YamlValue body = RequestJson.parse(request.body(), MAX_BODY_BYTES);
      RequestJson.rejectUnknownFields(body, "url", "events", "enabled");
      RequestJson.requireFields(body, "url", "events");
      url = RequestJson.requiredString(body, "url", WebhookTarget.MAX_URL_LENGTH);
      enabled = RequestJson.optionalBoolean(body, "enabled", true);
      events = eventSet(body.get("events"));
    } catch (RequestProblem invalid) {
      return requestProblem(request, messages, invalid);
    }
    try {
      WebhookTarget.parse(url);
    } catch (WebhookTargetException rejected) {
      return problem(
          request,
          messages,
          422,
          "webhooks.invalid-target",
          MessageKeys.WEBHOOKS_INVALID_TARGET_TITLE,
          MessageKeys.WEBHOOKS_INVALID_TARGET_DETAIL,
          false);
    }
    String id = randomId("wh_");
    byte[] secret = WebhookRegistration.generateSecret();
    Instant now = clock.instant();
    WebhookRegistration registration;
    try {
      registration = WebhookRegistration.create(id, url, events, enabled, now, now, secret);
    } catch (IllegalArgumentException invalid) {
      return problem(
          request,
          messages,
          400,
          "request.invalid",
          MessageKeys.REQUEST_INVALID_TITLE,
          MessageKeys.REQUEST_INVALID_DETAIL,
          false);
    }
    Map<String, Object> details = new LinkedHashMap<String, Object>();
    details.put("webhook-id", id);
    details.put("event-count", Integer.valueOf(events.size()));
    AuditRecord pending;
    try {
      pending = audit.begin(request, AuditActions.WEBHOOKS_REGISTER, target(id), details);
    } catch (AuditException failure) {
      return auditProblem(request, messages, failure);
    }
    try {
      registrations.write(registration);
    } catch (WebhookRegistrationStoreException failure) {
      completeQuietly(pending, AuditResult.FAILED, "store-write-failed");
      return registrationStoreProblem(request, messages, failure);
    }
    try {
      audit.complete(pending, AuditResult.SUCCESS, null);
    } catch (AuditException failure) {
      return auditProblem(request, messages, failure);
    }
    Map<String, Object> values = summaryValues(registration);
    values.put("secret", hex(secret));
    return HttpResponse.json(201, AuditJson.canonical(values))
        .withHeader("Location", PREFIX + "/" + id);
  }

  private HttpResponse delete(HttpRequest request, TransportMessages messages, String id) {
    WebhookRegistration registration = find(id);
    if (registration == null) {
      return notFound(request, messages);
    }
    Map<String, Object> details = new LinkedHashMap<String, Object>();
    details.put("webhook-id", id);
    AuditRecord pending;
    try {
      pending = audit.begin(request, AuditActions.WEBHOOKS_REGISTER, target(id), details);
    } catch (AuditException failure) {
      return auditProblem(request, messages, failure);
    }
    try {
      registrations.delete(id);
    } catch (WebhookRegistrationStoreException failure) {
      completeQuietly(pending, AuditResult.FAILED, "store-delete-failed");
      return registrationStoreProblem(request, messages, failure);
    }
    try {
      audit.complete(pending, AuditResult.SUCCESS, null);
    } catch (AuditException failure) {
      return auditProblem(request, messages, failure);
    }
    return HttpResponse.status(204);
  }

  private HttpResponse test(HttpRequest request, TransportMessages messages, String id) {
    WebhookRegistration registration = find(id);
    if (registration == null) {
      return notFound(request, messages);
    }
    if (!registration.enabled()) {
      return problem(
          request,
          messages,
          409,
          "webhooks.disabled",
          MessageKeys.WEBHOOKS_DISABLED_TITLE,
          MessageKeys.WEBHOOKS_DISABLED_DETAIL,
          false);
    }
    Instant now = clock.instant();
    WebhookEvent event;
    try {
      event = testEvent(registration, now);
    } catch (IllegalArgumentException invalid) {
      return problem(
          request,
          messages,
          500,
          "server.internal",
          MessageKeys.SERVER_INTERNAL_TITLE,
          MessageKeys.SERVER_INTERNAL_DETAIL,
          false);
    }
    String deliveryId = randomId("dlv_");
    Map<String, Object> details = new LinkedHashMap<String, Object>();
    details.put("webhook-id", id);
    details.put("delivery-id", deliveryId);
    details.put("event-type", event.type().code());
    AuditRecord pending;
    try {
      pending = audit.begin(request, AuditActions.WEBHOOKS_DELIVER, target(id), details);
    } catch (AuditException failure) {
      return auditProblem(request, messages, failure);
    }
    WebhookDelivery delivery;
    try {
      delivery = dispatcher.dispatch(registration, event, deliveryId);
    } catch (WebhookDispatchException failure) {
      completeQuietly(
          pending, AuditResult.FAILED, failure.reason().name().toLowerCase(Locale.ROOT));
      return dispatchProblem(request, messages, failure);
    } catch (RuntimeException failure) {
      completeQuietly(pending, AuditResult.FAILED, "dispatch-failed");
      return problem(
          request,
          messages,
          500,
          "server.internal",
          MessageKeys.SERVER_INTERNAL_TITLE,
          MessageKeys.SERVER_INTERNAL_DETAIL,
          false);
    }
    AuditResult result =
        delivery.state() == WebhookDelivery.State.DELIVERED
            ? AuditResult.SUCCESS
            : AuditResult.FAILED;
    try {
      audit.complete(
          pending,
          result,
          result == AuditResult.SUCCESS ? null : "delivery-" + delivery.state().name());
    } catch (AuditException failure) {
      return auditProblem(request, messages, failure);
    }
    return HttpResponse.json(200, AuditJson.canonical(deliveryValues(delivery)));
  }

  private HttpResponse deliveries(HttpRequest request, TransportMessages messages, String id) {
    if (find(id) == null) {
      return notFound(request, messages);
    }
    int limit;
    String cursor;
    try {
      Map<String, String> query = query(request.query());
      rejectUnknown(query, "cursor", "limit");
      limit = intQuery(query, "limit", DEFAULT_LIMIT, 1, WebhookDeliveryQuery.MAX_LIMIT);
      cursor = optionalQuery(query, "cursor", WebhookDeliveryQuery.MAX_CURSOR_LENGTH);
    } catch (RequestProblem invalid) {
      return requestProblem(request, messages, invalid);
    }
    WebhookDeliveryPage page;
    try {
      page =
          deliveryLog.query(
              WebhookDeliveryQuery.of(
                  id, Collections.<WebhookDelivery.State>emptySet(), cursor, limit));
    } catch (WebhookDeliveryLogException failure) {
      return problem(
          request,
          messages,
          400,
          failure.problemCode(),
          MessageKeys.REQUEST_INVALID_CURSOR_TITLE,
          MessageKeys.REQUEST_INVALID_CURSOR_DETAIL,
          false);
    } catch (IllegalArgumentException invalid) {
      return problem(
          request,
          messages,
          400,
          "request.invalid",
          MessageKeys.REQUEST_INVALID_TITLE,
          MessageKeys.REQUEST_INVALID_DETAIL,
          false);
    }
    List<Object> items = new ArrayList<Object>();
    for (WebhookDelivery delivery : page.items()) {
      items.add(deliveryValues(delivery));
    }
    Map<String, Object> body = new LinkedHashMap<String, Object>();
    body.put("items", items);
    body.put("nextCursor", page.nextCursor());
    body.put("total", Integer.valueOf(page.total()));
    return HttpResponse.json(200, AuditJson.canonical(body));
  }

  private WebhookRegistration find(String id) {
    for (WebhookRegistration registration : registrations.list()) {
      if (registration.id().equals(id)) {
        return registration;
      }
    }
    return null;
  }

  private WebhookEvent testEvent(WebhookRegistration registration, Instant now) {
    WebhookEventType type = registration.events().iterator().next();
    Map<String, String> payload = new LinkedHashMap<String, String>();
    switch (type) {
      case DEPLOYMENT_STATE:
        payload.put("deploymentId", "dep-" + repeat('0', 32));
        payload.put("state", "CREATED");
        break;
      case FILE_CHANGED:
        payload.put("change", "MODIFIED");
        payload.put("revision", "sha256:" + repeat('0', 64));
        break;
      case SNAPSHOT_CREATED:
      case SNAPSHOT_RESTORED:
        payload.put("snapshotId", "snap_" + repeat('0', 26));
        break;
      case AUTH_DENIED:
        payload.put("reason", "FORBIDDEN");
        break;
      case SERVER_RESTARTING:
        payload.put("reason", "MANUAL");
        break;
      default:
        throw new IllegalArgumentException("unsupported event type");
    }
    return WebhookEvent.create(randomId("evt_"), type, now, payload);
  }

  private boolean allowed(HttpRequest request) {
    return rbac.authorize(request.context().identity(), PERMISSION, null).allowed();
  }

  private static Map<String, Object> summaryValues(WebhookRegistration registration) {
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    values.put("id", registration.id());
    values.put("url", registration.targetUrl());
    List<Object> events = new ArrayList<Object>();
    for (WebhookEventType type : registration.events()) {
      events.add(type.code());
    }
    values.put("events", events);
    values.put("enabled", Boolean.valueOf(registration.enabled()));
    values.put("createdAt", registration.createdAt().toString());
    values.put("updatedAt", registration.updatedAt().toString());
    return values;
  }

  private static Map<String, Object> deliveryValues(WebhookDelivery delivery) {
    Map<String, Object> values = new LinkedHashMap<String, Object>();
    values.put("id", delivery.id());
    values.put("webhookId", delivery.webhookId());
    values.put("eventId", delivery.eventId());
    values.put("state", delivery.state().name());
    values.put("attempts", Integer.valueOf(delivery.attempts()));
    values.put("lastStatusCode", Integer.valueOf(delivery.lastStatusCode()));
    values.put("failureCode", delivery.failureCode());
    values.put("createdAt", delivery.createdAt().toString());
    values.put("updatedAt", delivery.updatedAt().toString());
    values.put("nextAttemptAt", delivery.nextAttemptAt().toString());
    if (delivery.redeliveryOf() != null) {
      values.put("redeliveryOf", delivery.redeliveryOf());
    }
    return values;
  }

  private static Set<WebhookEventType> eventSet(YamlValue value) throws RequestProblem {
    if (value == null || !value.isArray()) {
      throw RequestProblem.invalid();
    }
    Set<WebhookEventType> events = new LinkedHashSet<WebhookEventType>();
    for (YamlValue item : value.items()) {
      if (!item.isString()) {
        throw RequestProblem.invalid();
      }
      WebhookEventType type;
      try {
        type = WebhookEventType.fromCode((String) item.raw());
      } catch (IllegalArgumentException unknown) {
        throw RequestProblem.invalid();
      }
      if (!events.add(type)) {
        throw RequestProblem.invalid();
      }
    }
    if (events.isEmpty() || events.size() > WebhookEventType.values().length) {
      throw RequestProblem.invalid();
    }
    return events;
  }

  private static AuditTarget target(String webhookId) {
    return AuditTarget.path("webhooks/" + webhookId);
  }

  private String randomId(String prefix) {
    StringBuilder value = new StringBuilder(prefix);
    for (int index = 0; index < 26; index++) {
      value.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
    }
    return value.toString();
  }

  private static String repeat(char character, int count) {
    char[] value = new char[count];
    Arrays.fill(value, character);
    return new String(value);
  }

  private static String hex(byte[] bytes) {
    StringBuilder result = new StringBuilder(bytes.length * 2);
    for (byte value : bytes) {
      result.append(Character.forDigit((value >> 4) & 0xf, 16));
      result.append(Character.forDigit(value & 0xf, 16));
    }
    return result.toString();
  }

  private static boolean isWebhookPath(String path) {
    return PREFIX.equals(path) || path.startsWith(PREFIX + "/");
  }

  private Locale negotiateLocale(HttpRequest request) {
    String header = request.header("accept-language");
    if (header != null && header.toLowerCase(Locale.ROOT).contains("ja")) {
      return Locale.JAPANESE;
    }
    return defaultLocale;
  }

  private static Map<String, String> query(String raw) throws RequestProblem {
    Map<String, String> values = new LinkedHashMap<String, String>();
    if (raw == null || raw.isEmpty()) {
      return values;
    }
    if (raw.length() > MAX_QUERY_LENGTH) {
      throw RequestProblem.invalid();
    }
    int pairs = 0;
    for (String pair : raw.split("&", -1)) {
      if (pair.isEmpty()) {
        continue;
      }
      if (++pairs > MAX_QUERY_PAIRS) {
        throw RequestProblem.invalid();
      }
      int separator = pair.indexOf('=');
      String key = separator < 0 ? pair : pair.substring(0, separator);
      String value = separator < 0 ? "" : pair.substring(separator + 1);
      if (key.isEmpty() || values.containsKey(key)) {
        throw RequestProblem.invalid();
      }
      values.put(key, value);
    }
    return values;
  }

  private static String optionalQuery(Map<String, String> query, String name, int maximum)
      throws RequestProblem {
    String value = query.get(name);
    if (value != null && (value.isEmpty() || value.length() > maximum)) {
      throw RequestProblem.invalid();
    }
    return value;
  }

  private static int intQuery(
      Map<String, String> query, String name, int fallback, int minimum, int maximum)
      throws RequestProblem {
    String value = query.get(name);
    if (value == null) {
      return fallback;
    }
    try {
      int number = Integer.parseInt(value);
      if (number < minimum) {
        throw RequestProblem.invalid();
      }
      return Math.min(number, maximum);
    } catch (NumberFormatException invalid) {
      throw RequestProblem.invalid();
    }
  }

  private static void rejectUnknown(Map<String, String> query, String... allowed)
      throws RequestProblem {
    for (String key : query.keySet()) {
      boolean known = false;
      for (String name : allowed) {
        if (name.equals(key)) {
          known = true;
          break;
        }
      }
      if (!known) {
        throw RequestProblem.invalid();
      }
    }
  }

  private static String encodeCursor(int limit, int offset) {
    String payload = CURSOR_SCOPE + '\u0000' + limit + '\u0000' + offset;
    byte[] payloadBytes = payload.getBytes(StandardCharsets.UTF_8);
    byte[] encoded = new byte[8 + payloadBytes.length];
    System.arraycopy(digest(payloadBytes), 0, encoded, 0, 8);
    System.arraycopy(payloadBytes, 0, encoded, 8, payloadBytes.length);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(encoded);
  }

  private static int decodeCursor(String cursor, int limit) throws RequestProblem {
    if (cursor.isEmpty() || cursor.length() > MAX_CURSOR_LENGTH) {
      throw RequestProblem.invalidCursor();
    }
    byte[] encoded;
    try {
      encoded = Base64.getUrlDecoder().decode(cursor);
    } catch (IllegalArgumentException invalid) {
      throw RequestProblem.invalidCursor();
    }
    if (encoded.length < 9) {
      throw RequestProblem.invalidCursor();
    }
    byte[] payload = Arrays.copyOfRange(encoded, 8, encoded.length);
    byte[] digest = digest(payload);
    for (int index = 0; index < 8; index++) {
      if (digest[index] != encoded[index]) {
        throw RequestProblem.invalidCursor();
      }
    }
    String[] parts = new String(payload, StandardCharsets.UTF_8).split("\\u0000", -1);
    if (parts.length != 3
        || !CURSOR_SCOPE.equals(parts[0])
        || !parts[1].equals(String.valueOf(limit))) {
      throw RequestProblem.invalidCursor();
    }
    try {
      int offset = Integer.parseInt(parts[2]);
      if (offset < 0) {
        throw RequestProblem.invalidCursor();
      }
      return offset;
    } catch (NumberFormatException invalid) {
      throw RequestProblem.invalidCursor();
    }
  }

  private static byte[] digest(byte[] input) {
    try {
      return Arrays.copyOf(MessageDigest.getInstance("SHA-256").digest(input), 8);
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException(impossible);
    }
  }

  private static HttpResponse requestProblem(
      HttpRequest request, TransportMessages messages, RequestProblem failure) {
    String titleKey = MessageKeys.REQUEST_INVALID_TITLE;
    String detailKey = MessageKeys.REQUEST_INVALID_DETAIL;
    if (TransportProblems.REQUEST_INVALID_CURSOR_CODE.equals(failure.code())) {
      titleKey = MessageKeys.REQUEST_INVALID_CURSOR_TITLE;
      detailKey = MessageKeys.REQUEST_INVALID_CURSOR_DETAIL;
    } else if (TransportProblems.REQUEST_TOO_LARGE_CODE.equals(failure.code())) {
      titleKey = MessageKeys.REQUEST_TOO_LARGE_TITLE;
      detailKey = MessageKeys.REQUEST_TOO_LARGE_DETAIL;
    }
    return problem(request, messages, failure.status(), failure.code(), titleKey, detailKey, false);
  }

  private static HttpResponse notFound(HttpRequest request, TransportMessages messages) {
    return problem(
        request,
        messages,
        404,
        "webhooks.not-found",
        MessageKeys.WEBHOOKS_NOT_FOUND_TITLE,
        MessageKeys.WEBHOOKS_NOT_FOUND_DETAIL,
        false);
  }

  private static HttpResponse methodNotAllowed(
      HttpRequest request, TransportMessages messages, String allow) {
    return problem(
            request,
            messages,
            405,
            "request.method-not-allowed",
            MessageKeys.REQUEST_METHOD_NOT_ALLOWED_TITLE,
            MessageKeys.REQUEST_METHOD_NOT_ALLOWED_DETAIL,
            false)
        .withHeader("Allow", allow);
  }

  private static HttpResponse dispatchProblem(
      HttpRequest request, TransportMessages messages, WebhookDispatchException failure) {
    switch (failure.reason()) {
      case DISABLED:
        return problem(
            request,
            messages,
            409,
            "webhooks.disabled",
            MessageKeys.WEBHOOKS_DISABLED_TITLE,
            MessageKeys.WEBHOOKS_DISABLED_DETAIL,
            false);
      case BUSY:
        return problem(
            request,
            messages,
            409,
            "webhooks.busy",
            MessageKeys.WEBHOOKS_BUSY_TITLE,
            MessageKeys.WEBHOOKS_BUSY_DETAIL,
            false);
      case PENDING_LIMIT:
        return TransportProblems.serverBusy(request.id(), messages);
      case STORE:
        return problem(
            request,
            messages,
            503,
            "webhooks.store-unavailable",
            MessageKeys.WEBHOOKS_STORE_UNAVAILABLE_TITLE,
            MessageKeys.WEBHOOKS_STORE_UNAVAILABLE_DETAIL,
            true);
      case RECORD:
      default:
        return problem(
            request,
            messages,
            500,
            "server.internal",
            MessageKeys.SERVER_INTERNAL_TITLE,
            MessageKeys.SERVER_INTERNAL_DETAIL,
            false);
    }
  }

  private static HttpResponse registrationStoreProblem(
      HttpRequest request, TransportMessages messages, WebhookRegistrationStoreException failure) {
    if (failure.reason() == WebhookRegistrationStoreException.Reason.RECORD) {
      return problem(
          request,
          messages,
          500,
          "server.internal",
          MessageKeys.SERVER_INTERNAL_TITLE,
          MessageKeys.SERVER_INTERNAL_DETAIL,
          false);
    }
    return problem(
        request,
        messages,
        503,
        "webhooks.store-unavailable",
        MessageKeys.WEBHOOKS_STORE_UNAVAILABLE_TITLE,
        MessageKeys.WEBHOOKS_STORE_UNAVAILABLE_DETAIL,
        true);
  }

  private static HttpResponse auditProblem(
      HttpRequest request, TransportMessages messages, AuditException failure) {
    return TransportProblems.auditProblem(failure, request.id(), messages)
        .withHeader(TransportProblems.REQUEST_ID, request.id());
  }

  private void completeQuietly(AuditRecord pending, AuditResult result, String reason) {
    try {
      // The caller reports the primary failure; the final audit record is best effort here.
      audit.complete(pending, result, reason);
    } catch (Exception ignored) {
      // A failed audit completion never turns a rejection into success.
    }
  }

  private static HttpResponse problem(
      HttpRequest request,
      TransportMessages messages,
      int status,
      String code,
      String titleKey,
      String detailKey,
      boolean retryable) {
    return TransportProblems.problem(
        status, code, titleKey, detailKey, request.id(), messages, retryable);
  }
}
