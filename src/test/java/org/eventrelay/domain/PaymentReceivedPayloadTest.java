package org.eventrelay.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PaymentReceivedPayloadTest {
    private static final BigDecimal AMOUNT = new BigDecimal(100);
    private static final Currency CURRENCY = Currency.getInstance("USD");

    static Stream<Arguments> nullFields() {
        return Stream.of(
                Arguments.of("amount", (Executable) () -> new PaymentReceivedPayload(null, CURRENCY)),
                Arguments.of("currency", (Executable) () -> new PaymentReceivedPayload(AMOUNT, null))
        );
    }

    @Test
    void validAmountAndCurrencyShouldBeKept() {
        PaymentReceivedPayload paymentReceivedPayload = new PaymentReceivedPayload(AMOUNT, CURRENCY);

        assertEquals(AMOUNT, paymentReceivedPayload.amount());
        assertEquals(CURRENCY, paymentReceivedPayload.currency());
    }

    @Test
    void smallestPositiveAmountShouldBeAccepted() {
        BigDecimal amount = new BigDecimal("0.01");

        PaymentReceivedPayload paymentReceivedPayload = new PaymentReceivedPayload(amount, CURRENCY);

        assertEquals(amount, paymentReceivedPayload.amount());
        assertEquals(CURRENCY, paymentReceivedPayload.currency());
    }

    @ParameterizedTest
    @MethodSource("nullFields")
    void nullFieldShouldThrowNullPointerException(String field, Executable executable) {
        NullPointerException exception = assertThrows(NullPointerException.class, executable);
        assertEquals(field + " cannot be null", exception.getMessage());
    }

    @Test
    void negativeAmountShouldThrowIllegalArgumentException() {
        BigDecimal amount = new BigDecimal("-1");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                new PaymentReceivedPayload(amount, CURRENCY));
        assertEquals("amount must be positive", exception.getMessage());
    }

    @Test
    void zeroAmountShouldThrowIllegalArgumentException() {
        BigDecimal amount = new BigDecimal("0.00");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                new PaymentReceivedPayload(amount, CURRENCY));
        assertEquals("amount must be positive", exception.getMessage());
    }
}
