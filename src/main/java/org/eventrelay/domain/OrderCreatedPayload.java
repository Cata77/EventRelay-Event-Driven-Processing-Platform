package org.eventrelay.domain;

import java.util.List;
import java.util.Objects;

public record OrderCreatedPayload(
        String customerId,
        List<String> products
) implements EventPayload {

    public OrderCreatedPayload {
        Objects.requireNonNull(products, "products cannot be null");
        Objects.requireNonNull(customerId, "customerId cannot be null");
        products = List.copyOf(products);

        if (customerId.isBlank()) {
            throw new IllegalArgumentException("customerId cannot be blank");
        }

        if (products.isEmpty()) {
            throw new IllegalArgumentException("products cannot be empty");
        }
    }
}
