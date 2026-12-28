package org.eventrelay.enrichment;

import org.eventrelay.domain.OrderCreatedPayload;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.net.SocketTimeoutException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class OrderCreatedEnrichmentStrategyTest {
    private static final OrderCreatedPayload PAYLOAD = new OrderCreatedPayload("customerId", List.of("product"));

    @ParameterizedTest
    @EnumSource(CustomerTier.class)
    void availableTierShouldReturnFullEnrichment(CustomerTier tier) {
        CustomerTierProvider provider = customerId -> customerId.equals(PAYLOAD.customerId()) ? Optional.of(tier) : Optional.empty();
        OrderCreatedEnrichmentStrategy strategy = new OrderCreatedEnrichmentStrategy(provider);

        OrderEnrichment orderEnrichment = strategy.enrich(PAYLOAD);

        assertEquals(tier, orderEnrichment.customerTier());
        assertFalse(orderEnrichment.partial());
    }

    @Test
    void nullPayloadShouldThrowNullPointerException() {
        CustomerTierProvider provider = _ -> Optional.of(CustomerTier.GOLD);
        assertThrows(NullPointerException.class, () -> new OrderCreatedEnrichmentStrategy(provider).enrich(null));
    }

    @Test
    void unavailableProviderShouldReturnPartialEnrichment() {
        CustomerTierProvider provider = _ -> {
            throw new CustomerTierUnavailableException("CustomerTier API timed out", new SocketTimeoutException());
        };
        OrderCreatedEnrichmentStrategy strategy = new OrderCreatedEnrichmentStrategy(provider);

        OrderEnrichment orderEnrichment = strategy.enrich(PAYLOAD);

        assertNull(orderEnrichment.customerTier());
        assertTrue(orderEnrichment.partial());
    }

    @Test
    void noExistingClientShouldThrowCustomerNotFoundException() {
        CustomerTierProvider provider = _ -> Optional.empty();
        OrderCreatedEnrichmentStrategy strategy = new OrderCreatedEnrichmentStrategy(provider);

        CustomerNotFoundException exception = assertThrows(CustomerNotFoundException.class, () -> strategy.enrich(PAYLOAD));
        assertEquals(PAYLOAD.customerId(), exception.getCustomerId());
    }

    @Test
    void unexpectedProviderExceptionShouldPropagateUnchanged() {
        IllegalStateException original = new IllegalStateException("bug");
        CustomerTierProvider broken = _ -> { throw original; };
        OrderCreatedEnrichmentStrategy strategy = new OrderCreatedEnrichmentStrategy(broken);

        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> strategy.enrich(PAYLOAD));
        assertSame(original, thrown);
    }
}
