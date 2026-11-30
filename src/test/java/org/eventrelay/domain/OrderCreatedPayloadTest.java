package org.eventrelay.domain;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class OrderCreatedPayloadTest {
    private static final List<String> PRODUCT_LIST = List.of("Product-test");

    @Test
    void validProductListShouldReturnExpectedResult() {
        OrderCreatedPayload orderCreatedPayload = new OrderCreatedPayload(PRODUCT_LIST);

        assertEquals(PRODUCT_LIST, orderCreatedPayload.products());
    }

    @Test
    void changeOfOriginalProductListShouldNotAffectPayload() {
        List<String> products = new ArrayList<>(PRODUCT_LIST);

        OrderCreatedPayload orderCreatedPayload = new OrderCreatedPayload(products);
        products.add("Another product-test");

        assertEquals(PRODUCT_LIST, orderCreatedPayload.products());
    }

    @Test
    void unmodifiableProductListShouldThrowUnsupportedOperationException() {
        List<String> products = new ArrayList<>(PRODUCT_LIST);

        OrderCreatedPayload orderCreatedPayload = new OrderCreatedPayload(products);

        assertThrows(UnsupportedOperationException.class, () ->
                orderCreatedPayload.products().add("Another product-test"));
    }

    @Test
    void emptyProductListShouldThrowIllegalArgumentException() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> new OrderCreatedPayload(new ArrayList<>()));
        assertEquals("products cannot be empty", exception.getMessage());
    }

    @Test
    void nullProductListShouldThrowNullPointerException() {
        NullPointerException exception = assertThrows(NullPointerException.class, () -> new OrderCreatedPayload(null));
        assertEquals("products cannot be null", exception.getMessage());
    }

    @Test
    void productListWithNullElementShouldThrowNullPointerException() {
        assertThrows(NullPointerException.class, () ->
            new OrderCreatedPayload(Arrays.asList("Product-test", null))
        );
    }
}
