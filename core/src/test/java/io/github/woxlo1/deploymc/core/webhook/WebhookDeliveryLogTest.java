package io.github.woxlo1.deploymc.core.webhook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WebhookDeliveryLogTest {

  private static final Instant START = Instant.parse("2026-12-12T00:00:00Z");

  @TempDir Path tempDir;

  @Test
  void pagesNewestFirstWithAnOpaqueCursor() throws Exception {
    WebhookDeliveryLog log = new WebhookDeliveryLog(store(5));
    WebhookDeliveryQuery first = WebhookDeliveryQuery.of(null, null, null, 2);

    WebhookDeliveryPage pageOne = log.query(first);
    assertEquals(5, pageOne.total());
    assertEquals(2, pageOne.items().size());
    assertEquals(deliveryId(4), pageOne.items().get(0).id());
    assertEquals(deliveryId(3), pageOne.items().get(1).id());
    assertNotNull(pageOne.nextCursor());

    WebhookDeliveryPage pageTwo =
        log.query(WebhookDeliveryQuery.of(null, null, pageOne.nextCursor(), 2));
    assertEquals(5, pageTwo.total());
    assertEquals(2, pageTwo.items().size());
    assertEquals(deliveryId(2), pageTwo.items().get(0).id());
    assertEquals(deliveryId(1), pageTwo.items().get(1).id());
    assertNotNull(pageTwo.nextCursor());

    WebhookDeliveryPage pageThree =
        log.query(WebhookDeliveryQuery.of(null, null, pageTwo.nextCursor(), 2));
    assertEquals(5, pageThree.total());
    assertEquals(1, pageThree.items().size());
    assertEquals(deliveryId(0), pageThree.items().get(0).id());
    assertNull(pageThree.nextCursor());
  }

  @Test
  void filtersByWebhookAndStateSet() throws Exception {
    WebhookDeliveryStore store = WebhookDeliveryStore.load(tempDir.resolve("deliveries.d"));
    store.write(delivery(deliveryId(1), webhookId(1), WebhookDelivery.State.FAILED, START));
    store.write(delivery(deliveryId(2), webhookId(1), WebhookDelivery.State.DELIVERED, START));
    store.write(delivery(deliveryId(3), webhookId(2), WebhookDelivery.State.DEAD_LETTER, START));
    store.write(delivery(deliveryId(4), webhookId(2), WebhookDelivery.State.FAILED, START));
    WebhookDeliveryLog log = new WebhookDeliveryLog(store);

    WebhookDeliveryPage byWebhook =
        log.query(WebhookDeliveryQuery.of(webhookId(2), null, null, 50));
    assertEquals(2, byWebhook.total());
    assertEquals(2, byWebhook.items().size());
    assertEquals(deliveryId(3), byWebhook.items().get(0).id());
    assertEquals(deliveryId(4), byWebhook.items().get(1).id());

    WebhookDeliveryPage byState =
        log.query(
            WebhookDeliveryQuery.of(null, EnumSet.of(WebhookDelivery.State.FAILED), null, 50));
    assertEquals(2, byState.total());

    WebhookDeliveryPage combined =
        log.query(
            WebhookDeliveryQuery.of(
                webhookId(1), EnumSet.of(WebhookDelivery.State.FAILED), null, 50));
    assertEquals(1, combined.total());
    assertEquals(deliveryId(1), combined.items().get(0).id());

    WebhookDeliveryPage none =
        log.query(
            WebhookDeliveryQuery.of(
                webhookId(1), EnumSet.of(WebhookDelivery.State.DEAD_LETTER), null, 50));
    assertEquals(0, none.total());
    assertTrue(none.items().isEmpty());
  }

  @Test
  void breaksCreatedAtTiesByAscendingId() throws Exception {
    WebhookDeliveryStore store = WebhookDeliveryStore.load(tempDir.resolve("deliveries.d"));
    store.write(delivery(deliveryId(2), webhookId(1), WebhookDelivery.State.FAILED, START));
    store.write(delivery(deliveryId(1), webhookId(1), WebhookDelivery.State.FAILED, START));

    WebhookDeliveryPage page = new WebhookDeliveryLog(store).query();

    assertEquals(deliveryId(1), page.items().get(0).id());
    assertEquals(deliveryId(2), page.items().get(1).id());
  }

  @Test
  void rejectsMalformedTamperedAndMismatchedCursors() throws Exception {
    WebhookDeliveryLog log = new WebhookDeliveryLog(store(3));
    String cursor = log.query(WebhookDeliveryQuery.of(null, null, null, 1)).nextCursor();

    assertInvalidCursor(log, "not-a-cursor");
    assertInvalidCursor(log, "");
    assertInvalidCursor(log, cursor + "x");
    assertInvalidCursor(log, tamper(cursor));
    assertInvalidCursor(log, cursor + cursor);
    assertInvalidCursor(
        log, log.query(WebhookDeliveryQuery.of(null, null, null, 2)).nextCursor(), 1);
  }

  @Test
  void enforcesTheLimitBounds() throws Exception {
    WebhookDeliveryLog log = new WebhookDeliveryLog(store(3));

    assertEquals(WebhookDeliveryQuery.DEFAULT_LIMIT, WebhookDeliveryQuery.defaults().limit());
    assertEquals(3, log.query(WebhookDeliveryQuery.of(null, null, null, 500)).items().size());
    assertThrows(
        IllegalArgumentException.class, () -> WebhookDeliveryQuery.of(null, null, null, 0));
    assertThrows(
        IllegalArgumentException.class, () -> WebhookDeliveryQuery.of(null, null, null, 501));
  }

  @Test
  void pageNeverExceedsTheLimitAndTotalIsTheWholeStore() throws Exception {
    WebhookDeliveryLog log = new WebhookDeliveryLog(store(12));

    WebhookDeliveryPage page = log.query(WebhookDeliveryQuery.of(null, null, null, 5));

    assertEquals(12, page.total());
    assertEquals(5, page.items().size());
    assertFalse(page.items().isEmpty());
    assertEquals(deliveryId(11), page.items().get(0).id());
  }

  private static void assertInvalidCursor(WebhookDeliveryLog log, String cursor) throws Exception {
    assertInvalidCursor(log, cursor, 1);
  }

  private static void assertInvalidCursor(WebhookDeliveryLog log, String cursor, int limit) {
    WebhookDeliveryLogException failure =
        assertThrows(
            WebhookDeliveryLogException.class,
            () -> log.query(WebhookDeliveryQuery.of(null, null, cursor, limit)));
    assertEquals(WebhookDeliveryLogException.Code.INVALID_CURSOR, failure.code());
    assertEquals("request.invalid-cursor", failure.problemCode());
  }

  private static String tamper(String cursor) {
    char last = cursor.charAt(cursor.length() - 1);
    char replacement = last == 'A' ? 'B' : 'A';
    return cursor.substring(0, cursor.length() - 1) + replacement;
  }

  private WebhookDeliveryStore store(int count) throws Exception {
    WebhookDeliveryStore store = WebhookDeliveryStore.load(tempDir.resolve("deliveries.d"));
    List<WebhookDelivery> deliveries = new ArrayList<WebhookDelivery>();
    for (int index = 0; index < count; index++) {
      deliveries.add(
          delivery(
              deliveryId(index),
              webhookId(1),
              WebhookDelivery.State.FAILED,
              START.plusSeconds(index)));
    }
    for (WebhookDelivery item : deliveries) {
      store.write(item);
    }
    return store;
  }

  private static WebhookDelivery delivery(
      String id, String webhookId, WebhookDelivery.State state, Instant createdAt) {
    return WebhookDelivery.create(
        id,
        webhookId,
        "evt_0123456789abcdefghijklmnop",
        state,
        1,
        500,
        "webhooks.failed",
        createdAt,
        createdAt,
        createdAt);
  }

  private static String deliveryId(int index) {
    return String.format("dlv_%026d", Integer.valueOf(index));
  }

  private static String webhookId(int index) {
    return String.format("wh_%026d", Integer.valueOf(index));
  }
}
