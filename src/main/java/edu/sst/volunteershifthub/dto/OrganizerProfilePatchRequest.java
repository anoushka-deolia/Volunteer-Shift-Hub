package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * PATCH body: every field is optional. A field that is missing or sent as null is left unchanged.
 * A field that is sent must still be valid (e.g. organizationName cannot be blank).
 */
public record OrganizerProfilePatchRequest(
        @Pattern(regexp = ".*\\S.*", message = "must not be blank") @Size(max = 255) String organizationName,
        @Email @Pattern(regexp = ".*\\S.*", message = "must not be blank") @Size(max = 255) String email,
        @Size(max = 2000) String mission,
        Set<@jakarta.validation.constraints.NotBlank String> causes
) {}
