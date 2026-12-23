package com.foliomind.billing.api;

import com.foliomind.billing.api.dto.EntitlementResponse;
import com.foliomind.billing.api.dto.VerifyPurchaseRequest;
import com.foliomind.billing.application.EntitlementService;
import com.foliomind.shared.security.CurrentUserProvider;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Billing/entitlement endpoints (API spec §2). */
@RestController
@RequestMapping("/api/v1/billing")
public class BillingController {

    private final EntitlementService entitlementService;
    private final CurrentUserProvider currentUser;

    public BillingController(EntitlementService entitlementService, CurrentUserProvider currentUser) {
        this.entitlementService = entitlementService;
        this.currentUser = currentUser;
    }

    @GetMapping("/entitlements")
    public EntitlementResponse entitlements() {
        return entitlementService.effective(currentUser.requireUserId());
    }

    @PostMapping("/google-play/verify")
    public EntitlementResponse verify(@Valid @RequestBody VerifyPurchaseRequest request) {
        return entitlementService.verifyGooglePlay(currentUser.requireUserId(), request);
    }

    @PostMapping("/restore")
    public EntitlementResponse restore(@RequestParam(defaultValue = "google") String platform) {
        return entitlementService.restore(currentUser.requireUserId(), platform);
    }
}
