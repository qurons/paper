package com.foliomind.intelligence.application;

import com.foliomind.billing.application.EntitlementService;
import com.foliomind.billing.domain.QuotaProperties;
import com.foliomind.billing.domain.Tier;
import com.foliomind.intelligence.domain.InteractionType;
import com.foliomind.intelligence.persistence.AiInteractionEntity;
import com.foliomind.intelligence.persistence.AiInteractionRepository;
import com.foliomind.shared.error.ApiException;
import com.foliomind.shared.error.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Usage metering + quota enforcement (docs 08 §6, FR-013/FR-014, docs 30 §2). Counts AI calls per
 * day and translation units per month against the user's verified tier and records each call in
 * {@code ai_interaction} (metadata only, never document content).
 */
@Service
public class MeteringService {

    private static final List<String> AI_TYPES = List.of(
            InteractionType.SUMMARY.name(),
            InteractionType.QA.name(),
            InteractionType.EXTRACTION.name());

    private final AiInteractionRepository interactions;
    private final EntitlementService entitlementService;
    private final QuotaProperties quotaProperties;

    public MeteringService(AiInteractionRepository interactions,
                           EntitlementService entitlementService,
                           QuotaProperties quotaProperties) {
        this.interactions = interactions;
        this.entitlementService = entitlementService;
        this.quotaProperties = quotaProperties;
    }

    @Transactional(readOnly = true)
    public void enforceAi(UUID owner) {
        Tier tier = Tier.valueOf(entitlementService.effective(owner).tier());
        int limit = quotaProperties.limitsFor(tier).aiPerDay();
        long used = interactions.countSince(owner, AI_TYPES, startOfToday());
        if (used >= limit) {
            throw new ApiException(ErrorCode.QUOTA_EXCEEDED, 429,
                    "Daily AI limit reached for tier " + tier,
                    Map.of("limit", limit, "used", used, "window", "day"));
        }
    }

    @Transactional(readOnly = true)
    public void enforceTranslation(UUID owner, int pages) {
        Tier tier = Tier.valueOf(entitlementService.effective(owner).tier());
        int limit = quotaProperties.limitsFor(tier).translationUnitsPerMonth();
        long used = interactions.sumUnitsSince(owner, InteractionType.TRANSLATION.name(), startOfMonth());
        if (used + pages > limit) {
            throw new ApiException(ErrorCode.QUOTA_EXCEEDED, 429,
                    "Monthly translation limit reached for tier " + tier,
                    Map.of("limit", limit, "used", used, "requested", pages, "window", "month"));
        }
    }

    @Transactional
    public void record(UUID owner, InteractionType type, String provider, String model,
                       String promptVersion, int inputTokens, int outputTokens, int units) {
        AiInteractionEntity e = new AiInteractionEntity();
        e.setOwnerUserId(owner);
        e.setInteractionType(type.name());
        e.setModelProvider(provider);
        e.setModelName(model);
        e.setPromptVersion(promptVersion);
        e.setInputTokenCount(inputTokens);
        e.setOutputTokenCount(outputTokens);
        e.setUnits(units);
        e.setCostEstimate(estimateCost(inputTokens, outputTokens));
        e.setStatus("SUCCESS");
        interactions.save(e);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> usageSnapshot(UUID owner) {
        Tier tier = Tier.valueOf(entitlementService.effective(owner).tier());
        QuotaProperties.TierLimits limits = quotaProperties.limitsFor(tier);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("tier", tier.name());
        out.put("aiUsedToday", interactions.countSince(owner, AI_TYPES, startOfToday()));
        out.put("aiLimitPerDay", limits.aiPerDay());
        out.put("translationUnitsThisMonth", interactions.sumUnitsSince(owner, InteractionType.TRANSLATION.name(), startOfMonth()));
        out.put("translationLimitPerMonth", limits.translationUnitsPerMonth());
        return out;
    }

    private BigDecimal estimateCost(int inTokens, int outTokens) {
        // Placeholder rate for observability; real rates come from the provider contract.
        BigDecimal in = BigDecimal.valueOf(inTokens).multiply(BigDecimal.valueOf(0.000001));
        BigDecimal out = BigDecimal.valueOf(outTokens).multiply(BigDecimal.valueOf(0.000002));
        return in.add(out).setScale(6, java.math.RoundingMode.HALF_UP);
    }

    private Instant startOfToday() {
        return LocalDate.now(ZoneOffset.UTC).atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    private Instant startOfMonth() {
        return LocalDate.now(ZoneOffset.UTC).withDayOfMonth(1).atStartOfDay(ZoneOffset.UTC).toInstant();
    }
}
