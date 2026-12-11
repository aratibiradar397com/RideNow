package com.ridenow.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VehicleImageRequest(
    @NotBlank @Pattern(regexp = "^https?://.+$", message = "must be an HTTP(S) URL") @Size(max = 2048) String url,
    @NotBlank @Size(max = 255) String altText
) {
}
