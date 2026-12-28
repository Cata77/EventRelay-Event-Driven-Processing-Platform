package org.eventrelay.enrichment;

import java.util.Optional;

public interface CustomerTierProvider {
    /**
     * Looks up the tier of a customer.
     *
     * @param customerId the customer identifier as sent by the client, never {@code null} or blank
     * @return the customer's tier ({@link CustomerTier#NO_TIER} for a known customer without a tier),
     *         or an empty {@code Optional} when the customer does not exist; never {@code null}
     * @throws CustomerTierUnavailableException when the tier cannot be obtained (e.g. the Customer
     *                                          API is down or times out); callers may treat this
     *                                          as an expected degradation
     */
    Optional<CustomerTier> findTier(String customerId) throws CustomerTierUnavailableException;
}
