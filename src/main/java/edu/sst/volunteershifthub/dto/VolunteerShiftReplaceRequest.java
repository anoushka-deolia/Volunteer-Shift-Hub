package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

/** PUT body: the full editable state. Every field must be present. */
public record VolunteerShiftReplaceRequest(
        @NotBlank @Size(max = 255) String title,
        @NotNull @Size(max = 2000) String description,
        @NotNull Set<@NotBlank String> tags,
        @NotNull @Positive Long ownerId
) {}
