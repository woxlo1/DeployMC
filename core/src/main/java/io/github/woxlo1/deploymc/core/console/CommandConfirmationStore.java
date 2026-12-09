package io.github.woxlo1.deploymc.core.console;

import java.security.SecureRandom;
import java.time.Clock;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One-time, bounded confirmation tokens for dangerous commands. A token is bound to the identity
 * and the exact normalized command, expires after 60 seconds, and is removed on first successful
 * use.
 */
public final class CommandConfirmationStore {

  public static final int MAX_PENDING = 1024;
  public static final int MAX_PENDING_PER_IDENTITY = 4;
  public static final long TTL_MILLIS = 60_000L;
  private static final int TOKEN_BYTES = 32;

  /** Result of consuming a token. */
  public enum Status {
    CONFIRMED,
    UNKNOWN,
    EXPIRED,
    MISMATCH
  }

  private final Clock clock;
  private final SecureRandom random;
  private final Map<String, Pending> pending = new LinkedHashMap<String, Pending>();

  public CommandConfirmationStore() {
    this(Clock.systemUTC(), new SecureRandom());
  }

  public CommandConfirmationStore(Clock clock, SecureRandom random) {
    if (clock == null || random == null) {
      throw new IllegalArgumentException("confirmation store");
    }
    this.clock = clock;
    this.random = random;
  }

  /** Issues a token, keeping the store bounded by dropping the oldest entries when full. */
  public synchronized String issue(String identityId, String command) {
    if (identityId == null || identityId.isEmpty() || command == null || command.isEmpty()) {
      throw new IllegalArgumentException("confirmation");
    }
    prune();
    int forIdentity = 0;
    String oldestForIdentity = null;
    Iterator<Map.Entry<String, Pending>> iterator = pending.entrySet().iterator();
    while (iterator.hasNext()) {
      Map.Entry<String, Pending> entry = iterator.next();
      if (entry.getValue().identityId.equals(identityId)) {
        forIdentity++;
        if (oldestForIdentity == null) {
          oldestForIdentity = entry.getKey();
        }
      }
    }
    if (forIdentity >= MAX_PENDING_PER_IDENTITY && oldestForIdentity != null) {
      pending.remove(oldestForIdentity);
    }
    while (pending.size() >= MAX_PENDING) {
      Iterator<String> keys = pending.keySet().iterator();
      keys.next();
      keys.remove();
    }
    String token = token();
    pending.put(
        token,
        new Pending(identityId, CommandPolicy.normalize(command), clock.millis() + TTL_MILLIS));
    return token;
  }

  public synchronized Status consume(String token, String identityId, String command) {
    if (token == null || token.isEmpty()) {
      return Status.UNKNOWN;
    }
    Pending entry = pending.get(token);
    if (entry == null) {
      return Status.UNKNOWN;
    }
    if (entry.expiresAtMillis <= clock.millis()) {
      pending.remove(token);
      return Status.EXPIRED;
    }
    if (!entry.identityId.equals(identityId)
        || !entry.command.equals(CommandPolicy.normalize(command))) {
      return Status.MISMATCH;
    }
    pending.remove(token);
    return Status.CONFIRMED;
  }

  public synchronized int size() {
    return pending.size();
  }

  private void prune() {
    long now = clock.millis();
    Iterator<Map.Entry<String, Pending>> iterator = pending.entrySet().iterator();
    while (iterator.hasNext()) {
      if (iterator.next().getValue().expiresAtMillis <= now) {
        iterator.remove();
      }
    }
  }

  private String token() {
    byte[] bytes = new byte[TOKEN_BYTES];
    random.nextBytes(bytes);
    StringBuilder hex = new StringBuilder(bytes.length * 2);
    for (byte value : bytes) {
      hex.append(Character.forDigit((value >> 4) & 0x0f, 16));
      hex.append(Character.forDigit(value & 0x0f, 16));
    }
    return hex.toString();
  }

  private static final class Pending {
    private final String identityId;
    private final String command;
    private final long expiresAtMillis;

    private Pending(String identityId, String command, long expiresAtMillis) {
      this.identityId = identityId;
      this.command = command;
      this.expiresAtMillis = expiresAtMillis;
    }
  }
}
