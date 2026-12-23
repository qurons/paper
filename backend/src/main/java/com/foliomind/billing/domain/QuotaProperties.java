package com.foliomind.billing.domain;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Per-tier usage quotas (docs 30 §2). Limits are a planning baseline and must be validated against
 * provider costs before launch. Missing values fall back to safe defaults in {@link #limitsFor}.
 */
@ConfigurationProperties(prefix = "foliomind.quotas")
public record QuotaProperties(TierLimits free, TierLimits pro, TierLimits premium) {

    public record TierLimits(int aiPerDay, int translationUnitsPerMonth) {
    }

    private static final TierLimits DEFAULT_FREE = new TierLimits(20, 50);
    private static final TierLimits DEFAULT_PRO = new TierLimits(200, 1000);
    private static final TierLimits DEFAULT_PREMIUM = new TierLimits(1000, 5000);

    public TierLimits limitsFor(Tier tier) {
        return switch (tier) {
            case PRO -> pro != null ? pro : DEFAULT_PRO;
            case PREMIUM -> premium != null ? premium : DEFAULT_PREMIUM;
            default -> free != null ? free : DEFAULT_FREE;
        };
    }
}
