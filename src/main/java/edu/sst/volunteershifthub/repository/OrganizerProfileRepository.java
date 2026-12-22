package edu.sst.volunteershifthub.repository;

import edu.sst.volunteershifthub.entity.OrganizerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrganizerProfileRepository extends JpaRepository<OrganizerProfile, Long> {

    /** Used to keep contact emails unique (case-insensitive). */
    Optional<OrganizerProfile> findByEmailIgnoreCase(String email);

    /** Profiles with a cause that matches the whole tag, ignoring case. Each profile appears once. */
    @Query("""
            select distinct p from OrganizerProfile p
            join p.causes c
            where lower(c) = lower(:tag)
            order by p.id
            """)
    List<OrganizerProfile> findDistinctByTag(@Param("tag") String tag);
}
