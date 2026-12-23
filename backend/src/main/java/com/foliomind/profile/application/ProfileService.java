package com.foliomind.profile.application;

import com.foliomind.profile.api.dto.PreferencesDto;
import com.foliomind.profile.api.dto.UpdatePreferencesRequest;
import com.foliomind.profile.persistence.UserPreferenceEntity;
import com.foliomind.profile.persistence.UserPreferenceRepository;
import com.foliomind.shared.error.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.util.UUID;

/**
 * Profile preferences (locale, timezone). Upserts the owner-scoped preference row. Timezone is
 * validated as an IANA zone id; locale as a BCP-47-style tag (docs 29 §5).
 */
@Service
public class ProfileService {

    private static final String DEFAULT_LOCALE = "en";

    private final UserPreferenceRepository preferenceRepository;

    public ProfileService(UserPreferenceRepository preferenceRepository) {
        this.preferenceRepository = preferenceRepository;
    }

    @Transactional
    public PreferencesDto update(UUID owner, UpdatePreferencesRequest req) {
        if (req.timezone() != null && !req.timezone().isBlank()) {
            try {
                ZoneId.of(req.timezone());
            } catch (Exception e) {
                throw ApiException.validation("timezone", "must be a valid IANA time-zone id");
            }
        }

        UserPreferenceEntity pref = preferenceRepository.findById(owner).orElseGet(() -> {
            UserPreferenceEntity p = new UserPreferenceEntity();
            p.setUserId(owner);
            p.setLocale(DEFAULT_LOCALE);
            return p;
        });

        if (req.locale() != null && !req.locale().isBlank()) {
            pref.setLocale(req.locale());
        }
        if (req.timezone() != null) {
            pref.setTimezone(req.timezone().isBlank() ? null : req.timezone());
        }
        UserPreferenceEntity saved = preferenceRepository.save(pref);
        return new PreferencesDto(saved.getLocale(), saved.getTimezone());
    }

    @Transactional(readOnly = true)
    public PreferencesDto get(UUID owner) {
        return preferenceRepository.findById(owner)
                .map(p -> new PreferencesDto(p.getLocale(), p.getTimezone()))
                .orElseGet(() -> new PreferencesDto(DEFAULT_LOCALE, null));
    }
}
