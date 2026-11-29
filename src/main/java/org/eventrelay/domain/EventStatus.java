package org.eventrelay.domain;

public enum EventStatus {
    RECEIVED,
    IN_PROGRESS,
    COMPLETED,
    FAILED;

    boolean canTransitionTo(EventStatus next) {
        return switch (this) {
            case RECEIVED -> next == IN_PROGRESS;
            case IN_PROGRESS -> next == COMPLETED || next == FAILED;
            case COMPLETED, FAILED -> false;
        };
    }
}
