package io.github.woxlo1.deploymc.core.jar;

/** Host-supplied signature verifier. The core owns no key or certificate material. */
public interface JarSignatureVerifier {

  /**
   * Returns whether the candidate is acceptable under the verifier's own host policy.
   *
   * @param candidate the complete candidate bytes
   * @param verifierId the host-selected verifier id
   * @throws Exception any verifier failure; the validator reports it as a closed finding
   */
  boolean verify(byte[] candidate, String verifierId) throws Exception;
}
