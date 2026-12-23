package com.foliomind.profile.api.dto;

import jakarta.validation.constraints.Pattern;

/**
 * Update profile preferences (API spec: PATCH /me/preferences). UI locale is separate from any
 * document translation target language (docs 29 §1). Locale must be a BCP-47-style tag; timezone
 * must be a valid IANA zone id.
 */
public record UpdatePreferencesRequest(
    @Pattern(
            regexp = "^[a-zA-Z]{2,3}(-[A-Za-z0-9]{2,8})*$",
            message = "locale must be a BCP-47 tag")
        String locale,
    String timezone) {}
