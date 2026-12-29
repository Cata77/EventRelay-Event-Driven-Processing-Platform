package org.eventrelay.api;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentReceivedRequestTest {
    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void validPaymentShouldPass() {
        PaymentReceivedRequest request = new PaymentReceivedRequest(new BigDecimal("14.5"), "EUR");

        assertTrue(VALIDATOR.validate(request).isEmpty());
    }

    @Test
    void nullAmountShouldBeRejected() {
        PaymentReceivedRequest request = new PaymentReceivedRequest(null, "EUR");
        Set<ConstraintViolation<PaymentReceivedRequest>> violations = VALIDATOR.validate(request);

        assertEquals(1, violations.size());
        String path = violations.iterator().next().getPropertyPath().toString();
        assertEquals("amount", path);
    }
}
