package org.eventrelay.enrichment;

public sealed interface EnrichmentResult permits PaymentEnrichment {
    boolean partial();
}
