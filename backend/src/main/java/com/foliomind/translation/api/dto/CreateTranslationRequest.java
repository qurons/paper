package com.foliomind.translation.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Create translation job (docs 25 §8). */
public record CreateTranslationRequest(
        @NotBlank String targetLanguage,
        @NotNull String mode,
        String sourceLanguage,
        String optionsJson
) {
}
