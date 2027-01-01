package org.eventrelay.api;

public record InvalidField(
        String field,
        String message
) {

}
