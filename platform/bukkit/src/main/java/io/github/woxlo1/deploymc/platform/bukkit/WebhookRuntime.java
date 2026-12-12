package io.github.woxlo1.deploymc.platform.bukkit;

import io.github.woxlo1.deploymc.core.config.ConfigView;
import io.github.woxlo1.deploymc.core.rbac.RbacEvaluator;
import io.github.woxlo1.deploymc.core.webhook.WebhookDeliveryStore;
import io.github.woxlo1.deploymc.core.webhook.WebhookDeliveryStoreException;
import io.github.woxlo1.deploymc.core.webhook.WebhookDispatcher;
import io.github.woxlo1.deploymc.core.webhook.WebhookRegistrationStore;
import io.github.woxlo1.deploymc.core.webhook.WebhookRegistrationStoreException;
import io.github.woxlo1.deploymc.core.webhook.WebhookRetryPolicy;
import io.github.woxlo1.deploymc.transport.AuditRecorder;
import io.github.woxlo1.deploymc.transport.HttpHandler;
import io.github.woxlo1.deploymc.transport.WebhookApiHandler;
import io.github.woxlo1.deploymc.transport.WebhookHttpSender;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Collections;
import java.util.Locale;
import java.util.Objects;

/**
 * Host-owned webhook services: the registration and delivery stores under the plugin data folder,
 * the bounded dispatcher, and the authenticated REST management boundary.
 *
 * <p>No secret leaves this runtime except the one create response. The stores keep signing secrets
 * on disk only, and the sender never logs a payload or a signature.
 */
public final class WebhookRuntime {

  static final String ALLOW_PRIVATE_TARGETS = "webhooks.allow-private-targets";
  static final String REGISTRATIONS_DIRECTORY = "webhooks.d";
  static final String DELIVERIES_DIRECTORY = "webhook-deliveries.d";

  private final HttpHandler handler;

  private WebhookRuntime(HttpHandler handler) {
    this.handler = handler;
  }

  /**
   * Opens both stores and builds the management handler. A store failure refuses startup instead of
   * disabling webhooks silently.
   */
  public static WebhookRuntime create(
      Path dataRoot,
      ConfigView view,
      RbacEvaluator evaluator,
      AuditRecorder auditRecorder,
      Locale locale)
      throws StartupConfigurationException {
    Objects.requireNonNull(dataRoot, "dataRoot");
    Objects.requireNonNull(view, "view");
    Objects.requireNonNull(evaluator, "evaluator");
    Objects.requireNonNull(auditRecorder, "auditRecorder");
    Objects.requireNonNull(locale, "locale");
    try {
      WebhookRegistrationStore registrations =
          WebhookRegistrationStore.load(dataRoot.resolve(REGISTRATIONS_DIRECTORY));
      WebhookDeliveryStore deliveries =
          WebhookDeliveryStore.load(dataRoot.resolve(DELIVERIES_DIRECTORY));
      boolean allowPrivateTargets = view.getBoolean(ALLOW_PRIVATE_TARGETS, false);
      WebhookDispatcher dispatcher =
          new WebhookDispatcher(
              new WebhookHttpSender(),
              deliveries,
              Clock.systemUTC(),
              new WebhookRetryPolicy(),
              allowPrivateTargets,
              WebhookDispatcher.DEFAULT_MAX_PENDING_DELIVERIES);
      HttpHandler handler =
          new WebhookApiHandler(
              registrations,
              deliveries,
              dispatcher,
              evaluator,
              auditRecorder,
              locale,
              Clock.systemUTC());
      return new WebhookRuntime(handler);
    } catch (WebhookRegistrationStoreException failure) {
      throw new StartupConfigurationException(
          MessageKeys.STARTUP_WEBHOOKS_FAILED,
          Collections.singletonMap("reason", storeReason(failure.reason())));
    } catch (WebhookDeliveryStoreException failure) {
      throw new StartupConfigurationException(
          MessageKeys.STARTUP_WEBHOOKS_FAILED,
          Collections.singletonMap("reason", storeReason(failure.reason())));
    } catch (RuntimeException failure) {
      throw new StartupConfigurationException(
          MessageKeys.STARTUP_WEBHOOKS_FAILED,
          Collections.singletonMap("reason", "webhook-services"));
    }
  }

  public HttpHandler handler() {
    return handler;
  }

  private static String storeReason(Enum<?> reason) {
    return "webhook-store-" + reason.name().toLowerCase(Locale.ROOT);
  }
}
