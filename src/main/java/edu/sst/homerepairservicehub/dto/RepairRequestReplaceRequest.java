package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.Set;

/** PUT: the full editable state, so every field is required. */
public record RepairRequestReplaceRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 2000) String description,
        @NotEmpty Set<@NotBlank @Size(max = 50) String> categoryTags,
        @NotNull @Positive Long customerId) {
}
