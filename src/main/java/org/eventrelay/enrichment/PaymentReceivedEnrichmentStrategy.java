package org.eventrelay.enrichment;

import org.eventrelay.domain.PaymentReceivedPayload;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;

public final class PaymentReceivedEnrichmentStrategy {
    private final FxRateProvider fxRateProvider;

    public PaymentReceivedEnrichmentStrategy(FxRateProvider fxRateProvider) {
        this.fxRateProvider = Objects.requireNonNull(
                fxRateProvider, "fxRateProvider must not be null");
    }

    /**
     * Enriches a payment with its amount converted to EUR.
     *
     * @param payload the payment to enrich, never {@code null}
     * @return a full enrichment, or a partial one (see {@link PaymentEnrichment#partial()}) when
     *         the FX rate is unavailable
     * @throws InvalidFxRateException when the provider breaks its contract by returning a
     *                                {@code null}, zero or negative rate; not retryable
     */
    public PaymentEnrichment enrich(PaymentReceivedPayload payload) {
        Objects.requireNonNull(payload, "payload must not be null");
        Currency currency = payload.currency();
        BigDecimal rate;

        try {
            rate = fxRateProvider.rateToEur(currency);
        } catch (FxRateUnavailableException e) {
            return new PaymentEnrichment(null, null);
        }

        if (rate == null || rate.signum() <= 0) {
            throw new InvalidFxRateException(currency, rate);
        }

        BigDecimal amountInEur = payload.amount()
                .multiply(rate)
                .setScale(2, RoundingMode.HALF_EVEN);

        return new PaymentEnrichment(amountInEur, rate);
    }
}
