package org.eventrelay.api;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderCreatedRequestTest {
    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void validOrderShouldPass() {
        OrderCreatedRequest request = new OrderCreatedRequest("customerId", List.of("product"));

        assertTrue(VALIDATOR.validate(request).isEmpty());
    }

    @Test
    void blankProductShouldBeRejected() {
        OrderCreatedRequest request = new OrderCreatedRequest("customerId", List.of(""));
        Set<ConstraintViolation<OrderCreatedRequest>> violations = VALIDATOR.validate(request);

        assertEquals(1, violations.size());
        String path = violations.iterator().next().getPropertyPath().toString();
        assertEquals("products[0].<list element>", path);
    }
}
