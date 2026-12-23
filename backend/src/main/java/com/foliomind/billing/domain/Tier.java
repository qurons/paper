package com.foliomind.billing.domain;

/** Subscription tiers (docs 30 §1). Pro and Premium are ad-free. */
public enum Tier {
    FREE,
    PRO,
    PREMIUM;

    public boolean isAdFree() {
        return this == PRO || this == PREMIUM;
    }
}
