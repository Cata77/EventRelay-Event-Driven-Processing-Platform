package org.eventrelay.enrichment;

public class CustomerTierUnavailableException extends RuntimeException {
    public CustomerTierUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
