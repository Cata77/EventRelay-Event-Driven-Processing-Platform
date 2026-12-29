package org.eventrelay.api;

import org.eventrelay.domain.Event;

import java.util.Optional;
import java.util.UUID;

public interface EventRepository {
    void store(Event event);
    Optional<Event> findEvent(UUID id);
}
