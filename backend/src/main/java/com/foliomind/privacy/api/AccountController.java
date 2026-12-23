package com.foliomind.privacy.api;

import com.foliomind.privacy.application.PrivacyService;
import com.foliomind.shared.security.CurrentUserProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Account export / deletion endpoints (API spec §2). */
@RestController
@RequestMapping("/api/v1/account")
public class AccountController {

    private final PrivacyService privacyService;
    private final CurrentUserProvider currentUser;

    public AccountController(PrivacyService privacyService, CurrentUserProvider currentUser) {
        this.privacyService = privacyService;
        this.currentUser = currentUser;
    }

    @PostMapping("/export")
    public Map<String, Object> export() {
        return privacyService.export(currentUser.requireUserId());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, Object> deleteAccount() {
        return privacyService.requestAccountDeletion(currentUser.requireUserId());
    }
}
