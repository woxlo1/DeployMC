package io.github.woxlo1.deploymc.transport;

import java.time.Instant;
import java.util.Objects;

/** Closed AsyncAPI `deployment.state` event; no secrets, raw logs, or raw request data. */
public final class DeploymentEvent {

  public static final String TYPE = "deployment.state";

  private final String deploymentId;
  private final String from;
  private final String to;
  private final String reasonCode;
  private final Instant at;

  public DeploymentEvent(
      String deploymentId, String from, String to, String reasonCode, Instant at) {
    this.deploymentId = require(deploymentId, "deploymentId", 128);
    this.from = require(from, "from", 64);
    this.to = require(to, "to", 64);
    this.reasonCode = require(reasonCode, "reasonCode", 128);
    this.at = Objects.requireNonNull(at, "at");
  }

  public String type() {
    return TYPE;
  }

  public String deploymentId() {
    return deploymentId;
  }

  public String from() {
    return from;
  }

  public String to() {
    return to;
  }

  public String reasonCode() {
    return reasonCode;
  }

  public Instant at() {
    return at;
  }

  public String toJson() {
    return "{\"type\":\""
        + TYPE
        + "\",\"deploymentId\":\""
        + escape(deploymentId)
        + "\",\"from\":\""
        + escape(from)
        + "\",\"to\":\""
        + escape(to)
        + "\",\"reasonCode\":\""
        + escape(reasonCode)
        + "\",\"at\":\""
        + at.toString()
        + "\"}";
  }

  private static String require(String value, String field, int maximum) {
    if (value == null || value.isEmpty() || value.length() > maximum) {
      throw new IllegalArgumentException(field);
    }
    return value;
  }

  private static String escape(String value) {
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
