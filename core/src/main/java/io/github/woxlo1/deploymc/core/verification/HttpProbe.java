package io.github.woxlo1.deploymc.core.verification;

/** Bounded host-configured local HTTP probe. No credentials or redirects are supported. */
@FunctionalInterface
public interface HttpProbe {
  HttpProbeResult probe(String url, long timeoutMillis) throws Exception;
}
