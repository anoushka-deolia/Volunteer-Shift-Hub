package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.TreeSet;

@Service
public class OrganizerProfileService {

    private final OrganizerProfileRepository repository;

    public OrganizerProfileService(OrganizerProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public OrganizerProfileResponse create(OrganizerProfileCreateRequest request) {
        OrganizerProfile profile = new OrganizerProfile();
        profile.setOrganizationName(request.organizationName());
        profile.setEmail(request.email());
        profile.setMission(request.mission());
        profile.setCauses(request.causes());
        return toResponse(repository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<OrganizerProfileResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public OrganizerProfileResponse findById(Long id) {
        return repository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organizer profile " + id + " not found"));
    }

    private OrganizerProfileResponse toResponse(OrganizerProfile p) {
        return new OrganizerProfileResponse(
                p.getId(), p.getOrganizationName(), p.getEmail(), p.getMission(),
                new TreeSet<>(p.getCauses()));
    }
}
