package org.eventrelay.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.Currency;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;


class EventTest {
    private static final Instant RECEIVED_AT = Instant.parse("2026-11-29T10:15:30Z");
    private static final String SOURCE = "source-test";
    private static final String IDEMPOTENCY_KEY = "idempotencyKey-test";
    private static final EventPayload PAYLOAD = new OrderCreatedPayload(List.of("Product-test"));

    static Stream<Arguments> types() {
        return Stream.of(
                Arguments.of(PAYLOAD, EventType.ORDER_CREATED),
                Arguments.of(new PaymentReceivedPayload(BigDecimal.valueOf(100), Currency.getInstance("USD")), EventType.PAYMENT_RECEIVED)
        );
    }

    static Stream<Arguments> eventWithMissingFields() {
        return Stream.of(
                Arguments.of("receivedAt", (Executable) () -> Event.received(null, SOURCE, IDEMPOTENCY_KEY, PAYLOAD)),
                Arguments.of("source", (Executable) () -> Event.received(RECEIVED_AT, null, IDEMPOTENCY_KEY, PAYLOAD)),
                Arguments.of("idempotencyKey", (Executable) () -> Event.received(RECEIVED_AT, SOURCE, null, PAYLOAD)),
                Arguments.of("payload", (Executable) () -> Event.received(RECEIVED_AT, SOURCE, IDEMPOTENCY_KEY, null))
        );
    }

    static Stream<Arguments> eventWithBlankFields() {
        Map<String, String> blankValues = Map.of(
                "empty", "",
                "blank", "   ",
                "tab", "\t",
                "newline", "\n"
        );

        Map<String, Function<String, Event>> builders = Map.of(
                "source", (blankValue) -> Event.received(RECEIVED_AT, blankValue, IDEMPOTENCY_KEY, PAYLOAD),
                "idempotencyKey", (blankValue) -> Event.received(RECEIVED_AT, SOURCE, blankValue, PAYLOAD)
        );

        return builders.entrySet().stream()
                .flatMap(entry -> blankValues.entrySet().stream().map(
                        blankValueEntry -> Arguments.of(entry.getKey(), blankValueEntry.getKey(), (Executable) () -> entry.getValue().apply(blankValueEntry.getValue()))
                ));
    }

    static Stream<Arguments> terminalTransitions() {
        List<EventStatus> terminalStatusEvents = List.of(EventStatus.COMPLETED, EventStatus.FAILED);

        return terminalStatusEvents.stream().flatMap(terminalStatusEvent -> Arrays.stream(EventStatus.values()).map(
                eventStatus -> Arguments.of(terminalStatusEvent, eventStatus)
        ));
    }

    static Stream<Arguments> invalidNonTerminalTransitions() {
        return Stream.of(
                Arguments.of(EventStatus.RECEIVED, EventStatus.COMPLETED),
                Arguments.of(EventStatus.RECEIVED, EventStatus.FAILED),
                Arguments.of(EventStatus.IN_PROGRESS, EventStatus.RECEIVED),
                Arguments.of(EventStatus.RECEIVED, EventStatus.RECEIVED),
                Arguments.of(EventStatus.IN_PROGRESS, EventStatus.IN_PROGRESS)
        );
    }

    static Stream<Arguments> validTransitions() {
        return Stream.of(
                Arguments.of(EventStatus.RECEIVED, EventStatus.IN_PROGRESS, false),
                Arguments.of(EventStatus.IN_PROGRESS, EventStatus.COMPLETED, true),
                Arguments.of(EventStatus.IN_PROGRESS, EventStatus.FAILED, true)
        );
    }

    static Stream<Arguments> allowedStatusAndPartiallyEnrichedCombinations() {
        return Stream.of(
                Arguments.of(EventStatus.RECEIVED, false),
                Arguments.of(EventStatus.IN_PROGRESS, false),
                Arguments.of(EventStatus.IN_PROGRESS, true),
                Arguments.of(EventStatus.COMPLETED, true),
                Arguments.of(EventStatus.COMPLETED, false),
                Arguments.of(EventStatus.FAILED, false),
                Arguments.of(EventStatus.FAILED, true)
        );
    }

    @Test
    void newEventShouldHaveReceivedStatus() {
        var event = Event.received(RECEIVED_AT, SOURCE, IDEMPOTENCY_KEY, PAYLOAD);
        assertSame(EventStatus.RECEIVED, event.status(), "New event should have RECEIVED status");
    }

