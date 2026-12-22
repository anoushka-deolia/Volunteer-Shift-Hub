package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

/** PUT body: the full editable state. Every field must be present. */
public record OrganizerProfileReplaceRequest(
        @NotBlank @Size(max = 255) String organizationName,
        @NotBlank @Email @Size(max = 255) String email,
        @NotNull @Size(max = 2000) String mission,
        @NotNull Set<@NotBlank String> causes
) {}
