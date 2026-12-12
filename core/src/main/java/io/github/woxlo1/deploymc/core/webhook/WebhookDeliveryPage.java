package io.github.woxlo1.deploymc.core.webhook;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable page of a webhook delivery log query. */
public final class WebhookDeliveryPage {

  private final List<WebhookDelivery> items;
  private final String nextCursor;
  private final int total;

  public WebhookDeliveryPage(List<WebhookDelivery> items, String nextCursor, int total) {
    if (items == null) {
      throw new IllegalArgumentException("items must not be null");
    }
    if (total < 0) {
      throw new IllegalArgumentException("total must not be negative");
    }
    this.items = Collections.unmodifiableList(new ArrayList<WebhookDelivery>(items));
    this.nextCursor = nextCursor;
    this.total = total;
  }

  /** Matching records for this page, newest created time first. */
  public List<WebhookDelivery> items() {
    return items;
  }

  /** Cursor for the next page, or {@code null} when this is the last page. */
  public String nextCursor() {
    return nextCursor;
  }

  /** Number of records matching the filters before paging. */
  public int total() {
    return total;
  }
}
