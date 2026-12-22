package com.foliomind.identity.api;

import com.foliomind.identity.persistence.AppUserEntity;
import com.foliomind.identity.persistence.AppUserRepository;
import com.foliomind.profile.persistence.UserPreferenceEntity;
import com.foliomind.profile.persistence.UserPreferenceRepository;
import com.foliomind.shared.security.CurrentUserProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Identity/profile endpoints (API spec §2). */
@RestController
@RequestMapping("/api/v1")
public class MeController {

    private final CurrentUserProvider currentUser;
    private final AppUserRepository userRepository;
    private final UserPreferenceRepository preferenceRepository;

    public MeController(CurrentUserProvider currentUser, AppUserRepository userRepository,
                        UserPreferenceRepository preferenceRepository) {
        this.currentUser = currentUser;
        this.userRepository = userRepository;
        this.preferenceRepository = preferenceRepository;
    }

    @GetMapping("/me")
    public Map<String, Object> me() {
        UUID userId = currentUser.requireUserId();
        AppUserEntity user = userRepository.findById(userId).orElseThrow();
        UserPreferenceEntity pref = preferenceRepository.findById(userId).orElse(null);

        Map<String, Object> body = new HashMap<>();
        body.put("id", user.getId().toString());
        body.put("status", user.getStatus());
        body.put("locale", pref == null ? "en" : pref.getLocale());
        body.put("timezone", pref == null ? null : pref.getTimezone());
        return body;
    }
}
