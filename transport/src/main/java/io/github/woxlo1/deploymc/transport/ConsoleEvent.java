package io.github.woxlo1.deploymc.transport;

import io.github.woxlo1.deploymc.core.console.CommandResult;
import io.github.woxlo1.deploymc.core.log.CapturedLogRecord;
import java.time.Instant;
import java.util.Objects;

/**
 * Closed AsyncAPI console events: {@code console.line}, {@code console.gap}, and the {@code
 * server.notice} pong. Payloads are bounded and never carry raw file contents, tokens, or host
 * paths.
 */
public final class ConsoleEvent {

  public static final String TYPE_CONSOLE_LINE = "console.line";
  public static final String TYPE_CONSOLE_GAP = "console.gap";
  public static final String TYPE_CONSOLE_COMMAND_RESULT = "console.command.result";
  public static final String TYPE_SERVER_NOTICE = "server.notice";
  public static final String PROTOCOL_VERSION = "1";
  public static final int MAX_MESSAGE_CHARS = 16384;
  private static final int MAX_LEVEL_CHARS = 32;
  private static final int MAX_NAME_CHARS = 256;
  private static final String TRUNCATION_MARKER = "...[truncated]";

  private final String type;
  private final String level;
  private final String message;
  private final String loggerName;
  private final String threadName;
  private final boolean truncated;
  private final Integer dropped;
  private final Integer lastDeliveredSequence;
  private final String notice;
  private final String requestId;
  private final String status;
  private final String confirmationToken;
  private final String detail;

  private ConsoleEvent(
      String type,
      String level,
      String message,
      String loggerName,
      String threadName,
      boolean truncated,
      Integer dropped,
      Integer lastDeliveredSequence,
      String notice) {
    this(
        type,
        level,
        message,
        loggerName,
        threadName,
        truncated,
        dropped,
        lastDeliveredSequence,
        notice,
        null,
        null,
        null,
        null);
  }

  private ConsoleEvent(
      String type,
      String level,
      String message,
      String loggerName,
      String threadName,
      boolean truncated,
      Integer dropped,
      Integer lastDeliveredSequence,
      String notice,
      String requestId,
      String status,
      String confirmationToken,
      String detail) {
    this.type = type;
    this.level = level;
    this.message = message;
    this.loggerName = loggerName;
    this.threadName = threadName;
    this.truncated = truncated;
    this.dropped = dropped;
    this.lastDeliveredSequence = lastDeliveredSequence;
    this.notice = notice;
    this.requestId = requestId;
    this.status = status;
    this.confirmationToken = confirmationToken;
    this.detail = detail;
  }

  /** Maps one captured record to the bounded AsyncAPI console line payload. */
  public static ConsoleEvent line(CapturedLogRecord record) {
    Objects.requireNonNull(record, "record");
    String full =
        record.throwable().isEmpty()
            ? record.message()
            : record.message() + "\n" + record.throwable();
    String message = bounded(full, MAX_MESSAGE_CHARS);
    return new ConsoleEvent(
        TYPE_CONSOLE_LINE,
        bounded(record.levelName(), MAX_LEVEL_CHARS),
        message,
        emptyToNull(bounded(record.loggerName(), MAX_NAME_CHARS)),
        emptyToNull(bounded(record.threadName(), MAX_NAME_CHARS)),
        message.length() < full.length(),
        null,
        null,
        null);
  }

  /** A gap notice with the count of dropped messages and the last delivered sequence. */
  public static ConsoleEvent gap(int dropped, Integer lastDeliveredSequence) {
    if (dropped < 1) {
      throw new IllegalArgumentException("dropped");
    }
    if (lastDeliveredSequence != null && lastDeliveredSequence.intValue() < 0) {
      throw new IllegalArgumentException("lastDeliveredSequence");
    }
    return new ConsoleEvent(
        TYPE_CONSOLE_GAP,
        null,
        null,
        null,
        null,
        false,
        Integer.valueOf(dropped),
        lastDeliveredSequence,
        null);
  }

  /** The bounded pong response to a client ping. */
  public static ConsoleEvent pong() {
    return new ConsoleEvent(TYPE_SERVER_NOTICE, null, null, null, null, false, null, null, "pong");
  }

