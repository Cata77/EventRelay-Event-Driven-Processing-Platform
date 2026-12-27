package org.eventrelay.enrichment;

import org.eventrelay.domain.EventPayload;
import org.eventrelay.domain.OrderCreatedPayload;
import org.eventrelay.domain.PaymentReceivedPayload;

import java.util.Objects;

public final class EnrichmentDispatcher {
    private final PaymentReceivedEnrichmentStrategy paymentStrategy;
    private final OrderCreatedEnrichmentStrategy orderStrategy;

    public EnrichmentDispatcher(
            PaymentReceivedEnrichmentStrategy paymentStrategy,
            OrderCreatedEnrichmentStrategy orderStrategy
    ) {
        this.paymentStrategy = Objects.requireNonNull(
                paymentStrategy, "paymentStrategy must not be null");
        this.orderStrategy = Objects.requireNonNull(
                orderStrategy, "orderStrategy must not be null");
    }

    public EnrichmentResult enrich(EventPayload payload) {
        Objects.requireNonNull(payload, "payload must not be null");

        return switch (payload) {
            case PaymentReceivedPayload paymentReceivedPayload -> paymentStrategy
                    .enrich(paymentReceivedPayload);
            case OrderCreatedPayload orderCreatedPayload -> orderStrategy
                    .enrich(orderCreatedPayload);
        };
    }
}
