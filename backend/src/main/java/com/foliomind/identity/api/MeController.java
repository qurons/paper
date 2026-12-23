package com.foliomind.identity.api;

import com.foliomind.identity.persistence.AppUserEntity;
import com.foliomind.identity.persistence.AppUserRepository;
import com.foliomind.profile.api.dto.PreferencesDto;
import com.foliomind.profile.api.dto.UpdatePreferencesRequest;
import com.foliomind.profile.application.ProfileService;
import com.foliomind.shared.security.CurrentUserProvider;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
    private final ProfileService profileService;

    public MeController(CurrentUserProvider currentUser, AppUserRepository userRepository,
                        ProfileService profileService) {
        this.currentUser = currentUser;
        this.userRepository = userRepository;
        this.profileService = profileService;
    }

    @GetMapping("/me")
    public Map<String, Object> me() {
        UUID userId = currentUser.requireUserId();
        AppUserEntity user = userRepository.findById(userId).orElseThrow();
        PreferencesDto pref = profileService.get(userId);

        Map<String, Object> body = new HashMap<>();
        body.put("id", user.getId().toString());
        body.put("status", user.getStatus());
        body.put("locale", pref.locale());
        body.put("timezone", pref.timezone());
        return body;
    }

    @PatchMapping("/me/preferences")
    public PreferencesDto updatePreferences(@Valid @RequestBody UpdatePreferencesRequest request) {
        return profileService.update(currentUser.requireUserId(), request);
    }
}
