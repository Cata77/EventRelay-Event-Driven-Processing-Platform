package org.eventrelay.enrichment;

import java.math.BigDecimal;

public record PaymentEnrichment(
        BigDecimal amountInEur,
        BigDecimal fxRate
) implements EnrichmentResult {

    public PaymentEnrichment {
        if ((amountInEur == null) != (fxRate == null)) {
            throw new IllegalArgumentException("amountInEur and fxRate must be both null or both non-null");
        }
    }

    @Override
    public boolean partial() {
        return amountInEur == null;
    }
}
