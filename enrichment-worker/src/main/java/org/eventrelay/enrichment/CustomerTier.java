package org.eventrelay.enrichment;

public enum CustomerTier {
    BRONZE,
    SILVER,
    GOLD,
    /** The customer exists but has not been assigned a tier yet; a real business value, not a fallback. */
    NO_TIER
}
