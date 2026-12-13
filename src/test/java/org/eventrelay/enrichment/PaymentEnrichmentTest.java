package org.eventrelay.enrichment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class PaymentEnrichmentTest {

    static Stream<Arguments> nullFields() {
        return Stream.of(
                Arguments.of(null, new BigDecimal("1.21")),
                Arguments.of(new BigDecimal("1.21"), null)
        );
    }

    @ParameterizedTest
    @MethodSource("nullFields")
    void onlyOneNullFieldShouldThrowIllegalArgumentException(BigDecimal amountInEur, BigDecimal fxRate) {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> new PaymentEnrichment(amountInEur, fxRate));
        assertEquals("amountInEur and fxRate must be both null or both non-null", exception.getMessage());
    }

    @Test
    void bothFieldsNullShouldBePartial() {
        PaymentEnrichment paymentEnrichment = new PaymentEnrichment(null, null);
        assertTrue(paymentEnrichment.partial());
    }

    @Test
    void bothFieldsPresentShouldNotBePartial() {
        PaymentEnrichment paymentEnrichment = new PaymentEnrichment( new BigDecimal("1.21"),  new BigDecimal("1.31"));
        assertFalse(paymentEnrichment.partial());
    }
}
