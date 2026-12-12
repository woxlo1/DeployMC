package io.github.woxlo1.deploymc.core.webhook;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Bounded, newest-first query over a {@link WebhookDeliveryStore}.
 *
 * <p>The log reads the in-memory store snapshot, so it never touches the disk and the total count
 * is always available. Items are ordered by created time descending, then by ascending id. The
 * opaque cursor is offset-based, like the deployment list: it binds the scope, the limit, and the
 * offset under an eight-byte SHA-256 prefix, so a tampered or out-of-scope cursor fails closed with
 * {@code request.invalid-cursor} instead of paging unpredictably.
 */
public final class WebhookDeliveryLog {

  private static final String CURSOR_SCOPE = "webhook-deliveries";

  /** Stable list order: newest created time first, then ascending opaque id. */
  private static final Comparator<WebhookDelivery> NEWEST_FIRST =
      new Comparator<WebhookDelivery>() {
        @Override
        public int compare(WebhookDelivery first, WebhookDelivery second) {
          int byCreated = second.createdAt().compareTo(first.createdAt());
          return byCreated != 0 ? byCreated : first.id().compareTo(second.id());
        }
      };

  private final WebhookDeliveryStore store;

  public WebhookDeliveryLog(WebhookDeliveryStore store) {
    this.store = Objects.requireNonNull(store, "store");
  }

  /** Runs one bounded query with the default filters and limit. */
  public WebhookDeliveryPage query() throws WebhookDeliveryLogException {
    return query(WebhookDeliveryQuery.defaults());
  }

  /** Runs one bounded query. */
  public WebhookDeliveryPage query(WebhookDeliveryQuery query) throws WebhookDeliveryLogException {
    Objects.requireNonNull(query, "query");
    int offset = decodeCursor(query.cursor(), query.limit());
    List<WebhookDelivery> matched = new ArrayList<WebhookDelivery>();
    for (WebhookDelivery delivery : store.list()) {
      if (query.matches(delivery)) {
        matched.add(delivery);
      }
    }
    Collections.sort(matched, NEWEST_FIRST);
    int total = matched.size();
    int start = Math.min(total, offset);
    int end = (int) Math.min((long) total, (long) offset + (long) query.limit());
    List<WebhookDelivery> page = new ArrayList<WebhookDelivery>(matched.subList(start, end));
    String nextCursor = end < total ? encodeCursor(query.limit(), end) : null;
    return new WebhookDeliveryPage(page, nextCursor, total);
  }

  private static String encodeCursor(int limit, int offset) {
    String payload = CURSOR_SCOPE + '\u0000' + limit + '\u0000' + offset;
    byte[] payloadBytes = payload.getBytes(StandardCharsets.UTF_8);
    byte[] encoded = new byte[8 + payloadBytes.length];
    System.arraycopy(digest(payloadBytes), 0, encoded, 0, 8);
    System.arraycopy(payloadBytes, 0, encoded, 8, payloadBytes.length);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(encoded);
  }

  private static int decodeCursor(String cursor, int limit) throws WebhookDeliveryLogException {
    if (cursor == null) {
      return 0;
    }
    if (cursor.isEmpty() || cursor.length() > WebhookDeliveryQuery.MAX_CURSOR_LENGTH) {
      throw WebhookDeliveryLogException.invalidCursor("invalid webhook delivery cursor");
    }
    byte[] encoded;
    try {
      encoded = Base64.getUrlDecoder().decode(cursor);
    } catch (IllegalArgumentException invalid) {
      throw WebhookDeliveryLogException.invalidCursor("invalid webhook delivery cursor");
    }
    if (encoded.length < 9) {
      throw WebhookDeliveryLogException.invalidCursor("invalid webhook delivery cursor");
    }
    byte[] payload = Arrays.copyOfRange(encoded, 8, encoded.length);
    byte[] digest = digest(payload);
    for (int index = 0; index < 8; index++) {
      if (digest[index] != encoded[index]) {
        throw WebhookDeliveryLogException.invalidCursor("invalid webhook delivery cursor");
      }
    }
    String[] parts = new String(payload, StandardCharsets.UTF_8).split("\\u0000", -1);
    if (parts.length != 3
        || !CURSOR_SCOPE.equals(parts[0])
        || !parts[1].equals(String.valueOf(limit))) {
      throw WebhookDeliveryLogException.invalidCursor("invalid webhook delivery cursor");
    }
    try {
      int offset = Integer.parseInt(parts[2]);
      if (offset < 0) {
        throw WebhookDeliveryLogException.invalidCursor("invalid webhook delivery cursor");
      }
      return offset;
    } catch (NumberFormatException invalid) {
      throw WebhookDeliveryLogException.invalidCursor("invalid webhook delivery cursor");
    }
  }

  private static byte[] digest(byte[] input) {
    try {
      return Arrays.copyOf(MessageDigest.getInstance("SHA-256").digest(input), 8);
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException(impossible);
    }
  }
}
