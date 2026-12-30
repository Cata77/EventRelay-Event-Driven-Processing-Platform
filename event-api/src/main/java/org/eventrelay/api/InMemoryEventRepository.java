package org.eventrelay.api;

import org.eventrelay.domain.Event;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Repository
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
