package com.foliomind.translation.api.dto;

import jakarta.validation.constraints.NotBlank;

/** User correction of a translated segment before export (docs 25 §6). */
public record SegmentCorrectionRequest(@NotBlank String translatedText) {
}
