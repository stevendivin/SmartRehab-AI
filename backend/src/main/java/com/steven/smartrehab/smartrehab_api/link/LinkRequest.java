package com.steven.smartrehab.smartrehab_api.link;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LinkRequest(@NotBlank @Size(max = 12) String code) {
}