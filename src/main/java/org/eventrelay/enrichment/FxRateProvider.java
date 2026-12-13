package org.eventrelay.enrichment;

import java.math.BigDecimal;
import java.util.Currency;

public interface FxRateProvider {
    /**
     * Returns the rate that converts one unit of {@code currency} into EUR.
     *
     * @param currency the source currency, never {@code null}
     * @return a non-null, strictly positive rate
     * @throws FxRateUnavailableException when the rate cannot be obtained (e.g. the rate source
     *                                    is down or times out); callers may treat this as an
     *                                    expected degradation
     */
    BigDecimal rateToEur(Currency currency) throws FxRateUnavailableException;
}
