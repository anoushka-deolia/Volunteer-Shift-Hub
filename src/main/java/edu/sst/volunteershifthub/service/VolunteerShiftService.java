package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.*;
import edu.sst.volunteershifthub.entity.VolunteerShift;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;

@Service
public class VolunteerShiftService {

    private final VolunteerShiftRepository repository;
    private final OrganizerProfileService profileService;

    public VolunteerShiftService(VolunteerShiftRepository repository, OrganizerProfileService profileService) {
        this.repository = repository;
        this.profileService = profileService;
    }

    @Transactional
    public VolunteerShiftResponse create(VolunteerShiftCreateRequest request) {
        VolunteerShift shift = new VolunteerShift();
        shift.setTitle(request.title().trim());
        shift.setDescription(request.description());
        shift.setTags(OrganizerProfileService.cleanTags(request.tags()));
        shift.setOwner(profileService.getEntity(request.ownerId())); // 404 if the owner does not exist
        return toResponse(repository.save(shift));
    }

    @Transactional(readOnly = true)
    public List<VolunteerShiftResponse> findAll() {
        return repository.findAll().stream()
                .sorted(Comparator.comparing(VolunteerShift::getId))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public VolunteerShiftResponse findById(Long id) {
        return toResponse(getEntity(id));
    }

    @Transactional
    public VolunteerShiftResponse replace(Long id, VolunteerShiftReplaceRequest request) {
        VolunteerShift shift = getEntity(id);
        shift.setTitle(request.title().trim());
        shift.setDescription(request.description());
        shift.setTags(OrganizerProfileService.cleanTags(request.tags()));
        shift.setOwner(profileService.getEntity(request.ownerId()));
        return toResponse(repository.save(shift));
    }

    /** Only fields that are present (non-null) in the request are changed. */
    @Transactional
    public VolunteerShiftResponse patch(Long id, VolunteerShiftPatchRequest request) {
        VolunteerShift shift = getEntity(id);

        if (request.title() != null) {
            shift.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            shift.setDescription(request.description());
        }
        if (request.tags() != null) {
            shift.setTags(OrganizerProfileService.cleanTags(request.tags()));
        }
        if (request.ownerId() != null) {
            shift.setOwner(profileService.getEntity(request.ownerId()));
        }
        return toResponse(repository.save(shift));
    }

    @Transactional(readOnly = true)
    public List<VolunteerShiftResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'tag' must not be blank");
        }
        return repository.findDistinctByTag(tag.trim()).stream().map(this::toResponse).toList();
    }

    /** Checks that the owner exists first (404 if not), then returns its listings. */
    @Transactional(readOnly = true)
    public List<VolunteerShiftResponse> findByOwnerId(Long ownerId) {
        profileService.getEntity(ownerId);
        return repository.findByOwner_Id(ownerId).stream()
                .sorted(Comparator.comparing(VolunteerShift::getId))
                .map(this::toResponse)
                .toList();
    }

    private VolunteerShift getEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Volunteer shift " + id + " not found"));
    }

    private VolunteerShiftResponse toResponse(VolunteerShift s) {
        return new VolunteerShiftResponse(
                s.getId(), s.getTitle(), s.getDescription(),
                new TreeSet<>(s.getTags()), s.getOwner().getId());
    }
}
