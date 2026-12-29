package org.eventrelay.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.JsonNode;

public record SubmitEventRequest(
        @NotBlank
        String type,

        @NotBlank
        String idempotencyKey,

        @NotNull
        JsonNode payload
) {

}
