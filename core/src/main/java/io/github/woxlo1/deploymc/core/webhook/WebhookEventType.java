package io.github.woxlo1.deploymc.core.webhook;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Closed webhook event vocabulary with the payload keys each event may carry.
 *
 * <p>Every payload key is a reference, id, hash, or closed enum. Event types never carry file
 * contents, tokens, identity secrets, or host paths.
 */
public enum WebhookEventType {
  DEPLOYMENT_STATE(
      "deployment.state", keys("deploymentId", "state"), keys("previousState", "revision")),
  FILE_CHANGED("file.changed", keys("change", "revision"), keys("fileId", "snapshotId")),
  SNAPSHOT_CREATED("snapshot.created", keys("snapshotId"), keys("revision")),
  SNAPSHOT_RESTORED("snapshot.restored", keys("snapshotId"), keys("revision")),
  AUTH_DENIED("auth.denied", keys("reason"), keys("permission")),
  SERVER_RESTARTING("server.restarting", keys("reason"), keys("deploymentId"));

  private final String code;
  private final Set<String> requiredKeys;
  private final Set<String> allowedKeys;

  WebhookEventType(String code, Set<String> requiredKeys, Set<String> optionalKeys) {
    this.code = code;
    this.requiredKeys = requiredKeys;
    Set<String> allowed = new LinkedHashSet<String>(requiredKeys);
    allowed.addAll(optionalKeys);
    this.allowedKeys = Collections.unmodifiableSet(allowed);
  }

  public String code() {
    return code;
  }

  Set<String> requiredKeys() {
    return requiredKeys;
  }

  boolean allowsKey(String key) {
    return allowedKeys.contains(key);
  }

  /** Parses one closed event code; an unknown code is rejected. */
  public static WebhookEventType fromCode(String code) {
    for (WebhookEventType type : values()) {
      if (type.code.equals(code)) {
        return type;
      }
    }
    throw WebhookJson.invalid("type");
  }

  private static Set<String> keys(String... values) {
    return Collections.unmodifiableSet(new LinkedHashSet<String>(Arrays.asList(values)));
  }
}