  /** The result of one console command attempt, addressed to the client request id. */
  public static ConsoleEvent commandResult(String requestId, CommandResult result) {
    if (requestId == null || requestId.length() < 8 || requestId.length() > 128 || result == null) {
      throw new IllegalArgumentException("command result");
    }
    return new ConsoleEvent(
        TYPE_CONSOLE_COMMAND_RESULT,
        null,
        null,
        null,
        null,
        false,
        null,
        null,
        null,
        requestId,
        result.outcome().name(),
        result.confirmationToken(),
        result.detail());
  }

  public String type() {
    return type;
  }

  public String level() {
    return level;
  }

  public String message() {
    return message;
  }

  public boolean truncated() {
    return truncated;
  }

  public Integer dropped() {
    return dropped;
  }

  public String notice() {
    return notice;
  }

  /** Builds the AsyncAPI event envelope; the sequence is per connection. */
  public String toEnvelopeJson(String messageId, int sequence, Instant timestamp) {
    Objects.requireNonNull(messageId, "messageId");
    Objects.requireNonNull(timestamp, "timestamp");
    return "{\"id\":\""
        + escape(messageId)
        + "\",\"type\":\""
        + type
        + "\",\"sequence\":"
        + sequence
        + ",\"protocolVersion\":\""
        + PROTOCOL_VERSION
        + "\",\"timestamp\":\""
        + timestamp
        + "\",\"payload\":"
        + payloadJson()
        + "}";
  }

  private String payloadJson() {
    if (TYPE_CONSOLE_LINE.equals(type)) {
      StringBuilder payload = new StringBuilder();
      payload.append("{\"level\":\"").append(escape(level)).append('"');
      if (loggerName != null) {
        payload.append(",\"loggerName\":\"").append(escape(loggerName)).append('"');
      }
      if (threadName != null) {
        payload.append(",\"threadName\":\"").append(escape(threadName)).append('"');
      }
      payload.append(",\"message\":\"").append(escape(message)).append('"');
      payload.append(",\"truncated\":").append(truncated).append('}');
      return payload.toString();
    }
    if (TYPE_CONSOLE_GAP.equals(type)) {
      StringBuilder payload = new StringBuilder();
      payload.append("{\"dropped\":").append(dropped);
      if (lastDeliveredSequence != null) {
        payload.append(",\"lastDeliveredSequence\":").append(lastDeliveredSequence);
      }
      return payload.append('}').toString();
    }
    if (TYPE_CONSOLE_COMMAND_RESULT.equals(type)) {
      StringBuilder payload = new StringBuilder();
      payload.append("{\"requestId\":\"").append(escape(requestId)).append('"');
      payload.append(",\"status\":\"").append(escape(status)).append('"');
      if (confirmationToken != null) {
        payload.append(",\"confirmationToken\":\"").append(escape(confirmationToken)).append('"');
      }
      if (detail != null && !detail.isEmpty()) {
        payload.append(",\"detail\":\"").append(escape(detail)).append('"');
      }
      return payload.append('}').toString();
    }
    return "{\"notice\":\"" + escape(notice) + "\"}";
  }

  private static String emptyToNull(String value) {
    return value == null || value.isEmpty() ? null : value;
  }

  private static String bounded(String value, int maximum) {
    if (value == null) {
      return "";
    }
    if (value.length() <= maximum) {
      return value;
    }
    int end = maximum - TRUNCATION_MARKER.length();
    if (end > 0 && Character.isHighSurrogate(value.charAt(end - 1))) {
      end--;
    }
    return value.substring(0, end) + TRUNCATION_MARKER;
  }

  private static String escape(String value) {
    if (value == null) {
      return "";
    }
    StringBuilder result = new StringBuilder();
    for (int index = 0; index < value.length(); index++) {
      char c = value.charAt(index);
      if (c == '\\' || c == '"') {
        result.append('\\').append(c);
      } else if (c == '\n') {
        result.append("\\n");
      } else if (c == '\r') {
        result.append("\\r");
      } else if (c == '\t') {
        result.append("\\t");
      } else {
        result.append(c);
      }
    }
    return result.toString();
  }
}
