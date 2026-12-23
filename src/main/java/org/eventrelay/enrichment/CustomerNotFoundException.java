package org.eventrelay.enrichment;

public class CustomerNotFoundException extends RuntimeException {
    private final String customerId;

    public CustomerNotFoundException(String customerId) {
        super("CustomerId %s cannot be found".formatted(customerId));
        this.customerId = customerId;
    }

    public String getCustomerId() {
        return customerId;
    }
}
