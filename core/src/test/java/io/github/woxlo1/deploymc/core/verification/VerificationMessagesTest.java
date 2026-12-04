package io.github.woxlo1.deploymc.core.verification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.Locale;
import org.junit.jupiter.api.Test;

class VerificationMessagesTest {
  @Test
  void stableKeysHaveEnglishAndJapaneseCatalogs() {
    String key = "verification.check-failed";
    assertEquals(
        "One or more verification checks did not pass.",
        VerificationMessages.format(Locale.ROOT, key));
    assertNotEquals(
        VerificationMessages.format(Locale.ROOT, key),
        VerificationMessages.format(Locale.JAPANESE, key));
    assertEquals(key, new VerificationException(key).messageKey());
    assertNotEquals(key, new VerificationException(key).localizedMessage(Locale.JAPANESE));
  }
}
