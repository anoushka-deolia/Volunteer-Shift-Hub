package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * PATCH body: every field is optional. A field that is missing or sent as null is left unchanged.
 */
public record VolunteerShiftPatchRequest(
        @Pattern(regexp = ".*\\S.*", message = "must not be blank") @Size(max = 255) String title,
        @Size(max = 2000) String description,
        Set<@NotBlank String> tags,
        @Positive Long ownerId
) {}
