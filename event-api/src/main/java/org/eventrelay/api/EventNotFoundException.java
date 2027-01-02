package org.eventrelay.api;

import java.util.UUID;

public class EventNotFoundException extends RuntimeException {
    private final UUID id;

    public EventNotFoundException(UUID id) {
        super("Event id %s cannot be found".formatted(id));
        this.id = id;
    }

    public UUID getId() {
        return id;
    }
}
