package org.eventrelay.domain;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

public record PaymentReceivedPayload(
        BigDecimal amount,
        Currency currency
) implements EventPayload {

    public PaymentReceivedPayload {
        Objects.requireNonNull(amount, "amount cannot be null");
        Objects.requireNonNull(currency, "currency cannot be null");

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("amount cannot be negative or zero");
        }
    }
}