    @ParameterizedTest
    @MethodSource("types")
    void typeShouldReturnCorrectEventType(EventPayload eventPayload, EventType eventTypeExpected) {
        var event = Event.received(RECEIVED_AT, SOURCE, IDEMPOTENCY_KEY, eventPayload);
        assertSame(eventTypeExpected, event.type(), "Type should return correct EventType");
    }

    @ParameterizedTest(name = "missing {0}")
    @MethodSource("eventWithMissingFields")
    void missingFieldShouldThrowNullPointerException(String field, Executable construction) {
        NullPointerException exception = assertThrows(NullPointerException.class, construction);
        assertEquals(field + " cannot be null", exception.getMessage());
    }

    @ParameterizedTest(name = "{0} has blank value {1}")
    @MethodSource("eventWithBlankFields")
    void blankFieldShouldThrowIllegalArgumentException(String field, String label, Executable construction) {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, construction);
        assertEquals(field + " cannot be blank", exception.getMessage());
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("terminalTransitions")
    void changeOfATerminalEventStatusShouldThrowIllegalEventTransitionException(EventStatus from, EventStatus to) {
        UUID eventId = UUID.randomUUID();
        Event event = Event.rehydrate(eventId, from, RECEIVED_AT, SOURCE, IDEMPOTENCY_KEY, false, PAYLOAD);
        IllegalEventTransitionException exception = assertThrows(IllegalEventTransitionException.class, () -> event.transitionTo(to));
        assertEquals(eventId, exception.getEventId());
        assertEquals(from, exception.getFrom());
        assertEquals(to, exception.getTo());
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("invalidNonTerminalTransitions")
    void invalidNonTerminalTransitionShouldThrowIllegalEventTransitionException(EventStatus from, EventStatus to) {
        UUID eventId = UUID.randomUUID();
        Event event = Event.rehydrate(eventId, from, RECEIVED_AT, SOURCE, IDEMPOTENCY_KEY, false, PAYLOAD);
        IllegalEventTransitionException exception = assertThrows(IllegalEventTransitionException.class, () -> event.transitionTo(to));
        assertEquals(eventId, exception.getEventId());
        assertEquals(from, exception.getFrom());
        assertEquals(to, exception.getTo());
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("validTransitions")
    void validTransitionShouldReturnNewEventWithOriginalUnchanged(EventStatus from, EventStatus to, boolean partiallyEnriched) {
        UUID eventId = UUID.randomUUID();

        Event original = Event.rehydrate(eventId, from, RECEIVED_AT, SOURCE, IDEMPOTENCY_KEY, partiallyEnriched, PAYLOAD);
        Event expected = Event.rehydrate(eventId, to, RECEIVED_AT, SOURCE, IDEMPOTENCY_KEY, partiallyEnriched, PAYLOAD);

        Event next = original.transitionTo(to);

        assertEquals(from, original.status());
        assertEquals(expected, next);
    }

    @ParameterizedTest
    @EnumSource(EventStatus.class)
    void transitionToNullStatusShouldThrowNullPointerException(EventStatus from) {
        Event event = Event.rehydrate(UUID.randomUUID(), from, RECEIVED_AT, SOURCE, IDEMPOTENCY_KEY, false, PAYLOAD);

        NullPointerException exception = assertThrows(NullPointerException.class, () ->
                event.transitionTo(null)
        );

        assertEquals("newStatus cannot be null", exception.getMessage());
    }

    @Test
    void receivedEventCannotBePartiallyEnriched() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                Event.rehydrate(UUID.randomUUID(), EventStatus.RECEIVED, RECEIVED_AT, SOURCE, IDEMPOTENCY_KEY, true, PAYLOAD)
        );
        assertEquals("event with RECEIVED status cannot have partiallyEnriched true", exception.getMessage());
    }

    @ParameterizedTest(name = "{0}, partiallyEnriched={1}")
    @MethodSource("allowedStatusAndPartiallyEnrichedCombinations")
    void allowedStatusAndPartiallyEnrichedCombinationShouldBeAccepted(EventStatus status, boolean partiallyEnriched) {
        assertDoesNotThrow(() ->
                Event.rehydrate(UUID.randomUUID(), status, RECEIVED_AT, SOURCE, IDEMPOTENCY_KEY, partiallyEnriched, PAYLOAD)
        );
    }
}
