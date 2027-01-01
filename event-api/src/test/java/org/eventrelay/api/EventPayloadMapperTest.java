package org.eventrelay.api;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.eventrelay.domain.EventPayload;
import org.eventrelay.domain.OrderCreatedPayload;
import org.eventrelay.domain.PaymentReceivedPayload;
import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class EventPayloadMapperTest {
    private final ObjectMapper mapper = JsonMapper.builder()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .build();
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
    private final EventPayloadMapper eventPayloadMapper = new EventPayloadMapper(mapper, validator);

    @Test
    void validPaymentRequestShouldReturnPaymentReceivedPayload() {
        JsonNode payload = mapper.readTree("""
            {
                "amount": 14.5,
                "currency": "USD"
            }
            """);
        PaymentReceivedPayload expected = new PaymentReceivedPayload(new BigDecimal("14.5"), Currency.getInstance("USD"));

        EventPayload actual = eventPayloadMapper.map("PAYMENT_RECEIVED", payload);

        assertEquals(expected, actual);
    }

    @Test
    void largeAmountShouldKeepPrecision() {
        JsonNode payload = mapper.readTree("""
            {
                "amount": 12345678901234567.89,
                "currency": "USD"
            }
            """);
        PaymentReceivedPayload expected = new PaymentReceivedPayload(new BigDecimal("12345678901234567.89"), Currency.getInstance("USD"));

        EventPayload actual = eventPayloadMapper.map("PAYMENT_RECEIVED", payload);

        assertEquals(expected, actual);
    }

    @Test
    void validOrderRequestShouldReturnOrderCreatedPayload() {
        JsonNode payload = mapper.readTree("""
            {
                "customerId": "customer1",
                "products": ["book"]
            }
            """);
        OrderCreatedPayload expected = new OrderCreatedPayload("customer1", List.of("book"));

        EventPayload actual = eventPayloadMapper.map("ORDER_CREATED", payload);

        assertEquals(expected, actual);
    }

    @Test
    void negativeAmountPaymentRequestShouldThrowInvalidEventRequestException() {
        JsonNode payload = mapper.readTree("""
            {
                "amount": -5,
                "currency": "USD"
            }
            """);

        InvalidEventRequestException exception = assertThrows(InvalidEventRequestException.class,
                () -> eventPayloadMapper.map("PAYMENT_RECEIVED", payload));
        assertTrue(exception.getInvalidFieldList().getFirst().field().startsWith("payload.amount"));
    }

    @Test
    void negativeAmountAndNoCurrencyPaymentRequestShouldThrowInvalidEventRequestException() {
        JsonNode payload = mapper.readTree("""
            {
                "amount": -5
            }
            """);

        InvalidEventRequestException exception = assertThrows(InvalidEventRequestException.class,
                () -> eventPayloadMapper.map("PAYMENT_RECEIVED", payload));
        assertEquals(
                List.of(
                        new InvalidField("payload.amount", "must be greater than 0"),
                        new InvalidField("payload.currency", "must not be blank")
                ),
                exception.getInvalidFieldList()
        );
    }

    @Test
    void nullPayloadShouldThrowNullPointerException() {
        assertThrows(NullPointerException.class, () -> eventPayloadMapper.map("PAYMENT_RECEIVED", null));
    }

    @Test
    void nullJsonPayloadShouldThrowInvalidEventRequestException() {
        JsonNode payload = mapper.readTree("""
                null
            """);

        InvalidEventRequestException exception = assertThrows(InvalidEventRequestException.class, () -> eventPayloadMapper.map("PAYMENT_RECEIVED", payload));
        assertEquals("JSON payload cannot be null", exception.getMessage());
        assertEquals(List.of(new InvalidField("payload", "must not be null")), exception.getInvalidFieldList());
    }

    @Test
    void invalidEventTypeShouldThrowInvalidEventRequestException() {
        JsonNode payload = mapper.readTree("""
            {
                "amount": 14.5,
                "currency": "USD"
            }
            """);

        InvalidEventRequestException exception = assertThrows(InvalidEventRequestException.class,
                () -> eventPayloadMapper.map("FOO", payload));
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertEquals(List.of(new InvalidField("type", "must be a supported event type")), exception.getInvalidFieldList());
    }

    @Test
    void invalidAmountShouldThrowInvalidEventRequestException() {
        JsonNode payload = mapper.readTree("""
            {
                "amount": "abc",
                "currency": "USD"
            }
            """);

        InvalidEventRequestException exception = assertThrows(InvalidEventRequestException.class,
                () -> eventPayloadMapper.map("PAYMENT_RECEIVED", payload));
        assertInstanceOf(JacksonException.class, exception.getCause());
    }

    @Test
    void invalidCurrencyShouldThrowInvalidEventRequestException() {
        JsonNode payload = mapper.readTree("""
            {
                "amount": 14.5,
                "currency": "XYZ"
            }
            """);

        InvalidEventRequestException exception = assertThrows(InvalidEventRequestException.class,
                () -> eventPayloadMapper.map("PAYMENT_RECEIVED", payload));
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertEquals(List.of(new InvalidField("payload.currency", "must be a valid ISO 4217 code")), exception.getInvalidFieldList());
    }

    @Test
    void domainExceptionShouldBePropagatedAndThrowIllegalArgumentException() {
        JsonNode payload = mapper.readTree("""
            {
                "amount": -5,
                "currency": "USD"
            }
            """);
        Validator validatorMock = mock(Validator.class);
        EventPayloadMapper payloadMapper = new EventPayloadMapper(mapper, validatorMock);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> payloadMapper.map("PAYMENT_RECEIVED", payload));
        assertEquals("amount must be positive", exception.getMessage());
    }
}
