package org.eventrelay.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.Instant;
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
    private static final EventPayload PAYLOAD = new OrderCreatedPayload("customerId", List.of("Product-test"));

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

    private static final Function<Event, Event> START = Event::start;
    private static final Function<Event, Event> COMPLETE = Event::complete;
    private static final Function<Event, Event> COMPLETE_PARTIALLY = Event::completePartially;
    private static final Function<Event, Event> FAIL = Event::fail;

    static Stream<Arguments> lifecycleOperations() {
        return Stream.of(
                Arguments.of("start", START, EventStatus.IN_PROGRESS),
                Arguments.of("complete", COMPLETE, EventStatus.COMPLETED),
                Arguments.of("completePartially", COMPLETE_PARTIALLY, EventStatus.COMPLETED),
                Arguments.of("fail", FAIL, EventStatus.FAILED)
        );
    }

    static Stream<Arguments> operationsOnTerminalEvents() {
        List<EventStatus> terminalStatuses = List.of(EventStatus.COMPLETED, EventStatus.FAILED);

        return terminalStatuses.stream().flatMap(terminalStatus -> lifecycleOperations().map(
                operation -> Arguments.of(terminalStatus, operation.get()[0], operation.get()[1], operation.get()[2])
        ));
    }

    static Stream<Arguments> invalidOperationsOnNonTerminalEvents() {
        return Stream.of(
                Arguments.of(EventStatus.IN_PROGRESS, "start", START, EventStatus.IN_PROGRESS),
                Arguments.of(EventStatus.RECEIVED, "complete", COMPLETE, EventStatus.COMPLETED),
                Arguments.of(EventStatus.RECEIVED, "completePartially", COMPLETE_PARTIALLY, EventStatus.COMPLETED),
                Arguments.of(EventStatus.RECEIVED, "fail", FAIL, EventStatus.FAILED)
        );
    }

    static Stream<Arguments> validOperations() {
        return Stream.of(
                Arguments.of(EventStatus.RECEIVED, "start", START, EventStatus.IN_PROGRESS, false),
                Arguments.of(EventStatus.IN_PROGRESS, "complete", COMPLETE, EventStatus.COMPLETED, false),
                Arguments.of(EventStatus.IN_PROGRESS, "completePartially", COMPLETE_PARTIALLY, EventStatus.COMPLETED, true),
                Arguments.of(EventStatus.IN_PROGRESS, "fail", FAIL, EventStatus.FAILED, false)
        );
    }

    static Stream<Arguments> allowedStatusAndPartiallyEnrichedCombinations() {
        return Stream.of(
                Arguments.of(EventStatus.RECEIVED, false),
                Arguments.of(EventStatus.IN_PROGRESS, false),
                Arguments.of(EventStatus.COMPLETED, false),
                Arguments.of(EventStatus.COMPLETED, true),
                Arguments.of(EventStatus.FAILED, false)
        );
    }

    static Stream<EventStatus> statusesThatCannotBePartiallyEnriched() {
        return Stream.of(EventStatus.RECEIVED, EventStatus.IN_PROGRESS, EventStatus.FAILED);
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

    @ParameterizedTest(name = "{1} on {0}")
    @MethodSource("operationsOnTerminalEvents")
    void operationOnTerminalEventShouldThrowIllegalEventTransitionException(
            EventStatus from, String operationName, Function<Event, Event> operation, EventStatus to) {
        UUID eventId = UUID.randomUUID();
        Event event = Event.rehydrate(eventId, from, RECEIVED_AT, SOURCE, IDEMPOTENCY_KEY, false, PAYLOAD);

        IllegalEventTransitionException exception = assertThrows(IllegalEventTransitionException.class, () -> operation.apply(event));

        assertEquals(eventId, exception.getEventId());
        assertEquals(from, exception.getFrom());
        assertEquals(to, exception.getTo());
    }

    @ParameterizedTest(name = "{1} on {0}")
    @MethodSource("invalidOperationsOnNonTerminalEvents")
    void invalidOperationOnNonTerminalEventShouldThrowIllegalEventTransitionException(
            EventStatus from, String operationName, Function<Event, Event> operation, EventStatus to) {
        UUID eventId = UUID.randomUUID();
        Event event = Event.rehydrate(eventId, from, RECEIVED_AT, SOURCE, IDEMPOTENCY_KEY, false, PAYLOAD);

        IllegalEventTransitionException exception = assertThrows(IllegalEventTransitionException.class, () -> operation.apply(event));

        assertEquals(eventId, exception.getEventId());
        assertEquals(from, exception.getFrom());
        assertEquals(to, exception.getTo());
    }

    @ParameterizedTest(name = "{1} on {0}")
    @MethodSource("validOperations")
    void validOperationShouldReturnNewEventWithOriginalUnchanged(
            EventStatus from, String operationName, Function<Event, Event> operation,
            EventStatus expectedStatus, boolean expectedPartiallyEnriched) {
        UUID eventId = UUID.randomUUID();

        Event original = Event.rehydrate(eventId, from, RECEIVED_AT, SOURCE, IDEMPOTENCY_KEY, false, PAYLOAD);
        Event expected = Event.rehydrate(eventId, expectedStatus, RECEIVED_AT, SOURCE, IDEMPOTENCY_KEY, expectedPartiallyEnriched, PAYLOAD);

        Event next = operation.apply(original);

        assertEquals(from, original.status());
        assertFalse(original.partiallyEnriched());
        assertEquals(expected, next);
    }

    @ParameterizedTest
    @MethodSource("statusesThatCannotBePartiallyEnriched")
    void onlyCompletedEventCanBePartiallyEnriched(EventStatus status) {
        assertThrows(IllegalArgumentException.class, () ->
                Event.rehydrate(UUID.randomUUID(), status, RECEIVED_AT, SOURCE, IDEMPOTENCY_KEY, true, PAYLOAD)
        );
    }

    @ParameterizedTest(name = "{0}, partiallyEnriched={1}")
    @MethodSource("allowedStatusAndPartiallyEnrichedCombinations")
    void allowedStatusAndPartiallyEnrichedCombinationShouldBeAccepted(EventStatus status, boolean partiallyEnriched) {
        assertDoesNotThrow(() ->
                Event.rehydrate(UUID.randomUUID(), status, RECEIVED_AT, SOURCE, IDEMPOTENCY_KEY, partiallyEnriched, PAYLOAD)
        );
    }
}
