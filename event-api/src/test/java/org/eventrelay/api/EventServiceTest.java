package org.eventrelay.api;

import org.eventrelay.domain.Event;
import org.eventrelay.domain.EventPayload;
import org.eventrelay.domain.EventStatus;
import org.eventrelay.domain.OrderCreatedPayload;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

class EventServiceTest {
    private static final Instant INSTANT = Instant.parse("2018-08-19T16:02:42.00Z");
    private static final ZoneId ZONE_ID = ZoneOffset.UTC;
    private final EventRepository repository = new InMemoryEventRepository();
    private final EventService service = new EventService(repository, Clock.fixed(INSTANT, ZONE_ID));

    @Test
    void storeEventShouldSaveEventAndReturnId() {
        String source = "source-test";
        String idempotencyKey = "idempotencyKey-test";
        EventPayload payload = new OrderCreatedPayload("customerId", List.of("product"));

        UUID id = service.storeEvent(source, idempotencyKey, payload);
        Optional<Event> event = service.findEvent(id);

        Event expected = Event.rehydrate(id, EventStatus.RECEIVED, INSTANT, source, idempotencyKey, false, payload);
        assertEquals(Optional.of(expected), event);
    }

    @Test
    void exceptionShouldBePropagatedIfSaveEventFails() {
        String source = "source-test";
        String idempotencyKey = "idempotencyKey-test";
        EventPayload payload = new OrderCreatedPayload("customerId", List.of("product"));
        EventRepository failingRepository = mock(EventRepository.class);
        EventService failingService = new EventService(failingRepository, Clock.fixed(INSTANT, ZONE_ID));

        IllegalStateException exception = new IllegalStateException("storage unavailable");
        doThrow(exception).when(failingRepository).store(any());

        IllegalStateException actual = assertThrows(IllegalStateException.class, () -> failingService.storeEvent(source, idempotencyKey, payload));
        assertSame(exception, actual);
    }
}
