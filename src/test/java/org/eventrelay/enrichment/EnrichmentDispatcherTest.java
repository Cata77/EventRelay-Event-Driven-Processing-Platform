package org.eventrelay.enrichment;

import org.eventrelay.domain.EventPayload;
import org.eventrelay.domain.OrderCreatedPayload;
import org.eventrelay.domain.PaymentReceivedPayload;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class EnrichmentDispatcherTest {
    private static final FxRateProvider FX_RATE_PROVIDER = _ -> new BigDecimal("0.85");
    private static final CustomerTierProvider CUSTOMER_TIER_PROVIDER = _ -> Optional.of(CustomerTier.GOLD);
    private static final EnrichmentDispatcher DISPATCHER = new EnrichmentDispatcher(
            new PaymentReceivedEnrichmentStrategy(FX_RATE_PROVIDER),
            new OrderCreatedEnrichmentStrategy(CUSTOMER_TIER_PROVIDER)
    );

    static Stream<Arguments> nullStrategy() {
        return Stream.of(
                Arguments.of("paymentStrategy", (Executable) () -> new EnrichmentDispatcher(null, new OrderCreatedEnrichmentStrategy(CUSTOMER_TIER_PROVIDER))),
                Arguments.of("orderStrategy", (Executable) () -> new EnrichmentDispatcher(new PaymentReceivedEnrichmentStrategy(FX_RATE_PROVIDER), null))
        );
    }

    @Test
    void paymentPayloadShouldReturnPaymentEnrichment() {
        EventPayload payload = new PaymentReceivedPayload(new BigDecimal("12.50"), Currency.getInstance("USD"));
        EnrichmentResult expected = new PaymentEnrichment(new BigDecimal("10.62"), new BigDecimal("0.85"));

        EnrichmentResult result = DISPATCHER.enrich(payload);

        assertEquals(expected, result);
    }

    @Test
    void orderPayloadShouldReturnOrderEnrichment() {
        EventPayload payload = new OrderCreatedPayload("customerId", List.of("product"));
        EnrichmentResult expected = new OrderEnrichment(CustomerTier.GOLD);

        EnrichmentResult result = DISPATCHER.enrich(payload);

        assertEquals(expected, result);
    }

    @Test
    void paymentStrategyExceptionShouldPropagateUnchanged() {
        IllegalStateException original = new IllegalStateException("bug");
        FxRateProvider broken = _ -> { throw original; };
        EnrichmentDispatcher dispatcher = new EnrichmentDispatcher(
                new PaymentReceivedEnrichmentStrategy(broken),
                new OrderCreatedEnrichmentStrategy(CUSTOMER_TIER_PROVIDER)
        );
        EventPayload payload = new PaymentReceivedPayload(new BigDecimal("12.50"), Currency.getInstance("USD"));

        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> dispatcher.enrich(payload));
        assertSame(original, thrown);
    }

    @Test
    void orderStrategyExceptionShouldPropagateUnchanged() {
        IllegalStateException original = new IllegalStateException("bug");
        CustomerTierProvider broken = _ -> { throw original; };
        OrderCreatedEnrichmentStrategy strategy = new OrderCreatedEnrichmentStrategy(broken);
        EnrichmentDispatcher dispatcher = new EnrichmentDispatcher(
                new PaymentReceivedEnrichmentStrategy(FX_RATE_PROVIDER),
                strategy
        );
        EventPayload payload = new OrderCreatedPayload("customerId", List.of("product"));

        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> dispatcher.enrich(payload));
        assertSame(original, thrown);
    }

    @Test
    void nullPayloadShouldThrowNullPointerException() {
        NullPointerException exception = assertThrows(NullPointerException.class, () -> DISPATCHER.enrich(null));
        assertEquals("payload must not be null", exception.getMessage());
    }

    @ParameterizedTest
    @MethodSource("nullStrategy")
    void nullStrategyShouldThrowNullPointerException(String field, Executable construction) {
        NullPointerException exception = assertThrows(NullPointerException.class, construction);
        assertEquals(field + " must not be null", exception.getMessage());
    }
}
