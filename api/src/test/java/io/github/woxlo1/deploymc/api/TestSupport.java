package io.github.woxlo1.deploymc.api;

import java.util.Collections;

final class TestSupport {

  static final String REVISION =
      "sha256:0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

  private TestSupport() {}

  static PlatformInfo platform() {
    return new PlatformInfo("Paper", "1.21.1-123", "1.21.1", "21.0.11", "Windows 11");
  }

  static ServerInfo serverInfo() {
    return new ServerInfo(
        "0.1.0", "v1", platform(), Collections.<String, CapabilityState>emptyMap());
  }
}
