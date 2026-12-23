package com.foliomind.billing.port;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Mock billing verifier for local dev/tests. Treats the token {@code "valid-token"} as an active
 * PRO subscription and anything else as invalid. Replace with a real Google Play Developer API
 * client behind the same port (Epic G).
 */
@Component
public class MockSubscriptionVerificationProvider implements SubscriptionVerificationPort {

    @Override
    public VerificationResult verify(String platform, String productId, String purchaseToken) {
        if ("valid-token".equals(purchaseToken)) {
            return new VerificationResult(true, "PRO",
                    Instant.now().plus(30, ChronoUnit.DAYS),
                    "txn-" + UUID.randomUUID(), null);
        }
        return new VerificationResult(false, null, null, null, "purchase_not_found");
    }
}
