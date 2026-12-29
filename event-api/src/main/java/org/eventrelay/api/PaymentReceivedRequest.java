package org.eventrelay.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record PaymentReceivedRequest(
        @Positive
        @NotNull
        BigDecimal amount,

        @NotBlank
        String currency
) {
}
