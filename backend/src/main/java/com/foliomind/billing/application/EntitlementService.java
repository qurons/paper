package com.foliomind.billing.application;

import com.foliomind.billing.api.dto.EntitlementResponse;
import com.foliomind.billing.api.dto.VerifyPurchaseRequest;
import com.foliomind.billing.domain.Tier;
import com.foliomind.billing.persistence.SubscriptionEntitlementEntity;
import com.foliomind.billing.persistence.SubscriptionEntitlementRepository;
import com.foliomind.billing.port.SubscriptionVerificationPort;
import com.foliomind.shared.error.ApiException;
import com.foliomind.shared.error.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Server-authoritative entitlement service (docs 08 §6, 30 §5). Verifies store receipts via the
 * port and upserts idempotent entitlement rows. Ad-free is derived from verified tier; document
 * and AI content are never used for ad targeting.
 */
@Service
public class EntitlementService {

    private static final List<Tier> RANK = List.of(Tier.FREE, Tier.PRO, Tier.PREMIUM);

    private final SubscriptionVerificationPort verifier;
    private final SubscriptionEntitlementRepository entitlementRepository;

    public EntitlementService(SubscriptionVerificationPort verifier,
                              SubscriptionEntitlementRepository entitlementRepository) {
        this.verifier = verifier;
        this.entitlementRepository = entitlementRepository;
    }

    @Transactional
    public EntitlementResponse verifyGooglePlay(UUID owner, VerifyPurchaseRequest req) {
        SubscriptionVerificationPort.VerificationResult result =
                verifier.verify("google", req.productId(), req.purchaseToken());
        if (!result.valid()) {
            throw new ApiException(ErrorCode.CONFLICT, 409,
                    "purchase verification failed: " + result.error());
        }
        Tier tier = parseTier(result.tier());

        SubscriptionEntitlementEntity entity = entitlementRepository
                .findByOwnerUserIdAndPlatformAndExternalTransactionRef(owner, "google", result.transactionId())
                .orElseGet(() -> {
                    SubscriptionEntitlementEntity e = new SubscriptionEntitlementEntity();
                    e.setOwnerUserId(owner);
                    e.setPlatform("google");
                    e.setSourceStore("google");
                    e.setExternalTransactionRef(result.transactionId());
                    return e;
                });
        entity.setProductId(req.productId());
        entity.setTier(tier.name());
        entity.setStatus("ACTIVE");
        entity.setStartsAt(Instant.now());
        entity.setValidUntil(result.expiresAt());
        entity.setLastVerifiedAt(Instant.now());
        entitlementRepository.save(entity);

        return effective(owner);
    }

    @Transactional(readOnly = true)
    public EntitlementResponse effective(UUID owner) {
        List<SubscriptionEntitlementEntity> active = entitlementRepository.findActive(owner);
        Tier best = Tier.FREE;
        Instant until = null;
        String status = "NONE";
        for (SubscriptionEntitlementEntity e : active) {
            Tier t = parseTier(e.getTier());
            if (RANK.indexOf(t) > RANK.indexOf(best)) {
                best = t;
                until = e.getValidUntil();
                status = e.getStatus();
            }
        }
        return new EntitlementResponse(best.name(), best.isAdFree(), status, until);
    }

    @Transactional(readOnly = true)
    public EntitlementResponse restore(UUID owner, String platform) {
        // Foundation: return current server state. Real restore queries the store for prior
        // purchases tied to the account and re-verifies them (Epic G).
        return effective(owner);
    }

    private Tier parseTier(String value) {
        try {
            return Tier.valueOf(value);
        } catch (IllegalArgumentException e) {
            return Tier.FREE;
        }
    }
}
