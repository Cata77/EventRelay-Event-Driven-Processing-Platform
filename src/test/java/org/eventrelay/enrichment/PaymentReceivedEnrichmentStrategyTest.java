package org.eventrelay.enrichment;

import org.eventrelay.domain.PaymentReceivedPayload;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.net.SocketTimeoutException;
import java.util.Currency;

import static org.junit.jupiter.api.Assertions.*;

class PaymentReceivedEnrichmentStrategyTest {
    private static final  FxRateProvider FX_RATE_PROVIDER = _ -> new BigDecimal("0.85");
    private static final PaymentReceivedPayload PAYLOAD = new PaymentReceivedPayload( new BigDecimal("12.50"), Currency.getInstance("USD"));

    @Test
    void availableRateShouldReturnFullEnrichmentWithAmountRoundedHalfEven() {
        PaymentReceivedEnrichmentStrategy strategy = new PaymentReceivedEnrichmentStrategy(FX_RATE_PROVIDER);

        PaymentEnrichment paymentEnrichment = strategy.enrich(PAYLOAD);

        assertEquals(new BigDecimal("10.62"), paymentEnrichment.amountInEur());
        assertEquals(new BigDecimal("0.85"), paymentEnrichment.fxRate());
        assertFalse(paymentEnrichment.partial());
    }

    @Test
    void nullPayloadShouldThrowNullPointerException() {
        assertThrows(NullPointerException.class, () -> new PaymentReceivedEnrichmentStrategy(FX_RATE_PROVIDER).enrich(null));
    }

    @Test
    void unavailableRateShouldReturnPartialEnrichment() {
        FxRateProvider unavailable = _ -> {
            throw new FxRateUnavailableException("FX API timed out", new SocketTimeoutException());
        };
        PaymentReceivedEnrichmentStrategy strategy = new PaymentReceivedEnrichmentStrategy(unavailable);

        PaymentEnrichment paymentEnrichment = strategy.enrich(PAYLOAD);

        assertNull(paymentEnrichment.amountInEur());
        assertNull(paymentEnrichment.fxRate());
        assertTrue(paymentEnrichment.partial());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "0.00", "-1"})
    void nonPositiveOrNullRateShouldThrowInvalidFxRateException(BigDecimal rate) {
        FxRateProvider fxRateProvider = _ -> rate;
        PaymentReceivedEnrichmentStrategy strategy = new PaymentReceivedEnrichmentStrategy(fxRateProvider);

        InvalidFxRateException exception = assertThrows(InvalidFxRateException.class, () -> strategy.enrich(PAYLOAD));
        assertEquals(PAYLOAD.currency(), exception.getCurrency());
        assertEquals(rate, exception.getFxRate());
    }

    @Test
    void unexpectedProviderExceptionShouldPropagateUnchanged() {
        IllegalStateException original = new IllegalStateException("bug");
        FxRateProvider broken = _ -> { throw original; };
        PaymentReceivedEnrichmentStrategy strategy = new PaymentReceivedEnrichmentStrategy(broken);

        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> strategy.enrich(PAYLOAD));
        assertSame(original, thrown);
    }
}
