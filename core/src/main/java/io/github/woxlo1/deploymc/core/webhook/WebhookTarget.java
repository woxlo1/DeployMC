package io.github.woxlo1.deploymc.core.webhook;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Validated webhook target URL. The host is resolved at delivery time and every resolved address
 * must be public unless private targets are explicitly allowed, so a DNS name cannot smuggle a
 * loopback, private, link-local, or unique-local address. Callers must connect to the returned
 * validated addresses rather than resolving again, which closes the DNS-rebinding window.
 */
public final class WebhookTarget {

  public static final int MAX_URL_LENGTH = 4096;

  private final URI uri;

  private WebhookTarget(URI uri) {
    this.uri = uri;
  }

  public static WebhookTarget parse(String value) throws WebhookTargetException {
    if (value == null || value.trim().isEmpty() || value.length() > MAX_URL_LENGTH) {
      throw new WebhookTargetException(WebhookTargetException.INVALID_TARGET, "length");
    }
    URI parsed;
    try {
      parsed = new URI(value.trim());
    } catch (URISyntaxException invalid) {
      throw new WebhookTargetException(WebhookTargetException.INVALID_TARGET, "syntax");
    }
    String scheme = parsed.getScheme() == null ? "" : parsed.getScheme().toLowerCase(Locale.ROOT);
    if (!"http".equals(scheme) && !"https".equals(scheme)) {
      throw new WebhookTargetException(WebhookTargetException.INVALID_TARGET, "scheme");
    }
    if (parsed.getHost() == null || parsed.getHost().isEmpty()) {
      throw new WebhookTargetException(WebhookTargetException.INVALID_TARGET, "host");
    }
    if (parsed.getUserInfo() != null || parsed.getRawAuthority().indexOf('@') >= 0) {
      throw new WebhookTargetException(WebhookTargetException.INVALID_TARGET, "userinfo");
    }
    return new WebhookTarget(parsed);
  }

  public URI uri() {
    return uri;
  }

  public String host() {
    return uri.getHost();
  }

  /**
   * Resolves the host once and validates every address. A mixed result is rejected entirely: the
   * caller never picks a public address out of a set that also contains a blocked one.
   */
  public List<InetAddress> resolveAndValidate(boolean allowPrivateTargets)
      throws WebhookTargetException {
    InetAddress[] resolved;
    try {
      resolved = InetAddress.getAllByName(uri.getHost());
    } catch (UnknownHostException unknown) {
      throw new WebhookTargetException(WebhookTargetException.INVALID_TARGET, "unresolved");
    }
    if (resolved.length == 0) {
      throw new WebhookTargetException(WebhookTargetException.INVALID_TARGET, "unresolved");
    }
    List<InetAddress> addresses = new ArrayList<InetAddress>();
    for (InetAddress address : resolved) {
      if (!allowPrivateTargets && isBlocked(address)) {
        throw new WebhookTargetException(WebhookTargetException.SSRF_BLOCKED, "address");
      }
      addresses.add(address);
    }
    return Collections.unmodifiableList(addresses);
  }

  /** True for any address that a webhook must not reach by default. */
  public static boolean isBlocked(InetAddress address) {
    if (address == null) {
      return true;
    }
    if (address.isAnyLocalAddress()
        || address.isLoopbackAddress()
        || address.isLinkLocalAddress()
        || address.isSiteLocalAddress()
        || address.isMulticastAddress()) {
      return true;
    }
    byte[] bytes = address.getAddress();
    if (address instanceof Inet4Address || bytes.length == 4) {
      int first = bytes[0] & 0xff;
      int second = bytes[1] & 0xff;
      if (first == 0) {
        return true; // 0.0.0.0/8
      }
      if (first == 100 && second >= 64 && second <= 127) {
        return true; // 100.64.0.0/10 carrier-grade NAT
      }
      if (first == 192 && second == 0 && (bytes[2] & 0xff) == 0) {
        return true; // 192.0.0.0/24 IETF protocol assignments
      }
      if (first == 192 && second == 0 && (bytes[2] & 0xff) == 2) {
        return true; // 192.0.2.0/24 TEST-NET-1
      }
      if (first == 198 && (second == 18 || second == 19)) {
        return true; // 198.18.0.0/15 benchmarking
      }
      if (first == 198 && second == 51 && (bytes[2] & 0xff) == 100) {
        return true; // 198.51.100.0/24 TEST-NET-2
      }
      if (first == 203 && second == 0 && (bytes[2] & 0xff) == 113) {
        return true; // 203.0.113.0/24 TEST-NET-3
      }
      if (first >= 240) {
        return true; // 240.0.0.0/4 reserved
      }
      return false;
    }
    if (address instanceof Inet6Address) {
      if (isIpv4Mapped(bytes)) {
        byte[] mapped = {(bytes[12]), (bytes[13]), (bytes[14]), (bytes[15])};
        try {
          return isBlocked(InetAddress.getByAddress(mapped));
        } catch (UnknownHostException impossible) {
          return true;
        }
      }
      if ((bytes[0] & 0xfe) == 0xfc) {
        return true; // fc00::/7 unique local
      }
      if ((bytes[0] & 0xff) == 0x20
          && (bytes[1] & 0xff) == 0x01
          && (bytes[2] & 0xff) == 0x0d
          && (bytes[3] & 0xff) == 0xb8) {
        return true; // 2001:db8::/32 documentation
      }
      return false;
    }
    return false;
  }

  private static boolean isIpv4Mapped(byte[] bytes) {
    if (bytes.length != 16) {
      return false;
    }
    for (int index = 0; index < 10; index++) {
      if (bytes[index] != 0) {
        return false;
      }
    }
    return (bytes[10] & 0xff) == 0xff && (bytes[11] & 0xff) == 0xff;
  }
}
