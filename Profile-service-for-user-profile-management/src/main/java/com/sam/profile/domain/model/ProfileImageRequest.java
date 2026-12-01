package com.sam.profile.domain.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ProfileImageRequest(
        @NotBlank
        @Pattern(regexp = "^https?://.{1,990}$", message = "Image URL must use HTTP or HTTPS")
        String imageUrl
) { }
