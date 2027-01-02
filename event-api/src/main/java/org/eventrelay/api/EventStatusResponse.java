package org.eventrelay.api;

import org.eventrelay.domain.EventStatus;
import org.eventrelay.domain.EventType;

import java.time.Instant;
import java.util.UUID;

public record EventStatusResponse(
        UUID id,
        EventStatus status,
        Instant receivedAt,
        EventType type,
        boolean partiallyEnriched
) {

}
