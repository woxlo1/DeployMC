package io.github.woxlo1.deploymc.transport;

import io.github.woxlo1.deploymc.core.webhook.SendResult;
import io.github.woxlo1.deploymc.core.webhook.WebhookSender;
import io.github.woxlo1.deploymc.core.webhook.WebhookSignature;
import io.github.woxlo1.deploymc.core.webhook.WebhookTarget;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.util.Objects;

/**
 * Host {@link WebhookSender} over {@link HttpURLConnection}.
 *
 * <p>Redirects are never followed, the response is drained with a fixed bound, and every failure is
 * classified into the closed {@link SendResult} outcome set. The dispatcher validates the target
 * address immediately before calling this sender; connecting by host name can still re-resolve it,
 * which is the documented residual DNS-rebinding window of the core boundary.
 */
public final class WebhookHttpSender implements WebhookSender {

  /** Maximum response bytes read before the connection is closed. */
  public static final int MAX_RESPONSE_BYTES = 64 * 1024;

  private static final String USER_AGENT = "DeployMC-Webhook/1";

  @Override
  public SendResult send(WebhookTarget target, byte[] body, int timeoutMillis) {
    return send(target, body, null, timeoutMillis);
  }

  @Override
  public SendResult send(
      WebhookTarget target, byte[] body, String signatureHeader, int timeoutMillis) {
    Objects.requireNonNull(target, "target");
    Objects.requireNonNull(body, "body");
    if (timeoutMillis < 1) {
      throw new IllegalArgumentException("timeoutMillis must be positive");
    }
    HttpURLConnection connection = null;
    try {
      URL url = target.uri().toURL();
      connection = (HttpURLConnection) url.openConnection();
      connection.setInstanceFollowRedirects(false);
      connection.setConnectTimeout(timeoutMillis);
      connection.setReadTimeout(timeoutMillis);
      connection.setRequestMethod("POST");
      connection.setDoOutput(true);
      connection.setRequestProperty("Content-Type", "application/json");
      connection.setRequestProperty("User-Agent", USER_AGENT);
      if (signatureHeader != null) {
        connection.setRequestProperty(WebhookSignature.HEADER, signatureHeader);
      }
      connection.setFixedLengthStreamingMode(body.length);
      OutputStream output = connection.getOutputStream();
      try {
        output.write(body);
      } finally {
        output.close();
      }
      int status = connection.getResponseCode();
      drain(connection, status);
      if (status >= 200 && status < 300) {
        return SendResult.delivered(status);
      }
      if (status == 408 || status == 429 || status >= 500) {
        return SendResult.failed(status);
      }
      return SendResult.rejected(status);
    } catch (SocketTimeoutException timeout) {
      return SendResult.timeout();
    } catch (IOException | RuntimeException failure) {
      return SendResult.failed(0);
    } finally {
      if (connection != null) {
        connection.disconnect();
      }
    }
  }

  private static void drain(HttpURLConnection connection, int status) {
    InputStream stream = null;
    try {
      stream = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
      if (stream == null) {
        return;
      }
      byte[] buffer = new byte[4096];
      int total = 0;
      int read;
      while (total < MAX_RESPONSE_BYTES && (read = stream.read(buffer)) >= 0) {
        total += read;
      }
    } catch (IOException ignored) {
      // The status code is authoritative; a response body failure does not change it.
    } finally {
      if (stream != null) {
        try {
          stream.close();
        } catch (IOException ignored) {
          // Nothing actionable remains after the attempt.
        }
      }
    }
  }
}
