package io.github.woxlo1.deploymc.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.api.event.ApiEventType;
import io.github.woxlo1.deploymc.api.event.DeploymentCompletedEvent;
import io.github.woxlo1.deploymc.api.event.DeploymentStateEvent;
import io.github.woxlo1.deploymc.api.event.FileChangedEvent;
import io.github.woxlo1.deploymc.api.event.ServerNoticeEvent;
import io.github.woxlo1.deploymc.api.event.ServerRestartingEvent;
import io.github.woxlo1.deploymc.api.event.SnapshotCreatedEvent;
import io.github.woxlo1.deploymc.api.event.SnapshotRestoredEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class EventPayloadTest {

  @Test
  void everyPayloadReportsItsClosedRegistryType() {
    assertEquals(
        ApiEventType.DEPLOYMENT_STATE.code(),
        DeploymentStateEvent.of("deploy-1", "APPLYING", 1L).type());
    assertEquals(
        ApiEventType.DEPLOYMENT_COMPLETED.code(),
        DeploymentCompletedEvent.of(
                "deploy-1",
                DeploymentOutcomeState.SUCCEEDED,
                java.util.Collections.<String>emptyList(),
                1L)
            .type());
    assertEquals(
        ApiEventType.SNAPSHOT_CREATED.code(), SnapshotCreatedEvent.of("snap-1", null, 1L).type());
    assertEquals(
        ApiEventType.SNAPSHOT_RESTORED.code(),
        SnapshotRestoredEvent.of("snap-1", "plugins/Example/config.yml", 1L).type());
    assertEquals(
        ApiEventType.FILE_CHANGED.code(),
        FileChangedEvent.of(
                "plugins/Example/config.yml",
                TestSupport.REVISION,
                FileChangedEvent.Kind.MODIFIED,
                1L)
            .type());
    assertEquals(
        ApiEventType.SERVER_NOTICE.code(), ServerNoticeEvent.of("api.notice", "hello", 1L).type());
    assertEquals(
        ApiEventType.SERVER_RESTARTING.code(),
        ServerRestartingEvent.of("plugin-request", 1L).type());
  }

  @Test
  void deploymentCompletedCopiesChangedPaths() {
    List<String> source = new ArrayList<String>(Arrays.asList("plugins/A.jar", "plugins/B.jar"));
    DeploymentCompletedEvent event =
        DeploymentCompletedEvent.of("deploy-1", DeploymentOutcomeState.ROLLED_BACK, source, 5L);
    source.add("plugins/C.jar");

    assertEquals(2, event.changedPaths().size());
    assertThrows(
        UnsupportedOperationException.class, () -> event.changedPaths().add("plugins/D.jar"));
    assertEquals(DeploymentOutcomeState.ROLLED_BACK, event.state());
    assertEquals(5L, event.occurredAtEpochMillis());
  }

  @Test
  void snapshotPathIsOptionalButNeverNull() {
    SnapshotCreatedEvent pathless = SnapshotCreatedEvent.of("snap-1", null, 1L);
    SnapshotRestoredEvent withPath =
        SnapshotRestoredEvent.of("snap-1", "plugins/Example/config.yml", 1L);

    assertFalse(pathless.path().isPresent());
    assertEquals("plugins/Example/config.yml", withPath.path().get());
  }

  @Test
  void fileChangedValidatesPathRevisionKindAndTime() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            FileChangedEvent.of(
                "../outside", TestSupport.REVISION, FileChangedEvent.Kind.CREATED, 1L));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            FileChangedEvent.of("plugins/A.jar", "sha256:xyz", FileChangedEvent.Kind.CREATED, 1L));
    assertThrows(
        NullPointerException.class,
        () -> FileChangedEvent.of("plugins/A.jar", TestSupport.REVISION, null, 1L));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            FileChangedEvent.of(
                "plugins/A.jar", TestSupport.REVISION, FileChangedEvent.Kind.DELETED, -1L));
  }

  @Test
  void payloadEqualityUsesEveryField() {
    DeploymentStateEvent first = DeploymentStateEvent.of("deploy-1", "APPLYING", 1L);
    DeploymentStateEvent second = DeploymentStateEvent.of("deploy-1", "APPLYING", 1L);
    DeploymentStateEvent third = DeploymentStateEvent.of("deploy-2", "APPLYING", 1L);

    assertEquals(first, second);
    assertEquals(first.hashCode(), second.hashCode());
    assertNotEquals(first, third);
    assertTrue(first.toString().contains("deploy-1"));
  }

  @Test
  void noticeAndRestartBoundsAreEnforced() {
    assertThrows(
        IllegalArgumentException.class, () -> ServerNoticeEvent.of("not-namespaced", "hello", 1L));
    assertThrows(IllegalArgumentException.class, () -> ServerNoticeEvent.of("api.notice", " ", 1L));
    assertThrows(IllegalArgumentException.class, () -> ServerRestartingEvent.of(" ", 1L));
    assertThrows(IllegalArgumentException.class, () -> ServerRestartingEvent.of("reason", -1L));
  }
}
