package com.foliomind.documents.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddTagRequest(@NotBlank @Size(max = 64) String name) {
}
