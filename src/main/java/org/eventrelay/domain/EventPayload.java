package org.eventrelay.domain;

public sealed interface EventPayload permits OrderCreatedPayload, PaymentReceivedPayload {

}
