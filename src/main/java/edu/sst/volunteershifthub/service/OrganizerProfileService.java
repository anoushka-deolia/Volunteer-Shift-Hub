package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.*;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
public class OrganizerProfileService {

    private final OrganizerProfileRepository repository;

    public OrganizerProfileService(OrganizerProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public OrganizerProfileResponse create(OrganizerProfileCreateRequest request) {
        String email = request.email().trim();
        ensureEmailAvailable(email, null);

        OrganizerProfile profile = new OrganizerProfile();
        profile.setOrganizationName(request.organizationName().trim());
        profile.setEmail(email);
        profile.setMission(request.mission());
        profile.setCauses(cleanTags(request.causes()));
        return toResponse(repository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<OrganizerProfileResponse> findAll() {
        return repository.findAll().stream()
                .sorted(Comparator.comparing(OrganizerProfile::getId))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrganizerProfileResponse findById(Long id) {
        return toResponse(getEntity(id));
    }

    @Transactional
    public OrganizerProfileResponse replace(Long id, OrganizerProfileReplaceRequest request) {
        OrganizerProfile profile = getEntity(id);
        String email = request.email().trim();
        ensureEmailAvailable(email, id);

        profile.setOrganizationName(request.organizationName().trim());
        profile.setEmail(email);
        profile.setMission(request.mission());
        profile.setCauses(cleanTags(request.causes()));
        return toResponse(repository.save(profile));
    }

    /** Only fields that are present (non-null) in the request are changed. */
    @Transactional
    public OrganizerProfileResponse patch(Long id, OrganizerProfilePatchRequest request) {
        OrganizerProfile profile = getEntity(id);

        if (request.organizationName() != null) {
            profile.setOrganizationName(request.organizationName().trim());
        }
        if (request.email() != null) {
            String email = request.email().trim();
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.mission() != null) {
            profile.setMission(request.mission());
        }
        if (request.causes() != null) {
            profile.setCauses(cleanTags(request.causes()));
        }
        return toResponse(repository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<OrganizerProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'tag' must not be blank");
        }
        return repository.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    /** Used by VolunteerShiftService to check that an owner exists. Throws 404 if it does not. */
    @Transactional(readOnly = true)
    public OrganizerProfile getEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organizer profile " + id + " not found"));
    }

    private void ensureEmailAvailable(String email, Long currentProfileId) {
        repository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentProfileId))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "Contact email " + email + " is already used by another profile");
                });
    }

    static Set<String> cleanTags(Set<String> tags) {
        Set<String> cleaned = new LinkedHashSet<>();
        if (tags != null) {
            for (String tag : tags) {
                if (tag != null && !tag.isBlank()) cleaned.add(tag.trim());
            }
        }
        return cleaned;
    }

    private OrganizerProfileResponse toResponse(OrganizerProfile p) {
        return new OrganizerProfileResponse(
                p.getId(), p.getOrganizationName(), p.getEmail(), p.getMission(),
                new TreeSet<>(p.getCauses()));
    }
}
