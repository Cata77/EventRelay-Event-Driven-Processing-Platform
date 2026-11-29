package org.eventrelay.domain;

import java.util.UUID;

public class IllegalEventTransitionException extends RuntimeException {
    private final UUID eventId;
    private final EventStatus from;
    private final EventStatus to;

    public IllegalEventTransitionException(UUID eventId, EventStatus from, EventStatus to) {
        super("Event id: " + eventId + " cannot transition from " + from + " to " + to);
        this.eventId = eventId;
        this.from = from;
        this.to = to;
    }

    public UUID getEventId() {
        return eventId;
    }

    public EventStatus getFrom() {
        return from;
    }

    public EventStatus getTo() {
        return to;
    }
}
