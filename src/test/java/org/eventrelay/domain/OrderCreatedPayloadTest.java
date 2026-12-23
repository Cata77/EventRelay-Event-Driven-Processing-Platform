package org.eventrelay.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderCreatedPayloadTest {
    private static final List<String> PRODUCT_LIST = List.of("Product-test");
    private static final String CUSTOMER_ID = "customerId";

    @Test
    void validFieldsShouldBeKept() {
        OrderCreatedPayload orderCreatedPayload = new OrderCreatedPayload(CUSTOMER_ID, PRODUCT_LIST);

        assertEquals(PRODUCT_LIST, orderCreatedPayload.products());
        assertEquals(CUSTOMER_ID, orderCreatedPayload.customerId());
    }

    @ParameterizedTest(name = "[{index}] customerId = \"{0}\"")
    @ValueSource(strings = {"", "   ", "\t", "\n"})
    void blankCustomerIdShouldThrowIllegalArgumentException(String blank) {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new OrderCreatedPayload(blank, PRODUCT_LIST));

        assertEquals("customerId cannot be blank", exception.getMessage());
    }

    @Test
    void changeOfOriginalProductListShouldNotAffectPayload() {
        List<String> products = new ArrayList<>(PRODUCT_LIST);

        OrderCreatedPayload orderCreatedPayload = new OrderCreatedPayload(CUSTOMER_ID, products);
        products.add("Another product-test");

        assertEquals(PRODUCT_LIST, orderCreatedPayload.products());
    }

    @Test
    void unmodifiableProductListShouldThrowUnsupportedOperationException() {
        List<String> products = new ArrayList<>(PRODUCT_LIST);

        OrderCreatedPayload orderCreatedPayload = new OrderCreatedPayload(CUSTOMER_ID, products);

        assertThrows(UnsupportedOperationException.class, () ->
                orderCreatedPayload.products().add("Another product-test"));
    }

    @Test
    void emptyProductListShouldThrowIllegalArgumentException() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> new OrderCreatedPayload(CUSTOMER_ID, new ArrayList<>()));
        assertEquals("products cannot be empty", exception.getMessage());
    }

    @Test
    void nullProductListShouldThrowNullPointerException() {
        NullPointerException exception = assertThrows(NullPointerException.class, () -> new OrderCreatedPayload(CUSTOMER_ID, null));
        assertEquals("products cannot be null", exception.getMessage());
    }

    @Test
    void nullCustomerIdShouldThrowNullPointerException() {
        NullPointerException exception = assertThrows(NullPointerException.class, () -> new OrderCreatedPayload(null, PRODUCT_LIST));
        assertEquals("customerId cannot be null", exception.getMessage());
    }

    @Test
    void productListWithNullElementShouldThrowNullPointerException() {
        assertThrows(NullPointerException.class, () ->
            new OrderCreatedPayload(CUSTOMER_ID, Arrays.asList("Product-test", null))
        );
    }
}
