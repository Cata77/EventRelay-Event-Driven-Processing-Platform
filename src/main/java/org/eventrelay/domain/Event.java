package org.eventrelay.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Event(
        UUID id,
        EventStatus status,
        Instant receivedAt,
        String source,
        String idempotencyKey,
        boolean partiallyEnriched,
        EventPayload payload
) {
    public Event {
        Objects.requireNonNull(id, "id cannot be null");
        Objects.requireNonNull(status, "status cannot be null");
        Objects.requireNonNull(receivedAt, "receivedAt cannot be null");
        Objects.requireNonNull(source, "source cannot be null");
        Objects.requireNonNull(idempotencyKey, "idempotencyKey cannot be null");
        Objects.requireNonNull(payload, "payload cannot be null");

        if (source.isBlank()) {
            throw new IllegalArgumentException("source cannot be blank");
        }
        if (idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("idempotencyKey cannot be blank");
        }

        if (status != EventStatus.COMPLETED && partiallyEnriched) {
            throw new IllegalArgumentException("event that is not COMPLETED cannot have partiallyEnriched true");
        }
    }

    public static Event received(Instant receivedAt, String source, String idempotencyKey, EventPayload payload) {
        return new Event(
                UUID.randomUUID(),
                EventStatus.RECEIVED,
                receivedAt,
                source,
                idempotencyKey,
                false,
                payload
        );
    }

    public static Event rehydrate(UUID id, EventStatus status, Instant receivedAt, String source, String idempotencyKey, boolean partiallyEnriched, EventPayload payload) {
        return new Event(id, status, receivedAt, source, idempotencyKey, partiallyEnriched, payload);
    }

    public Event start() {
        return transitionTo(EventStatus.IN_PROGRESS);
    }

    public Event complete() {
        return transitionTo(EventStatus.COMPLETED);
    }

    public Event completePartially() {
        Event event = transitionTo(EventStatus.COMPLETED);

        return new Event(event.id, event.status, event.receivedAt, event.source, event.idempotencyKey, true, event.payload);
    }

    public Event fail() {
        return transitionTo(EventStatus.FAILED);
    }


    private Event transitionTo(EventStatus newStatus) {
        Objects.requireNonNull(newStatus, "newStatus cannot be null");

        if (status.canTransitionTo(newStatus)) {
            return new Event(id, newStatus, receivedAt, source, idempotencyKey, partiallyEnriched, payload);
        }
        throw new IllegalEventTransitionException(this.id, this.status, newStatus);
    }

    public EventType type() {
        return switch (payload) {
            case OrderCreatedPayload ignored -> EventType.ORDER_CREATED;
            case PaymentReceivedPayload ignored -> EventType.PAYMENT_RECEIVED;
        };
    }
}
