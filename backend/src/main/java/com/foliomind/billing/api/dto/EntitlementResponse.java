package com.foliomind.billing.api.dto;

import java.time.Instant;

/** Effective entitlement for the client (server-authoritative). */
public record EntitlementResponse(
        String tier,
        boolean adFree,
        String status,
        Instant validUntil
) {
}
