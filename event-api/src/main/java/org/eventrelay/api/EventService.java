package org.eventrelay.api;

import org.eventrelay.domain.Event;
import org.eventrelay.domain.EventPayload;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

@Service
public class EventService {
    private final EventRepository repository;
    private final Clock clock;

    public EventService(EventRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public UUID storeEvent(String source, String idempotencyKey, EventPayload payload) {
        Event event = Event.received(clock.instant(), source, idempotencyKey, payload);
        repository.store(event);
        return event.id();
    }

    public Optional<Event> findEvent(UUID id) {
        return repository.findEvent(id);
    }
}
