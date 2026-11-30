package org.eventrelay.domain;

import java.util.List;
import java.util.Objects;

public record OrderCreatedPayload(
        List<String> products
) implements EventPayload {

    public OrderCreatedPayload {
        Objects.requireNonNull(products, "products cannot be null");
        products = List.copyOf(products);

        if (products.isEmpty()) {
            throw new IllegalArgumentException("products cannot be empty");
        }
    }
}
