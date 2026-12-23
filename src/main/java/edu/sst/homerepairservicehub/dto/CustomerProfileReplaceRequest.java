package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.Set;

/** PUT: the full editable state, so every field is required. */
public record CustomerProfileReplaceRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 2000) String description,
        @NotEmpty Set<@NotBlank @Size(max = 50) String> areaTags) {
}
