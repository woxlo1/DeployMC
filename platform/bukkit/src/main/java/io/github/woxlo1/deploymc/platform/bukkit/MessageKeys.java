package io.github.woxlo1.deploymc.platform.bukkit;

/** Stable keys for server-side localized messages used by this adapter. */
public final class MessageKeys {

  public static final String STARTUP_TITLE = "startup.title";
  public static final String STARTUP_PLATFORM = "startup.platform";
  public static final String STARTUP_JAVA = "startup.java";
  public static final String STARTUP_BIND = "startup.bind";
  public static final String STARTUP_AUTH = "startup.auth";
  public static final String STARTUP_AUTH_UNSUPPORTED = "startup.authUnsupported";
  public static final String STARTUP_CLOUDFLARE_INVALID = "startup.cloudflare.invalid";
  public static final String STARTUP_TOKEN_STORE_DIRECTORY = "startup.tokenStore.directory";
  public static final String STARTUP_TOKEN_STORE_RECORD = "startup.tokenStore.record";
  public static final String STARTUP_TOKEN_STORE_IO = "startup.tokenStore.io";
  public static final String STARTUP_ONE_TIME_TOKEN = "startup.oneTimeToken";
  public static final String WARNING_NON_LOOPBACK = "warning.nonLoopback";
  public static final String WARNING_LOCAL_ONE_TIME_NON_LOOPBACK =
      "warning.localOneTimeNonLoopback";
  public static final String WARNING_NO_RESTART_SCRIPT = "warning.noRestartScript";
  public static final String MESSAGE_MISSING_KEY = "message.missingKey";
  public static final String MESSAGE_MISSING_PLACEHOLDER = "message.missingPlaceholder";
  public static final String MESSAGE_CAPABILITY_UNAVAILABLE = "message.capabilityUnavailable";
  public static final String MESSAGE_SHUTDOWN_REQUESTED = "message.shutdownRequested";
  public static final String LIFECYCLE_DISABLED = "lifecycle.disabled";
  public static final String LIFECYCLE_START_FAILED = "lifecycle.startFailed";
  public static final String STARTUP_TRANSPORT_FAILED = "startup.transportFailed";
  public static final String LIFECYCLE_TRANSPORT_STOP_FAILED = "lifecycle.transportStopFailed";
  public static final String STARTUP_FILE_API_FAILED = "startup.fileApi.failed";
  public static final String STARTUP_FILE_API_INVALID_CONFIG = "startup.fileApi.invalidConfig";
  public static final String STARTUP_FILE_API_SNAPSHOT_DIRECTORY =
      "startup.fileApi.snapshotDirectory";
  public static final String LIFECYCLE_FILE_API_STOP_FAILED = "lifecycle.fileApiStopFailed";
  public static final String STARTUP_AUDIT_FAILED = "startup.audit.failed";
  public static final String LIFECYCLE_AUDIT_STOP_FAILED = "lifecycle.auditStopFailed";
  public static final String STARTUP_OBSERVABILITY_INVALID_CONFIG =
      "startup.observability.invalidConfig";
  public static final String STARTUP_RBAC_INVALID = "startup.rbac.invalid";
  public static final String STARTUP_DEPLOYMENTS_FAILED = "startup.deployments.failed";
  public static final String STARTUP_WEBHOOKS_FAILED = "startup.webhooks.failed";
  public static final String STARTUP_PUBLIC_API_FAILED = "startup.publicApi.failed";
  public static final String LIFECYCLE_PUBLIC_API_STOP_FAILED = "lifecycle.publicApiStopFailed";
  public static final String LIFECYCLE_DEPLOYMENTS_STOP_FAILED = "lifecycle.deploymentsStopFailed";
  public static final String LIFECYCLE_CONSOLE_STOP_FAILED = "lifecycle.consoleStopFailed";
  public static final String WARNING_DATA_FOLDER = "warning.dataFolder";
  public static final String WARNING_OBSERVABILITY_SNAPSHOT_GAUGE =
      "warning.observability.snapshotGauge";
  public static final String PROBLEM_DOCTOR_UNAUTHORIZED_TITLE =
      "problem.doctor.unauthorized.title";
  public static final String PROBLEM_DOCTOR_UNAUTHORIZED_DETAIL =
      "problem.doctor.unauthorized.detail";
  public static final String PROBLEM_DOCTOR_FORBIDDEN_TITLE = "problem.doctor.forbidden.title";
  public static final String PROBLEM_DOCTOR_FORBIDDEN_DETAIL = "problem.doctor.forbidden.detail";
  public static final String COMMAND_USAGE = "command.usage";
  public static final String COMMAND_PERMISSION_DENIED = "command.permissionDenied";
  public static final String COMMAND_CONSOLE_ONLY = "command.consoleOnly";
  public static final String COMMAND_UNAVAILABLE = "command.unavailable";
  public static final String COMMAND_AUDIT_FAILED = "command.audit.failed";
  public static final String COMMAND_AUDIT_USAGE = "command.audit.usage";
  public static final String COMMAND_AUDIT_VERIFY_TITLE = "command.audit.verify.title";
  public static final String COMMAND_AUDIT_VERIFY_OK = "command.audit.verify.ok";
  public static final String COMMAND_AUDIT_VERIFY_FAILED = "command.audit.verify.failed";
  public static final String COMMAND_AUDIT_VERIFY_COUNTS = "command.audit.verify.counts";
  public static final String COMMAND_AUDIT_VERIFY_FAILURE = "command.audit.verify.failure";
  public static final String COMMAND_AUDIT_VERIFY_LIMITATION = "command.audit.verify.limitation";
  public static final String COMMAND_STATUS_TITLE = "command.status.title";
  public static final String COMMAND_STATUS_VERSION = "command.status.version";
  public static final String COMMAND_STATUS_CONFIG_VERSION = "command.status.configVersion";
  public static final String COMMAND_STATUS_LANGUAGE = "command.status.language";
  public static final String COMMAND_STATUS_WARNINGS = "command.status.warnings";
  public static final String COMMAND_STATUS_CONFIG_FILE = "command.status.configFile";
  public static final String COMMAND_RELOAD_SUCCESS = "command.reload.success";
  public static final String COMMAND_RELOAD_CHANGED = "command.reload.changed";
  public static final String COMMAND_RELOAD_NO_CHANGES = "command.reload.noChanges";
  public static final String COMMAND_RELOAD_RESTART_REQUIRED = "command.reload.restartRequired";
  public static final String COMMAND_RELOAD_WARNINGS = "command.reload.warnings";
  public static final String COMMAND_RELOAD_FAILED = "command.reload.failed";
  public static final String COMMAND_DOCTOR_TITLE = "command.doctor.title";
  public static final String COMMAND_TOKEN_UNAVAILABLE = "command.token.unavailable";
  public static final String COMMAND_TOKEN_USAGE = "command.token.usage";
  public static final String COMMAND_TOKEN_CREATED = "command.token.created";
  public static final String COMMAND_TOKEN_EFFECTIVE_TTL = "command.token.effectiveTtl";
  public static final String COMMAND_TOKEN_STORED_SCOPES = "command.token.storedScopes";
  public static final String COMMAND_TOKEN_TOKEN_LINE = "command.token.tokenLine";
  public static final String COMMAND_TOKEN_EFFECTIVE_ACCESS = "command.token.effectiveAccess";
  public static final String COMMAND_TOKEN_OWNER_INVALID = "command.token.ownerInvalid";
  public static final String COMMAND_TOKEN_INVALID_VALUE = "command.token.invalidValue";
  public static final String COMMAND_TOKEN_REVOKED = "command.token.revoked";
  public static final String COMMAND_TOKEN_NOT_FOUND = "command.token.notFound";
  public static final String COMMAND_TOKEN_LIST_EMPTY = "command.token.list.empty";
  public static final String COMMAND_TOKEN_LIST_TITLE = "command.token.list.title";
  public static final String COMMAND_TOKEN_LIST_ENTRY = "command.token.list.entry";
  public static final String COMMAND_TOKEN_STATUS_ACTIVE = "command.token.status.active";
  public static final String COMMAND_TOKEN_STATUS_REVOKED = "command.token.status.revoked";
  public static final String COMMAND_TOKEN_STATUS_EXPIRED = "command.token.status.expired";
  public static final String COMMAND_TOKEN_NEVER = "command.token.never";
  public static final String COMMAND_TOKEN_NONE = "command.token.none";
  public static final String COMMAND_TOKEN_FAILED = "command.token.failed";
  public static final String COMMAND_REGISTRATION_FAILED = "command.registrationFailed";

  private MessageKeys() {}
}
