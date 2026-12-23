package org.eventrelay.enrichment;

/**
 * Enrichment data for an order.
 *
 * @param customerTier the customer's tier, or {@code null} when it could not be determined
 *                     (fallback); consumers must check {@link #partial()} before reading it
 */
public record OrderEnrichment(
        CustomerTier customerTier
) implements EnrichmentResult {

    @Override
    public boolean partial() {
        return customerTier == null;
    }
}
