package com.foliomind.billing.api.dto;

import jakarta.validation.constraints.NotBlank;

/** Google Play verification request (API spec §2). */
public record VerifyPurchaseRequest(@NotBlank String productId, @NotBlank String purchaseToken) {
}
