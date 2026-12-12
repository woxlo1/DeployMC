package io.github.woxlo1.deploymc.api;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.woxlo1.deploymc.api.event.ApiEvent;
import io.github.woxlo1.deploymc.api.event.ApiEventType;
import io.github.woxlo1.deploymc.api.event.DeploymentStateEvent;
import io.github.woxlo1.deploymc.api.event.ServerNoticeEvent;
import org.junit.jupiter.api.Test;

class EventFilterTest {

  @Test
  void ofTypesAcceptsOnlyListedClosedTypes() {
    EventFilter filter = EventFilter.ofTypes("deployment.completed", "file.changed");
    ApiEvent completed =
        io.github.woxlo1.deploymc.api.event.DeploymentCompletedEvent.of(
            "deploy-1",
            DeploymentOutcomeState.SUCCEEDED,
            java.util.Collections.<String>emptyList(),
            1000L);
    ApiEvent notice = ServerNoticeEvent.of("api.events-dropped", "3 events dropped", 1000L);

    assertTrue(filter.accepts(completed));
    assertFalse(filter.accepts(notice));
    assertFalse(filter.accepts(null));
  }

  @Test
  void allAcceptsEveryNonNullEvent() {
    EventFilter filter = EventFilter.all();
    ApiEvent state = DeploymentStateEvent.of("deploy-1", "APPLYING", 1000L);

    assertTrue(filter.accepts(state));
    assertFalse(filter.accepts(null));
  }

  @Test
  void ofTypesRejectsUnknownAndEmptyRegistries() {
    assertThrows(IllegalArgumentException.class, () -> EventFilter.ofTypes());
    assertThrows(IllegalArgumentException.class, () -> EventFilter.ofTypes("unknown.event"));
    assertThrows(NullPointerException.class, () -> EventFilter.ofTypes((String[]) null));
    assertThrows(
        NullPointerException.class, () -> EventFilter.ofTypes("deployment.completed", null));
  }

  @Test
  void ofTypesRejectsMoreThanTheBound() {
    String[] types = new String[EventFilter.MAX_TYPES + 1];
    for (int index = 0; index < types.length; index++) {
      types[index] = ApiEventType.DEPLOYMENT_STATE.code();
    }

    assertThrows(IllegalArgumentException.class, () -> EventFilter.ofTypes(types));
  }

  @Test
  void ofTypesCopiesItsInput() {
    String[] types = new String[] {ApiEventType.DEPLOYMENT_STATE.code()};
    EventFilter filter = EventFilter.ofTypes(types);
    types[0] = ApiEventType.FILE_CHANGED.code();

    assertTrue(filter.accepts(DeploymentStateEvent.of("deploy-1", "APPLYING", 1000L)));
  }
}
