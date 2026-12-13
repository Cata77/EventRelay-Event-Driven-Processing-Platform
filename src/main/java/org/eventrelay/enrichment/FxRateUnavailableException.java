package org.eventrelay.enrichment;

public class FxRateUnavailableException extends RuntimeException {

    public FxRateUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }

}
