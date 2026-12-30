package org.eventrelay.api;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.eventrelay.domain.EventPayload;
import org.eventrelay.domain.EventType;
import org.eventrelay.domain.OrderCreatedPayload;
import org.eventrelay.domain.PaymentReceivedPayload;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Currency;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class EventPayloadMapper {
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public EventPayloadMapper(ObjectMapper objectMapper, Validator validator) {
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    EventPayload map(String type, JsonNode payload) {
        Objects.requireNonNull(payload, "payload must not be null");
        if (payload.isNull()) {
            throw new InvalidEventRequestException("JSON payload cannot be null");
        }

        EventType eventType = convertToEventType(type);
        return switch (eventType) {
            case PAYMENT_RECEIVED -> parsePaymentPayload(payload);
            case ORDER_CREATED -> parseOrderPayload(payload);
        };
    }

    private EventType convertToEventType(String type) {
        try {
            return EventType.valueOf(type);
        } catch (IllegalArgumentException e) {
            throw new InvalidEventRequestException("Unknown event type: " + type, e);
        }
    }

    private PaymentReceivedPayload parsePaymentPayload(JsonNode payload) {
        PaymentReceivedRequest request = convertAndValidate(payload, PaymentReceivedRequest.class);
        Currency currency;

        try {
            currency = Currency.getInstance(request.currency());
        } catch (IllegalArgumentException e) {
            throw new InvalidEventRequestException("Invalid currency conversion for " + request.currency(), e);
        }

        return new PaymentReceivedPayload(request.amount(), currency);
    }

    private OrderCreatedPayload parseOrderPayload(JsonNode payload) {
        OrderCreatedRequest request = convertAndValidate(payload, OrderCreatedRequest.class);

        return new OrderCreatedPayload(request.customerId(), request.products());
    }

    private <T> T convertAndValidate(JsonNode payload, Class<T> type) {
        T request;

        try {
            request = objectMapper.treeToValue(payload, type);
        } catch (JacksonException e) {
            throw new InvalidEventRequestException("Unable to parse payload", e);
        }

        Set<ConstraintViolation<T>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            String message = violations.stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .sorted()
                    .collect(Collectors.joining(", "));
            throw new InvalidEventRequestException(message);
        }

        return request;
    }
}
