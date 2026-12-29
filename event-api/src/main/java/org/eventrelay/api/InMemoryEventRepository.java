package org.eventrelay.api;

import org.eventrelay.domain.Event;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryEventRepository implements EventRepository {
    private final Map<UUID, Event> events = new ConcurrentHashMap<>();

    @Override
    public void store(Event event) {
        events.put(event.id(), event);
    }

    @Override
    public Optional<Event> findEvent(UUID id) {
        return Optional.ofNullable(events.get(id));
    }
}
