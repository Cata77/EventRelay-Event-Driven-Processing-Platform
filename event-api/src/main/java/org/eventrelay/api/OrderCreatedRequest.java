package org.eventrelay.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record OrderCreatedRequest(
        @NotBlank
        String customerId,

        @NotEmpty
        List<@NotBlank String> products
) {

}
