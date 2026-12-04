package io.github.woxlo1.deploymc.core.verification;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.Proxy;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URL;
import java.util.Locale;

/** Bounded loopback-only HTTP probe. No proxy, redirect, credential, or unbounded read is used. */
public final class LocalHttpProbe implements HttpProbe {

  @Override
  public HttpProbeResult probe(String url, long timeoutMillis) throws IOException {
    URI uri = requireSafeUrl(url);
    int timeout = (int) Math.max(1L, Math.min(Integer.MAX_VALUE, timeoutMillis));
    HttpURLConnection connection = null;
    try {
      URL target = uri.toURL();
      connection = (HttpURLConnection) target.openConnection(Proxy.NO_PROXY);
      connection.setInstanceFollowRedirects(false);
      connection.setConnectTimeout(timeout);
      connection.setReadTimeout(timeout);
      connection.setUseCaches(false);
      connection.setDoOutput(false);
      connection.setRequestMethod("GET");
      int status = connection.getResponseCode();
      InputStream stream =
          status >= 400 ? connection.getErrorStream() : connection.getInputStream();
      byte[] body = readBounded(stream, VerificationLimits.MAX_HTTP_RESPONSE_LENGTH);
      boolean truncated = body.length > VerificationLimits.MAX_HTTP_RESPONSE_LENGTH;
      int length = Math.min(body.length, VerificationLimits.MAX_HTTP_RESPONSE_LENGTH);
      String text = new String(body, 0, length, java.nio.charset.StandardCharsets.UTF_8);
      return new HttpProbeResult(status, text, truncated, !truncated);
    } catch (SocketTimeoutException timedOut) {
      throw timedOut;
    } finally {
      if (connection != null) {
        connection.disconnect();
      }
    }
  }

  /** Validates without DNS resolution for non-numeric hosts. */
  public static URI requireSafeUrl(String value) {
    if (value == null
        || value.trim().isEmpty()
        || value.length() > VerificationLimits.MAX_HTTP_URL_LENGTH) {
      throw new VerificationException("verification.http-unsafe-url");
    }
    final URI uri;
    try {
      uri = new URI(value);
    } catch (Exception invalid) {
      throw new VerificationException("verification.http-unsafe-url", invalid);
    }
    String scheme = uri.getScheme();
    String host = uri.getHost();
    if (!"http".equalsIgnoreCase(scheme == null ? "" : scheme) || host == null || host.isEmpty()) {
      throw new VerificationException("verification.http-unsafe-url");
    }
    if (uri.getRawUserInfo() != null || uri.getUserInfo() != null) {
      throw new VerificationException("verification.http-unsafe-url");
    }
    String authority = uri.getRawAuthority();
    if (authority != null && authority.indexOf('@') >= 0) {
      throw new VerificationException("verification.http-unsafe-url");
    }
    if (!isLoopbackHost(host)) {
      throw new VerificationException("verification.http-unsafe-url");
    }
    if (hasCredentialQuery(uri.getRawQuery())) {
      throw new VerificationException("verification.http-unsafe-url");
    }
    return uri;
  }

  private static boolean hasCredentialQuery(String query) {
    if (query == null || query.isEmpty()) {
      return false;
    }
    String lower = query.toLowerCase(Locale.ROOT);
    String[] keys = {
      "access_token",
      "token",
      "api_key",
      "apikey",
      "key",
      "password",
      "secret",
      "authorization",
      "signature",
      "sig",
      "session",
      "credential",
      "credentials",
      "auth"
    };
    String[] parts = lower.split("[&;]");
    for (String part : parts) {
      int equals = part.indexOf('=');
      String key = equals < 0 ? part : part.substring(0, equals);
      int colon = key.indexOf(':');
      if (colon >= 0) {
        key = key.substring(0, colon);
      }
      for (String sensitive : keys) {
        if (sensitive.equals(key) || sensitive.equals(trim(key))) {
          return true;
        }
      }
    }
    return false;
  }

  private static String trim(String value) {
    return value == null ? "" : value.trim();
  }

  private static boolean isLoopbackHost(String host) {
    String value = host.toLowerCase(Locale.ROOT);
    if (value.startsWith("[") && value.endsWith("]")) {
      value = value.substring(1, value.length() - 1);
    }
    if ("localhost".equals(value) || "::1".equals(value) || "0:0:0:0:0:0:0:1".equals(value)) {
      return true;
    }
    if (!value.matches("[0-9]+(\\.[0-9]+)+")) {
      return false;
    }
    try {
      byte[] address = InetAddress.getByName(value).getAddress();
      return address.length == 4 && (address[0] & 0xff) == 127;
    } catch (Exception invalid) {
      return false;
    }
  }

  private static byte[] readBounded(InputStream stream, int maximum) throws IOException {
    if (stream == null) {
      return new byte[0];
    }
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] buffer = new byte[8192];
    int total = 0;
    try {
      int read;
      while ((read = stream.read(buffer)) >= 0) {
        if (read == 0) {
          continue;
        }
        int allowed = Math.max(0, maximum + 1 - total);
        if (allowed > 0) {
          out.write(buffer, 0, Math.min(read, allowed));
        }
        total += read;
        if (total > maximum) {
          break;
        }
      }
    } finally {
      stream.close();
    }
    return out.toByteArray();
  }
}
