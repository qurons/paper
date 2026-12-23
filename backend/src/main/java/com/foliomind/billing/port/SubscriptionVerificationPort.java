package com.foliomind.billing.port;

import java.time.Instant;

/**
 * Subscription verification port (docs 08 §5). Google Play Billing on Android, StoreKit on iOS.
 * Raw payment details are never stored; only verified entitlement state.
 */
public interface SubscriptionVerificationPort {

    VerificationResult verify(String platform, String productId, String purchaseToken);

    record VerificationResult(boolean valid, String tier, Instant expiresAt,
                              String transactionId, String error) {
    }
}
