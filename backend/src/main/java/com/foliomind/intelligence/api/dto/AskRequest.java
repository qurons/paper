package com.foliomind.intelligence.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/** Ask-your-documents request (API spec §4). */
public record AskRequest(
        @NotEmpty List<String> documentIds,
        @NotBlank String question
) {
}
