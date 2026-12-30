package org.eventrelay.api;

public class InvalidEventRequestException extends RuntimeException {
    public InvalidEventRequestException(String message) {
        super(message);
    }

    public InvalidEventRequestException(String message, Throwable cause) {
        super(message, cause);
    }
}
