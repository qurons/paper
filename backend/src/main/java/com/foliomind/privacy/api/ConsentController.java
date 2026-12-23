package com.foliomind.privacy.api;

import com.foliomind.privacy.application.ConsentService;
import com.foliomind.shared.security.CurrentUserProvider;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Set;

/** Consent endpoints (docs 13 §3). Records versioned grants/revocations for AI processing. */
@RestController
@RequestMapping("/api/v1/me/consent")
public class ConsentController {

    private static final Set<String> ALLOWED_TYPES =
            Set.of(ConsentService.AI_PROCESSING, ConsentService.TRANSLATION);

    private final ConsentService consentService;
    private final CurrentUserProvider currentUser;

    public ConsentController(ConsentService consentService, CurrentUserProvider currentUser) {
        this.consentService = consentService;
        this.currentUser = currentUser;
    }

    public record ConsentRequest(@NotBlank String type, @NotBlank String policyVersion, boolean granted) {
    }

    @PostMapping
    public Map<String, Object> record(@jakarta.validation.Valid @RequestBody ConsentRequest req) {
        if (!ALLOWED_TYPES.contains(req.type())) {
            throw com.foliomind.shared.error.ApiException.validation("type", "unsupported consent type");
        }
        var userId = currentUser.requireUserId();
        consentService.grant(userId, req.type(), req.policyVersion(), req.granted());
        return Map.of("type", req.type(), "granted", req.granted(), "policyVersion", req.policyVersion());
    }

    @GetMapping
    public Map<String, Object> status() {
        var userId = currentUser.requireUserId();
        return Map.of(
                ConsentService.AI_PROCESSING, consentService.isActive(userId, ConsentService.AI_PROCESSING),
                ConsentService.TRANSLATION, consentService.isActive(userId, ConsentService.TRANSLATION));
    }
}
