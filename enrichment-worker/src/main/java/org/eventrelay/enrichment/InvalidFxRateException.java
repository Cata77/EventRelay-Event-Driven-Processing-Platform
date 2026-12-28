package org.eventrelay.enrichment;

import java.math.BigDecimal;
import java.util.Currency;

public class InvalidFxRateException extends RuntimeException {
    private final Currency currency;
    private final BigDecimal fxRate;

    public InvalidFxRateException(Currency currency, BigDecimal fxRate) {
        super("FX rate to EUR for %s must be positive but was %s".formatted(currency, fxRate));
        this.currency = currency;
        this.fxRate = fxRate;
    }

    public Currency getCurrency() {
        return currency;
    }

    public BigDecimal getFxRate() {
        return fxRate;
    }
}
