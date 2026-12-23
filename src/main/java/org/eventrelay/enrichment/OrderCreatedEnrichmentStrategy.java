package org.eventrelay.enrichment;

import org.eventrelay.domain.OrderCreatedPayload;

import java.util.Objects;
import java.util.Optional;

public final class OrderCreatedEnrichmentStrategy {
    private final CustomerTierProvider customerTierProvider;

    public OrderCreatedEnrichmentStrategy(CustomerTierProvider customerTierProvider) {
        this.customerTierProvider = Objects.requireNonNull(
                customerTierProvider, "customerTierProvider must not be null");
    }

    /**
     * Enriches an order with the tier of its customer.
     *
     * @param payload the order to enrich, never {@code null}
     * @return a full enrichment, or a partial one (see {@link OrderEnrichment#partial()}) when
     *         the customer tier is unavailable
     * @throws CustomerNotFoundException when the customer does not exist; not retryable, and
     *                                   only the client can fix it by sending a corrected event
     */
    public OrderEnrichment enrich(OrderCreatedPayload payload) {
        Objects.requireNonNull(payload, "payload must not be null");
        String customerId = payload.customerId();
        Optional<CustomerTier> customerTier;

        try {
            customerTier = customerTierProvider.findTier(customerId);
        } catch (CustomerTierUnavailableException e) {
            return new OrderEnrichment(null);
        }

        return customerTier
                .map(OrderEnrichment::new)
                .orElseThrow(() -> new CustomerNotFoundException(customerId));
    }
}
