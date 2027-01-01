package org.eventrelay.api;

import java.util.List;

public class InvalidEventRequestException extends RuntimeException {
    private final List<InvalidField> invalidFieldList;

    public InvalidEventRequestException(String message, List<InvalidField> invalidFieldList) {
        this(message, null, invalidFieldList);
    }

    public InvalidEventRequestException(String message, Throwable cause, List<InvalidField> invalidFieldList) {
        super(message, cause);
        this.invalidFieldList = List.copyOf(invalidFieldList);
    }

    public List<InvalidField> getInvalidFieldList() {
        return invalidFieldList;
    }
}
